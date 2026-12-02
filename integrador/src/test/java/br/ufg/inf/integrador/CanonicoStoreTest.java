package br.ufg.inf.integrador;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import br.ufg.inf.integrador.model.MapeamentoID;
import br.ufg.inf.integrador.persistencia.CanonicoStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/** Testes da persistência do modelo canônico e do mapeamento de ids (base do idempotência). */
class CanonicoStoreTest {

    @TempDir
    Path tmp;

    @Test
    void salvaEEncontraMapeamentoPorIdSga() {
        try (CanonicoStore store = new CanonicoStore(tmp.resolve("t.db").toString())) {
            EstudanteCanonico c = new EstudanteCanonico();
            c.setIdCanonico("uuid-1");
            c.setPrenome("Ana");
            store.salvar(c);
            store.salvar(new MapeamentoID("uuid-1", "10", "abc123", "2026-12-01T10:00:00Z"));

            Optional<MapeamentoID> m = store.mapeamentoPorIdSGA("10");
            assertTrue(m.isPresent());
            assertEquals("abc123", m.get().getIdSB());
            assertEquals("uuid-1", m.get().getIdCanonico());
            assertTrue(store.mapeamentoPorIdSGA("999").isEmpty());
        }
    }

    @Test
    void removerApagaCanonicoEMapeamento() {
        try (CanonicoStore store = new CanonicoStore(tmp.resolve("t2.db").toString())) {
            EstudanteCanonico c = new EstudanteCanonico();
            c.setIdCanonico("uuid-2");
            store.salvar(c);
            store.salvar(new MapeamentoID("uuid-2", "20", "def456", "2026-12-01T10:00:00Z"));

            store.remover("uuid-2");

            assertTrue(store.canonico("uuid-2").isEmpty());
            assertTrue(store.mapeamentoPorIdSGA("20").isEmpty());
            assertEquals(0, store.totalCanonicos());
        }
    }

    @Test
    void salvarMapeamentoDuasVezesAtualiza() {
        try (CanonicoStore store = new CanonicoStore(tmp.resolve("t3.db").toString())) {
            store.salvar(new MapeamentoID("uuid-3", "30", "x", "t1"));
            store.salvar(new MapeamentoID("uuid-3", "30", "x", "t2"));
            assertEquals("t2", store.mapeamentoPorIdSGA("30").orElseThrow().getUltimaAtualizacao());
        }
    }
}
