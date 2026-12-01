package br.ufg.inf.spd.odm.eventos;

import com.google.gson.Gson;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class PublicadorRedisOdm {

    private static final Logger log = LoggerFactory.getLogger(PublicadorRedisOdm.class);

    private final String redisUri;
    private final String canal;
    private final boolean ativo;
    private final Gson gson = new Gson();
    private RedisClient client;

    public PublicadorRedisOdm(
            @Value("${integracao.redis.uri:redis://localhost:6379}") String redisUri,
            @Value("${integracao.redis.canal:canal-eventos-persistencia}") String canal,
            @Value("${integracao.redis.ativo:true}") boolean ativo) {
        this.redisUri = redisUri;
        this.canal = canal;
        this.ativo = ativo;
    }

    private synchronized RedisClient obterCliente() {
        if (client == null) {
            client = RedisClient.create(redisUri);
            client.setDefaultTimeout(Duration.ofSeconds(2));
        }
        return client;
    }

    public void publicar(String entidade, String operacao, Object objeto) {
        if (!ativo) {
            return;
        }
        MensagemEventoOdm evento = new MensagemEventoOdm(entidade, operacao, gson.toJson(objeto));
        String json = gson.toJson(evento);
        try (StatefulRedisConnection<String, String> conexao = obterCliente().connect()) {
            long assinantes = conexao.sync().publish(canal, json);
            log.info("[ODM -> Redis] Evento publicado no canal '{}' ({} assinantes): {} {}",
                    canal, assinantes, operacao, entidade);
        } catch (Exception e) {
            log.warn("[ODM -> Redis] Falha ao publicar evento no Redis ({}): {}", redisUri, e.getMessage());
        }
    }

    @PreDestroy
    public synchronized void encerrar() {
        if (client != null) {
            client.shutdown();
            client = null;
        }
    }
}
