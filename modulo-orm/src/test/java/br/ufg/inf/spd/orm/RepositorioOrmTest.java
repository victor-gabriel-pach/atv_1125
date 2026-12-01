package br.ufg.inf.spd.orm;

import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.dominio.ItemPedido;
import br.ufg.inf.spd.orm.dominio.PedidoVenda;
import br.ufg.inf.spd.orm.dominio.Produto;
import br.ufg.inf.spd.orm.dominio.SituacaoEntrega;
import br.ufg.inf.spd.orm.dominio.StatusConta;
import br.ufg.inf.spd.orm.eventos.EventoDominio;
import br.ufg.inf.spd.orm.eventos.OrigemPersistencia;
import br.ufg.inf.spd.orm.eventos.TipoOperacao;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import br.ufg.inf.spd.orm.persistencia.RepositorioOrm;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositorioOrmTest {

    private static final String ARQUIVO_TESTE = "target/comercial_orm_test.sqlite";

    private ConexaoSqlite conexao;
    private List<EventoDominio> eventosCapturados;
    private RepositorioOrm<Cliente, Integer> clienteRepo;

    @BeforeEach
    void configurar() {
        removerArquivoSeExistir();
        conexao = new ConexaoSqlite(ARQUIVO_TESTE);
        eventosCapturados = new ArrayList<>();
        clienteRepo = new RepositorioOrm<>(conexao, Cliente.class, eventosCapturados::add, true);
    }

    @AfterEach
    void limpar() {
        if (conexao != null) {
            conexao.close();
        }
        removerArquivoSeExistir();
    }

    private void removerArquivoSeExistir() {
        File arquivo = new File(ARQUIVO_TESTE);
        if (arquivo.exists()) {
            arquivo.delete();
        }
    }

    @Test
    void deveExecutarOperacoesCrudEPublicarEventosCorrespondentes() {
        Cliente novo = new Cliente(
                "Mariana Ferreira Costa",
                "DOC-2026-001",
                "2026-03-15",
                "CORPORATIVO",
                StatusConta.ATIVA
        );

        Cliente salvo = clienteRepo.salvar(novo);
        assertNotNull(salvo.getId());
        assertEquals(SituacaoEntrega.REGULAR, salvo.getSituacaoEntrega());

        salvo.setStatusConta(StatusConta.SUSPENSA);
        clienteRepo.atualizar(salvo);

        Cliente consultado = clienteRepo.buscarPorId(salvo.getId()).orElseThrow();
        assertEquals(StatusConta.SUSPENSA, consultado.getStatusConta());

        clienteRepo.remover(consultado);
        assertTrue(clienteRepo.buscarPorId(salvo.getId()).isEmpty());

        assertEquals(3, eventosCapturados.size());
        assertEquals(TipoOperacao.CREATE, eventosCapturados.get(0).getOperacao());
        assertEquals(TipoOperacao.UPDATE, eventosCapturados.get(1).getOperacao());
        assertEquals(TipoOperacao.DELETE, eventosCapturados.get(2).getOperacao());
        assertEquals(OrigemPersistencia.ORM, eventosCapturados.get(0).getOrigem());
        assertEquals("Cliente", eventosCapturados.get(0).getEntidade());
    }

    @Test
    void naoDeveEmitirEventoQuandoPublicacaoEstiverDesativada() {
        clienteRepo.setPublicacaoAtiva(false);

        Cliente cliente = new Cliente(
                "Carlos Eduardo Almeida",
                "DOC-2026-002",
                "2026-04-10",
                "VAREJO",
                StatusConta.ATIVA
        );
        clienteRepo.salvar(cliente);

        assertEquals(1, clienteRepo.listarTodos().size());
        assertTrue(eventosCapturados.isEmpty());
    }

    @Test
    void devePersistirRelacionamentosEntreClientePedidoProdutoEItem() {
        RepositorioOrm<Produto, Integer> produtoRepo =
                new RepositorioOrm<>(conexao, Produto.class, eventosCapturados::add, false);
        RepositorioOrm<PedidoVenda, Integer> pedidoRepo =
                new RepositorioOrm<>(conexao, PedidoVenda.class, eventosCapturados::add, false);
        RepositorioOrm<ItemPedido, Integer> itemRepo =
                new RepositorioOrm<>(conexao, ItemPedido.class, eventosCapturados::add, false);

        Cliente cliente = clienteRepo.salvar(new Cliente(
                "Fernanda Ribeiro Lima",
                "DOC-2026-003",
                "2026-05-01",
                "ATACADO",
                StatusConta.ATIVA
        ));
        Produto produto = produtoRepo.salvar(new Produto("SKU-MON-27", "Monitor IPS 27 Polegadas", 1450.00));
        PedidoVenda pedido = pedidoRepo.salvar(new PedidoVenda(cliente, "2026-11-30T14:30:00", 2900.00));
        ItemPedido item = itemRepo.salvar(new ItemPedido(pedido, produto, 2));

        ItemPedido carregado = itemRepo.buscarPorId(item.getId()).orElseThrow();
        assertEquals(2, carregado.getQuantidade());
        assertEquals("SKU-MON-27", carregado.getProduto().getSku());
        assertEquals("DOC-2026-003", carregado.getPedido().getCliente().getCodigoFiscal());
    }
}
