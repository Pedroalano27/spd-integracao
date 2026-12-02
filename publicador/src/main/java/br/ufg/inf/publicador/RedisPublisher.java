package br.ufg.inf.publicador;

import com.google.gson.Gson;
import io.lettuce.core.RedisClient;
import io.lettuce.core.api.StatefulRedisConnection;

/**
 * Publicador do canal Publicador-Assinante (Publish-Subscribe Channel) {@value #CHANNEL}.
 * A conexão com o Redis é aberta somente na primeira publicação.
 */
public class RedisPublisher implements AutoCloseable {

    public static final String CHANNEL = "crud-channel";

    private final String uri;
    private final Gson gson = new Gson();
    private RedisClient client;
    private StatefulRedisConnection<String, String> connection;

    public RedisPublisher() {
        this(System.getenv().getOrDefault("REDIS_URL", "redis://localhost:6379"));
    }

    public RedisPublisher(String uri) {
        this.uri = uri;
    }

    public synchronized void publishOperation(CrudOperation operation) {
        if (connection == null) {
            client = RedisClient.create(uri);
            connection = client.connect();
        }
        connection.sync().publish(CHANNEL, gson.toJson(operation));
    }

    @Override
    public synchronized void close() {
        if (connection != null) {
            connection.close();
            client.shutdown();
            connection = null;
        }
    }
}
