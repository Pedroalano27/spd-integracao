package br.ufg.inf.integrador;

import br.ufg.inf.integrador.persistencia.CanonicoStore;
import br.ufg.inf.integrador.redis.RedisListener;
import br.ufg.inf.integrador.routes.CrudTransformRoute;
import org.apache.camel.CamelContext;
import org.apache.camel.impl.DefaultCamelContext;

/**
 * Ponto de entrada do integrador. Variáveis de ambiente opcionais:
 * REDIS_URL (padrão redis://localhost:6379), SB_URL (padrão http://localhost:8080)
 * e INTEGRADOR_DB (padrão integrador.db).
 */
public class Main {

    public static void main(String[] args) throws Exception {
        String redisUrl = System.getenv().getOrDefault("REDIS_URL", "redis://localhost:6379");
        String sbUrl = System.getenv().getOrDefault("SB_URL", "http://localhost:8080");
        String dbArquivo = System.getenv().getOrDefault("INTEGRADOR_DB", "integrador.db");

        CanonicoStore store = new CanonicoStore(dbArquivo);

        CamelContext context = new DefaultCamelContext();
        context.addRoutes(new CrudTransformRoute(store, sbUrl));
        context.start();

        RedisListener listener = new RedisListener(
                context.createProducerTemplate(), redisUrl, CrudTransformRoute.ENTRADA);
        listener.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            listener.stop();
            try {
                context.stop();
            } catch (Exception e) {
                // ignora no encerramento
            }
            store.close();
        }));

        Thread.currentThread().join();   // mantém a aplicação viva aguardando eventos
    }
}
