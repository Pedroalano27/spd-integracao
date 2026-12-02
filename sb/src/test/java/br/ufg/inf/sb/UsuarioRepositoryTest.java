package br.ufg.inf.sb;

import br.ufg.inf.sb.model.Usuario;
import br.ufg.inf.sb.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.data.mongo.DataMongoTest;

import static org.junit.jupiter.api.Assertions.*;

/** Teste de integração do ODM. Requer um MongoDB em localhost:27017 (ver README). */
@DataMongoTest
class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository repo;

    @Test
    void salvaLeEremoveUmUsuario() {
        Usuario u = new Usuario();
        u.setPrenome("Maria");
        u.setSobrenome("de Souza");
        u.setSituacaoMatricula("ATIVO");

        Usuario salvo = repo.save(u);
        assertNotNull(salvo.getId());

        Usuario lido = repo.findById(salvo.getId()).orElseThrow();
        assertEquals("Maria", lido.getPrenome());
        assertEquals("de Souza", lido.getSobrenome());

        repo.deleteById(salvo.getId());
        assertTrue(repo.findById(salvo.getId()).isEmpty());
    }
}
