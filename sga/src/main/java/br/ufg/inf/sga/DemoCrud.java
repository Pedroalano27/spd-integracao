package br.ufg.inf.sga;

import br.ufg.inf.publicador.RedisPublisher;
import br.ufg.inf.sga.model.Estudante;
import br.ufg.inf.sga.persistencia.Database;
import br.ufg.inf.sga.persistencia.Repositorio;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Demonstração de ponta a ponta: executa CREATE, UPDATE e DELETE de um Estudante no SGA
 * (ORM/SQLite) e consulta o SB (ODM/MongoDB) após cada operação para mostrar a sincronização.
 * Requer Redis, MongoDB, SB e integrador em execução.
 */
public class DemoCrud {

    private static final String SB_URL = System.getenv().getOrDefault("SB_URL", "http://localhost:8080");

    public static void main(String[] args) throws Exception {
        try (Database db = new Database("sga.db");
             RedisPublisher publisher = new RedisPublisher()) {

            Repositorio<Estudante, Integer> estudantes = new Repositorio<>(db, Estudante.class, publisher);

            System.out.println("=== 1) CREATE no SGA ===");
            Estudante e = new Estudante("João da Silva", "01/01/2000", 123456);
            estudantes.create(e);
            System.out.println("SGA gravou: " + e);
            aguardarEImprimirSb("SB após CREATE");

            System.out.println("=== 2) UPDATE no SGA ===");
            e.setNomeCompleto("João Pedro da Silva");
            estudantes.update(e);
            System.out.println("SGA atualizou: " + e);
            aguardarEImprimirSb("SB após UPDATE");

            System.out.println("=== 3) DELETE no SGA ===");
            estudantes.delete(e);
            System.out.println("SGA removeu o estudante id=" + e.getId());
            aguardarEImprimirSb("SB após DELETE");
        }
    }

    private static void aguardarEImprimirSb(String titulo) throws Exception {
        Thread.sleep(3000); // tempo para o evento percorrer Redis -> Camel -> SB
        HttpResponse<String> resposta = HttpClient.newHttpClient().send(
                HttpRequest.newBuilder(URI.create(SB_URL + "/usuarios")).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        System.out.println("   [" + titulo + "] GET /usuarios -> " + resposta.statusCode() + " " + resposta.body());
    }
}
