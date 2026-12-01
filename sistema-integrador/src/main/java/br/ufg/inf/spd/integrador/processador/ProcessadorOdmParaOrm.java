package br.ufg.inf.spd.integrador.processador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.integrador.canonico.VinculoIdentidade;
import br.ufg.inf.spd.orm.dominio.Cliente;
import br.ufg.inf.spd.orm.eventos.EventoDominio;
import br.ufg.inf.spd.orm.eventos.TipoOperacao;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import br.ufg.inf.spd.orm.persistencia.RepositorioOrm;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Optional;

public class ProcessadorOdmParaOrm implements Processor {

    private static final Logger log = LoggerFactory.getLogger(ProcessadorOdmParaOrm.class);

    private final CatalogoCanonico catalogo;
    private final TradutorCanonico tradutor;
    private final RepositorioOrm<Cliente, Integer> clienteRepoInterno;

    public ProcessadorOdmParaOrm(CatalogoCanonico catalogo, TradutorCanonico tradutor, ConexaoSqlite conexaoOrm) {
        this.catalogo = catalogo;
        this.tradutor = tradutor;
        // Publicacao desativada para evitar loop infinito de eventos
        this.clienteRepoInterno = new RepositorioOrm<>(conexaoOrm, Cliente.class, false);
    }

    @Override
    public void process(Exchange exchange) {
        EventoDominio evento = exchange.getProperty(ExtratorEventoProcessor.PROP_EVENTO, EventoDominio.class);
        if (evento == null) {
            return;
        }

        JsonObject json = JsonParser.parseString(evento.getPayloadJson()).getAsJsonObject();
        String idOdm = json.has("id") && !json.get("id").isJsonNull() ? json.get("id").getAsString() : null;
        String docBruto = json.has("documentoBase") && !json.get("documentoBase").isJsonNull()
                ? json.get("documentoBase").getAsString()
                : null;
        String docNorm = tradutor.normalizarDocumento(docBruto);

        Optional<VinculoIdentidade> vinculoOpt = catalogo.buscarPorIdOdm(idOdm);
        if (vinculoOpt.isEmpty() && !docNorm.isEmpty()) {
            vinculoOpt = catalogo.buscarPorDocumento(docNorm);
        }

        TipoOperacao operacao = evento.getOperacao();
        if (operacao == TipoOperacao.DELETE) {
            vinculoOpt.ifPresent(vinculo -> {
                if (vinculo.getIdOrm() != null) {
                    clienteRepoInterno.removerPorId(Integer.parseInt(vinculo.getIdOrm()));
                }
                catalogo.removerPorIdCanonico(vinculo.getIdCanonico());
                log.info("[Integrador] Cliente removido no ORM a partir de evento ODM: {}", vinculo);
            });
            return;
        }

        ParceiroCanonico baseExistente = vinculoOpt
                .flatMap(v -> catalogo.buscarCanonicoPorId(v.getIdCanonico()))
                .orElse(null);

        ParceiroCanonico canonico = tradutor.destinatarioOdmParaCanonico(evento.getPayloadJson(), baseExistente);
        Integer idOrm = vinculoOpt
                .map(VinculoIdentidade::getIdOrm)
                .filter(s -> !s.isBlank())
                .map(Integer::parseInt)
                .orElse(null);

        Cliente cliente = tradutor.canonicoParaClienteOrm(canonico, idOrm);
        if (idOrm != null && clienteRepoInterno.buscarPorId(idOrm).isPresent()) {
            clienteRepoInterno.atualizar(cliente);
        } else {
            cliente = clienteRepoInterno.salvar(cliente);
        }

        VinculoIdentidade vinculo = catalogo.registrarSincronizacao(
                canonico,
                String.valueOf(cliente.getId()),
                idOdm
        );
        log.info("[Integrador] Modelo canonico sincronizado (ODM -> ORM): {}", vinculo);
    }
}
