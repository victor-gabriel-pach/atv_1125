package br.ufg.inf.spd.orm.eventos;

import com.google.gson.Gson;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

public class PublicadorRedisOrm implements EmissorEvento, AutoCloseable {

    public static final String CANAL_PADRAO = "canal-eventos-persistencia";
    public static final String URI_PADRAO = "redis://localhost:6379";

    private static final Logger log = LoggerFactory.getLogger(PublicadorRedisOrm.class);

    private final String redisUri;
    private final String canal;
    private final Gson gson = new Gson();
    private RedisClient client;

    public PublicadorRedisOrm() {
        this(URI_PADRAO, CANAL_PADRAO);
    }

    public PublicadorRedisOrm(String redisUri, String canal) {
        this.redisUri = redisUri;
        this.canal = canal;
    }

    private synchronized RedisClient obterCliente() {
        if (client == null) {
            client = RedisClient.create(redisUri);
            client.setDefaultTimeout(Duration.ofSeconds(2));
        }
        return client;
    }

    @Override
    public void emitir(EventoDominio evento) {
        String mensagemJson = gson.toJson(evento);
        try (StatefulRedisConnection<String, String> conexao = obterCliente().connect()) {
            long assinantes = conexao.sync().publish(canal, mensagemJson);
            log.info("[ORM -> Redis] Evento publicado no canal '{}' ({} assinantes): {} {}",
                    canal, assinantes, evento.getOperacao(), evento.getEntidade());
        } catch (Exception e) {
            log.warn("[ORM -> Redis] Nao foi possivel publicar evento no Redis ({}): {}",
                    redisUri, e.getMessage());
        }
    }

    @Override
    public synchronized void close() {
        if (client != null) {
            client.shutdown();
            client = null;
        }
    }
}
