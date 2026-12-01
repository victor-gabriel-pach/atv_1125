package br.ufg.inf.spd.integrador.processador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.canonico.ParceiroCanonico;
import br.ufg.inf.spd.integrador.canonico.VinculoIdentidade;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProcessadorRegistroCanonico implements Processor {

    private static final Logger log = LoggerFactory.getLogger(ProcessadorRegistroCanonico.class);

    private final CatalogoCanonico catalogo;

    public ProcessadorRegistroCanonico(CatalogoCanonico catalogo) {
        this.catalogo = catalogo;
    }

    @Override
    public void process(Exchange exchange) {
        Integer statusHttp = exchange.getMessage().getHeader(Exchange.HTTP_RESPONSE_CODE, Integer.class);
        if (statusHttp != null && (statusHttp < 200 || statusHttp >= 300)) {
            log.warn("[Integrador] Destino ODM retornou HTTP {}. Sincronizacao canonica abortada.", statusHttp);
            return;
        }

        String operacao = exchange.getProperty(ExtratorEventoProcessor.PROP_OPERACAO, String.class);
        if ("DELETE".equalsIgnoreCase(operacao)) {
            String idCanonico = exchange.getProperty(ProcessadorOrmParaOdm.PROP_ID_CANONICO_REMOCAO, String.class);
            catalogo.removerPorIdCanonico(idCanonico);
            log.info("[Integrador] Registro canonico removido apos DELETE: idCanonico={}", idCanonico);
            return;
        }

        ParceiroCanonico canonico = exchange.getProperty(ProcessadorOrmParaOdm.PROP_CANONICO, ParceiroCanonico.class);
        String idOrm = exchange.getProperty(ProcessadorOrmParaOdm.PROP_ID_ORM, String.class);
        if (canonico == null) {
            return;
        }

        String corpoResposta = exchange.getMessage().getBody(String.class);
        String idOdm = null;
        if (corpoResposta != null && !corpoResposta.isBlank()) {
            JsonObject json = JsonParser.parseString(corpoResposta).getAsJsonObject();
            if (json.has("id") && !json.get("id").isJsonNull()) {
                idOdm = json.get("id").getAsString();
            }
        }

        VinculoIdentidade vinculo = catalogo.registrarSincronizacao(canonico, idOrm, idOdm);
        log.info("[Integrador] Modelo canonico sincronizado (ORM -> ODM): {}", vinculo);
    }
}
