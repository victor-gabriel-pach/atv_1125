package br.ufg.inf.spd.integrador.rotas;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.processador.ExtratorEventoProcessor;
import br.ufg.inf.spd.integrador.processador.ProcessadorOdmParaOrm;
import br.ufg.inf.spd.integrador.processador.ProcessadorOrmParaOdm;
import br.ufg.inf.spd.integrador.processador.ProcessadorRegistroCanonico;
import br.ufg.inf.spd.integrador.processador.TradutorCanonico;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import org.apache.camel.Exchange;
import org.apache.camel.builder.RouteBuilder;

public class RotaIntegracaoCamel extends RouteBuilder {

    public static final String ENDPOINT_ENTRADA = "direct:eventos-pubsub";

    private final CatalogoCanonico catalogo;
    private final ConexaoSqlite conexaoOrm;
    private final String urlBaseOdm;
    private final TradutorCanonico tradutor = new TradutorCanonico();

    public RotaIntegracaoCamel(CatalogoCanonico catalogo, ConexaoSqlite conexaoOrm, String urlBaseOdm) {
        this.catalogo = catalogo;
        this.conexaoOrm = conexaoOrm;
        this.urlBaseOdm = urlBaseOdm;
    }

    @Override
    public void configure() {
        from(ENDPOINT_ENTRADA)
                .routeId("roteador-eventos-pubsub")
                .log("[Camel Router] Evento recebido do canal: ${body}")
                .process(new ExtratorEventoProcessor())
                .choice()
                    .when(simple("${exchangeProperty.origemEvento} == 'ORM' && ${exchangeProperty.entidadeEvento} == 'Cliente'"))
                        .to("direct:sincronizar-orm-odm")
                    .when(simple("${exchangeProperty.origemEvento} == 'ODM' && ${exchangeProperty.entidadeEvento} == 'Destinatario'"))
                        .to("direct:sincronizar-odm-orm")
                    .otherwise()
                        .log("[Camel Router] Evento descartado (entidade fora do escopo compartilhado): origem=${exchangeProperty.origemEvento}, entidade=${exchangeProperty.entidadeEvento}")
                .end();

        from("direct:sincronizar-orm-odm")
                .routeId("fluxo-orm-para-odm")
                .process(new ProcessadorOrmParaOdm(catalogo, tradutor, urlBaseOdm))
                .choice()
                    .when(exchangeProperty(ProcessadorOrmParaOdm.PROP_IGNORAR_HTTP).isNotEqualTo(true))
                        .setHeader(Exchange.CONTENT_TYPE, constant("application/json;charset=UTF-8"))
                        .log("[Camel ORM->ODM] Enviando ${header.CamelHttpMethod} para ${header.destinoHttp} | Payload=${body}")
                        .toD("${header.destinoHttp}")
                        .log("[Camel ORM->ODM] Resposta HTTP=${header.CamelHttpResponseCode} | Body=${body}")
                        .process(new ProcessadorRegistroCanonico(catalogo))
                    .otherwise()
                        .log("[Camel ORM->ODM] Operacao ignorada sem chamada remota")
                .end();

        from("direct:sincronizar-odm-orm")
                .routeId("fluxo-odm-para-orm")
                .log("[Camel ODM->ORM] Aplicando sincronizacao reversa de Destinatario para Cliente")
                .process(new ProcessadorOdmParaOrm(catalogo, tradutor, conexaoOrm));
    }
}
