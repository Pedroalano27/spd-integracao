package br.ufg.inf.sga;

import br.ufg.inf.sga.model.Estudante;
import br.ufg.inf.sga.persistencia.Database;
import br.ufg.inf.sga.persistencia.Repositorio;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Testes do CRUD via ORM (sem Redis: a publicação de eventos fica desabilitada). */
class RepositorioTest {

    @TempDir
    Path tmp;

    private Database database;
    private Repositorio<Estudante, Integer> repo;

    @BeforeEach
    void setUp() {
        database = new Database(tmp.resolve("teste.sqlite").toString());
        repo = new Repositorio<>(database, Estudante.class, null);
        repo.setEnableCrudPublishing(false);
    }

    @AfterEach
    void tearDown() {
        database.close();
    }

    @Test
    void createGeraIdELeituraRetornaOsDados() {
        Estudante criado = repo.create(new Estudante("Ana Souza", "10/05/2000", 111));
        assertTrue(criado.getId() > 0);

        Estudante lido = repo.loadFromId(criado.getId());
        assertEquals("Ana Souza", lido.getNomeCompleto());
        assertEquals("QUITADO", lido.getStatusEmprestimoLivros());
    }

    @Test
    void updateAlteraOsDados() {
        Estudante e = repo.create(new Estudante("Nome Original", "01/01/2001", 222));
        e.setNomeCompleto("Nome Atualizado");
        repo.update(e);
        assertEquals("Nome Atualizado", repo.loadFromId(e.getId()).getNomeCompleto());
    }

    @Test
    void deleteRemoveOEstudante() {
        Estudante e = repo.create(new Estudante("Para Remover", "01/01/2002", 333));
        repo.delete(e);
        assertNull(repo.loadFromId(e.getId()));
    }

    @Test
    void loadAllRetornaTodos() {
        repo.create(new Estudante("A", "01/01/2000", 1));
        repo.create(new Estudante("B", "01/01/2000", 2));
        assertEquals(2, repo.loadAll().size());
    }
}
