package br.ufg.inf.spd.integrador;

import br.ufg.inf.spd.integrador.canonico.CatalogoCanonico;
import br.ufg.inf.spd.integrador.mensageria.AssinantePubSubRedis;
import br.ufg.inf.spd.integrador.rotas.RotaIntegracaoCamel;
import br.ufg.inf.spd.orm.eventos.PublicadorRedisOrm;
import br.ufg.inf.spd.orm.persistencia.ConexaoSqlite;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;

public class AplicacaoIntegrador {

    public static final String BANCO_COMERCIAL_PADRAO = "comercial.sqlite";
    public static final String BANCO_CANONICO_PADRAO = "catalogo_canonico.sqlite";
    public static final String URL_ODM_PADRAO = "http://localhost:8085";

    public static void main(String[] args) throws Exception {
        String bancoComercial = System.getProperty("banco.orm", BANCO_COMERCIAL_PADRAO);
        String bancoCanonico = System.getProperty("banco.canonico", BANCO_CANONICO_PADRAO);
        String urlOdm = System.getProperty("url.odm", URL_ODM_PADRAO);
        String redisUri = System.getProperty("redis.uri", PublicadorRedisOrm.URI_PADRAO);
        String canal = System.getProperty("redis.canal", PublicadorRedisOrm.CANAL_PADRAO);

        CatalogoCanonico catalogo = new CatalogoCanonico(bancoCanonico);
        ConexaoSqlite conexaoOrm = new ConexaoSqlite(bancoComercial);

        CamelContext camelContext = new DefaultCamelContext();
        camelContext.addRoutes(new RotaIntegracaoCamel(catalogo, conexaoOrm, urlOdm));
        camelContext.start();

        AssinantePubSubRedis assinante = new AssinantePubSubRedis(
                redisUri,
                canal,
                camelContext.createProducerTemplate()
        );
        assinante.iniciar();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            assinante.close();
            try {
                camelContext.stop();
            } catch (Exception ignored) {
            }
            conexaoOrm.close();
            catalogo.close();
        }));

        System.out.println("Sistema Integrador ativo. Escutando canal Redis '" + canal + "' -> ODM em " + urlOdm);
        Thread.currentThread().join();
    }
}
