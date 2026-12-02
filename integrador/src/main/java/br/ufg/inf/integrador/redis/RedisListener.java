package br.ufg.inf.integrador.redis;

import br.ufg.inf.publicador.RedisPublisher;
import io.lettuce.core.RedisClient;
import io.lettuce.core.pubsub.RedisPubSubAdapter;
import io.lettuce.core.pubsub.StatefulRedisPubSubConnection;
import org.apache.camel.ProducerTemplate;

/**
 * Assinante do canal Pub/Sub do Redis. Cada mensagem recebida é encaminhada
 * para a rota do Camel (endpoint direct:crud) por meio do ProducerTemplate.
 */
public class RedisListener {

    private final ProducerTemplate producer;
    private final String redisUri;
    private final String endpointDestino;
    private RedisClient client;
    private StatefulRedisPubSubConnection<String, String> connection;

    public RedisListener(ProducerTemplate producer, String redisUri, String endpointDestino) {
        this.producer = producer;
        this.redisUri = redisUri;
        this.endpointDestino = endpointDestino;
    }

    public void start() {
        client = RedisClient.create(redisUri);
        connection = client.connectPubSub();

        connection.addListener(new RedisPubSubAdapter<String, String>() {
            @Override
            public void message(String channel, String message) {
                System.out.printf("🔔 [%s] %s%n", channel, message);
                producer.sendBody(endpointDestino, message);
            }
        });

        connection.sync().subscribe(RedisPublisher.CHANNEL);
        System.out.println("🟢 Escutando canal Redis: " + RedisPublisher.CHANNEL);
    }

    public void stop() {
        if (connection != null) {
            connection.close();
        }
        if (client != null) {
            client.shutdown();
        }
    }
}
