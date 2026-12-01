package br.ufg.inf.spd.integrador.processador;

import br.ufg.inf.spd.orm.eventos.EventoDominio;
import com.google.gson.Gson;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

public class ExtratorEventoProcessor implements Processor {

    public static final String PROP_EVENTO = "eventoDominio";
    public static final String PROP_ORIGEM = "origemEvento";
    public static final String PROP_ENTIDADE = "entidadeEvento";
    public static final String PROP_OPERACAO = "operacaoEvento";

    private final Gson gson = new Gson();

    @Override
    public void process(Exchange exchange) {
        String mensagemBruta = exchange.getIn().getBody(String.class);
        EventoDominio evento = gson.fromJson(mensagemBruta, EventoDominio.class);

        if (evento == null || evento.getOrigem() == null || evento.getOperacao() == null || evento.getEntidade() == null) {
            exchange.setProperty(PROP_ORIGEM, "DESCONHECIDA");
            exchange.setProperty(PROP_ENTIDADE, "DESCONHECIDA");
            exchange.setProperty(PROP_OPERACAO, "DESCONHECIDA");
            return;
        }

        exchange.setProperty(PROP_EVENTO, evento);
        exchange.setProperty(PROP_ORIGEM, evento.getOrigem().name());
        exchange.setProperty(PROP_ENTIDADE, evento.getEntidade());
        exchange.setProperty(PROP_OPERACAO, evento.getOperacao().name());
    }
}
