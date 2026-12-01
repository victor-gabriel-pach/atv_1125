package br.ufg.inf.spd.integrador.processador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.integrador.canonico.VinculoIdentidade;
import br.ufg.inf.spd.odm.documento.Destinatario;
import br.ufg.inf.spd.orm.eventos.EventoDominio;
import br.ufg.inf.spd.orm.eventos.TipoOperacao;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.util.Optional;

public class ProcessadorOrmParaOdm implements Processor {

    public static final String PROP_CANONICO = "canonicoEmTransito";
    public static final String PROP_ID_ORM = "idOrmEmTransito";
    public static final String PROP_ID_CANONICO_REMOCAO = "idCanonicoRemocao";
    public static final String PROP_IGNORAR_HTTP = "ignorarEnvioHttp";
    public static final String HEADER_DESTINO_HTTP = "destinoHttp";

    private final CatalogoCanonico catalogo;
    private final TradutorCanonico tradutor;
    private final String urlBaseOdm;
    private final Gson gson = new Gson();

    public ProcessadorOrmParaOdm(CatalogoCanonico catalogo, TradutorCanonico tradutor, String urlBaseOdm) {
        this.catalogo = catalogo;
        this.tradutor = tradutor;
        this.urlBaseOdm = urlBaseOdm.endsWith("/")
                ? urlBaseOdm.substring(0, urlBaseOdm.length() - 1)
                : urlBaseOdm;
    }

    @Override
    public void process(Exchange exchange) {
        EventoDominio evento = exchange.getProperty(ExtratorEventoProcessor.PROP_EVENTO, EventoDominio.class);
        if (evento == null) {
            exchange.setProperty(PROP_IGNORAR_HTTP, true);
            return;
        }

        JsonObject jsonPayload = JsonParser.parseString(evento.getPayloadJson()).getAsJsonObject();
        String idOrm = jsonPayload.has("id") && !jsonPayload.get("id").isJsonNull()
                ? jsonPayload.get("id").getAsString()
                : null;

        Optional<VinculoIdentidade> vinculoOpt = catalogo.buscarPorIdOrm(idOrm);
        TipoOperacao operacao = evento.getOperacao();

        if (operacao == TipoOperacao.DELETE) {
            if (vinculoOpt.isEmpty() || vinculoOpt.get().getIdOdm() == null) {
                exchange.setProperty(PROP_IGNORAR_HTTP, true);
                return;
            }
            VinculoIdentidade vinculo = vinculoOpt.get();
            exchange.setProperty(PROP_ID_CANONICO_REMOCAO, vinculo.getIdCanonico());
            exchange.getIn().setHeader(Exchange.HTTP_METHOD, "DELETE");
            exchange.getIn().setHeader(HEADER_DESTINO_HTTP, montarEndpoint("/api/destinatarios/" + vinculo.getIdOdm()));
            exchange.getIn().setBody("");
            return;
        }

        ParceiroCanonico baseExistente = vinculoOpt
                .flatMap(v -> catalogo.buscarCanonicoPorId(v.getIdCanonico()))
                .orElse(null);

        ParceiroCanonico canonico = tradutor.clienteOrmParaCanonico(evento.getPayloadJson(), baseExistente);
        String idOdmExistente = vinculoOpt.map(VinculoIdentidade::getIdOdm).orElse(null);
        Destinatario destinatario = tradutor.canonicoParaDestinatarioOdm(canonico, idOdmExistente);

        exchange.setProperty(PROP_CANONICO, canonico);
        exchange.setProperty(PROP_ID_ORM, idOrm);
        exchange.getIn().setBody(gson.toJson(destinatario));

        if (operacao == TipoOperacao.UPDATE && idOdmExistente != null && !idOdmExistente.isBlank()) {
            exchange.getIn().setHeader(Exchange.HTTP_METHOD, "PUT");
            exchange.getIn().setHeader(HEADER_DESTINO_HTTP, montarEndpoint("/api/destinatarios/" + idOdmExistente));
        } else if (operacao == TipoOperacao.CREATE && idOdmExistente != null && !idOdmExistente.isBlank()) {
            // Reentrega idempotente de evento CREATE para registro ja vinculado
            exchange.getIn().setHeader(Exchange.HTTP_METHOD, "PUT");
            exchange.getIn().setHeader(HEADER_DESTINO_HTTP, montarEndpoint("/api/destinatarios/" + idOdmExistente));
        } else {
            exchange.getIn().setHeader(Exchange.HTTP_METHOD, "POST");
            exchange.getIn().setHeader(HEADER_DESTINO_HTTP, montarEndpoint("/api/destinatarios"));
        }
    }

    private String montarEndpoint(String caminho) {
        return urlBaseOdm + caminho + "?sincronizado=true&throwExceptionOnFailure=false&bridgeEndpoint=true";
    }
}
