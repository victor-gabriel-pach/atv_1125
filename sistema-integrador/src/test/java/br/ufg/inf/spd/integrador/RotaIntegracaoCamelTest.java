package br.ufg.inf.spd.integrador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.canonico.VinculoIdentidade;
import br.ufg.inf.spd.integrador.rotas.RotaIntegracaoCamel;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.dominio.Produto;
import br.ufg.inf.spd.orm.dominio.SituacaoEntrega;
import br.ufg.inf.spd.orm.dominio.StatusConta;
import br.ufg.inf.spd.orm.eventos.EventoDominio;
import br.ufg.inf.spd.orm.eventos.OrigemPersistencia;
import br.ufg.inf.spd.orm.eventos.TipoOperacao;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import br.ufg.inf.spd.orm.persistencia.RepositorioOrm;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.apache.camel.CamelContext;
import org.apache.camel.ProducerTemplate;
import org.apache.camel.impl.DefaultCamelContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class RotaIntegracaoCamelTest {

    private static final String BANCO_ORM_TESTE = "target/camel_comercial_test.sqlite";
    private static final String BANCO_CANONICO_TESTE = "target/camel_canonico_test.sqlite";

    private final Gson gson = new Gson();
    private HttpServer servidorOdmSimulado;
    private Map<String, Destinatario> armazenamentoOdm;
    private AtomicInteger geradorIdOdm;

    private ConexaoSqlite conexaoOrm;
    private CatalogoCanonico catalogo;
    private CamelContext camelContext;
    private ProducerTemplate producer;
    private RepositorioOrm<Cliente, Integer> clienteRepo;
    private RepositorioOrm<Produto, Integer> produtoRepo;

    @BeforeEach
    void iniciarAmbiente() throws Exception {
        apagarArquivosBanco();
        armazenamentoOdm = new ConcurrentHashMap<>();
        geradorIdOdm = new AtomicInteger(100);

        servidorOdmSimulado = HttpServer.create(new InetSocketAddress(0), 0);
        servidorOdmSimulado.createContext("/api/destinatarios", this::tratarRequisicaoOdm);
        servidorOdmSimulado.start();

        String urlBaseOdm = "http://localhost:" + servidorOdmSimulado.getAddress().getPort();

        conexaoOrm = new ConexaoSqlite(BANCO_ORM_TESTE);
        catalogo = new CatalogoCanonico(BANCO_CANONICO_TESTE);

        camelContext = new DefaultCamelContext();
        camelContext.addRoutes(new RotaIntegracaoCamel(catalogo, conexaoOrm, urlBaseOdm));
        camelContext.start();
        producer = camelContext.createProducerTemplate();

        // Conecta o emissor do RepositorioOrm diretamente na rota de entrada do Camel
        clienteRepo = new RepositorioOrm<>(
                conexaoOrm,
                Cliente.class,
                evento -> producer.sendBody(RotaIntegracaoCamel.ENDPOINT_ENTRADA, gson.toJson(evento)),
                true
        );
        produtoRepo = new RepositorioOrm<>(
                conexaoOrm,
                Produto.class,
                evento -> producer.sendBody(RotaIntegracaoCamel.ENDPOINT_ENTRADA, gson.toJson(evento)),
                true
        );
    }

    @AfterEach
    void encerrarAmbiente() throws Exception {
        if (camelContext != null) {
            camelContext.stop();
        }
        if (servidorOdmSimulado != null) {
            servidorOdmSimulado.stop(0);
        }
        if (conexaoOrm != null) {
            conexaoOrm.close();
        }
        if (catalogo != null) {
            catalogo.close();
        }
        apagarArquivosBanco();
    }

    private void apagarArquivosBanco() {
        new File(BANCO_ORM_TESTE).delete();
        new File(BANCO_CANONICO_TESTE).delete();
    }

    private void tratarRequisicaoOdm(HttpExchange exchange) throws IOException {
        String metodo = exchange.getRequestMethod();
        String caminho = exchange.getRequestURI().getPath();
        String corpo = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

        if ("POST".equalsIgnoreCase(metodo) && "/api/destinatarios".equals(caminho)) {
            Destinatario novo = gson.fromJson(corpo, Destinatario.class);
            String idGerado = "odm-" + geradorIdOdm.incrementAndGet();
            novo.setId(idGerado);
            armazenamentoOdm.put(idGerado, novo);
            responderJson(exchange, 200, gson.toJson(novo));
            return;
        }

        if (caminho.startsWith("/api/destinatarios/")) {
            String id = caminho.substring("/api/destinatarios/".length());
            if ("PUT".equalsIgnoreCase(metodo)) {
                Destinatario atualizado = gson.fromJson(corpo, Destinatario.class);
                atualizado.setId(id);
                armazenamentoOdm.put(id, atualizado);
                responderJson(exchange, 200, gson.toJson(atualizado));
                return;
            }
            if ("DELETE".equalsIgnoreCase(metodo)) {
                armazenamentoOdm.remove(id);
                responderJson(exchange, 204, "");
                return;
            }
        }

        responderJson(exchange, 404, "{\"erro\":\"Nao encontrado\"}");
    }

    private void responderJson(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json;charset=UTF-8");
        exchange.sendResponseHeaders(status, status == 204 ? -1 : bytes.length);
        if (status != 204) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
        exchange.close();
    }

    @Test
    void deveSincronizarFluxoBidirecionalCompletoEntreOrmEOdmUsandoModeloCanonico() {
        // 1. CREATE no ORM -> deve criar no ODM e registrar vinculo canonico
        Cliente cliente = new Cliente(
                "Luciana Tavares Rocha",
                "DOC-550.210-8",
                "2026-07-20",
                "CORPORATIVO",
                StatusConta.ATIVA
        );
        clienteRepo.salvar(cliente);

        VinculoIdentidade vinculo = catalogo.buscarPorIdOrm(String.valueOf(cliente.getId())).orElseThrow();
        assertNotNull(vinculo.getIdCanonico());
        assertNotNull(vinculo.getIdOdm());

        Destinatario criadoOdm = armazenamentoOdm.get(vinculo.getIdOdm());
        assertNotNull(criadoOdm);
        assertEquals("Luciana", criadoOdm.getPrimeiroNome());
        assertEquals("Tavares Rocha", criadoOdm.getSobrenome());
        assertTrue(criadoOdm.isAptoDespacho());

        // 2. UPDATE no ORM -> deve atualizar aptoDespacho=false no ODM
        cliente.setStatusConta(StatusConta.SUSPENSA);
        clienteRepo.atualizar(cliente);

        Destinatario atualizadoOdm = armazenamentoOdm.get(vinculo.getIdOdm());
        assertFalse(atualizadoOdm.isAptoDespacho());

        // 3. UPDATE reverso vindo do ODM -> deve atualizar situacaoEntrega no ORM preservando dataCadastro
        atualizadoOdm.setOcorrenciaLogistica("REVISAO_ENDERECO");
        EventoDominio eventoReverso = new EventoDominio(
                "Destinatario",
                TipoOperacao.UPDATE,
                OrigemPersistencia.ODM,
                gson.toJson(atualizadoOdm)
        );
        producer.sendBody(RotaIntegracaoCamel.ENDPOINT_ENTRADA, gson.toJson(eventoReverso));

        Cliente recarregadoOrm = clienteRepo.buscarPorId(cliente.getId()).orElseThrow();
        assertEquals(SituacaoEntrega.ENDERECO_PENDENTE, recarregadoOrm.getSituacaoEntrega());
        assertEquals("2026-07-20", recarregadoOrm.getDataCadastro());

        // 4. DELETE no ORM -> deve remover no ODM e limpar o catalogo canonico
        clienteRepo.remover(recarregadoOrm);
        assertFalse(armazenamentoOdm.containsKey(vinculo.getIdOdm()));
        assertTrue(catalogo.buscarPorIdOrm(String.valueOf(cliente.getId())).isEmpty());
        assertTrue(catalogo.buscarCanonicoPorId(vinculo.getIdCanonico()).isEmpty());
    }

    @Test
    void deveIgnorarEntidadesNaoCompartilhadasEReprocessarCreateComIdempotencia() {
        // Entidade nao compartilhada (Produto) deve ser filtrada pelo roteador Camel
        produtoRepo.salvar(new Produto("SKU-900", "Teclado Mecanico", 420.0));
        assertTrue(armazenamentoOdm.isEmpty());
        assertTrue(catalogo.listarVinculos().isEmpty());

        // Reenvio duplicado de evento CREATE para o mesmo cliente nao deve duplicar documentos no ODM
        Cliente cliente = clienteRepo.salvar(new Cliente(
                "Rafael Moreira",
                "DOC-112.900-4",
                "2026-08-01",
                "VAREJO",
                StatusConta.ATIVA
        ));
        assertEquals(1, armazenamentoOdm.size());

        EventoDominio createDuplicado = new EventoDominio(
                "Cliente",
                TipoOperacao.CREATE,
                OrigemPersistencia.ORM,
                gson.toJson(cliente)
        );
        producer.sendBody(RotaIntegracaoCamel.ENDPOINT_ENTRADA, gson.toJson(createDuplicado));

        assertEquals(1, armazenamentoOdm.size());
        assertEquals(1, catalogo.listarVinculos().size());
    }
}
