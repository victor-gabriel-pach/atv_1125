package br.ufg.inf.spd.integrador.mensageria;

import br.ufg.inf.spd.integrador.rotas.RotaIntegracaoCamel;
import io.lettuce.core.RedisClient;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.apache.camel.ProducerTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AssinantePubSubRedis implements AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(AssinantePubSubRedis.class);

    private final String redisUri;
    private final String canal;
    private final ProducerTemplate producerTemplate;
    private RedisClient client;
    private StatefulRedisPubSubConnection<String, String> pubSubConnection;

    public AssinantePubSubRedis(String redisUri, String canal, ProducerTemplate producerTemplate) {
        this.redisUri = redisUri;
        this.canal = canal;
        this.producerTemplate = producerTemplate;
    }

    public void iniciar() {
        this.client = RedisClient.create(redisUri);
        this.pubSubConnection = client.connectPubSub();

        pubSubConnection.addListener(new RedisPubSubAdapter<String, String>() {
            @Override
            public void message(String channel, String message) {
                log.info("[Redis Pub/Sub] Mensagem capturada no canal '{}'", channel);
                producerTemplate.sendBody(RotaIntegracaoCamel.ENDPOINT_ENTRADA, message);
            }
        });

        pubSubConnection.sync().subscribe(canal);
        log.info("[Redis Pub/Sub] Escutando eventos no canal '{}' em {}", canal, redisUri);
    }

    @Override
    public void close() {
        if (pubSubConnection != null) {
            pubSubConnection.close();
        }
        if (client != null) {
            client.shutdown();
        }
    }
}
