package br.ufg.inf.integrador;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import br.ufg.inf.integrador.processor.EstudanteTranslator;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Testes dos tradutores SGA -> canônico -> SB (funções puras, sem infraestrutura). */
class EstudanteTranslatorTest {

    private static final String ESTUDANTE_JSON =
            "{\"id\":7,\"nomeCompleto\":\"João Pedro da Silva\",\"dataDeNascimento\":\"01/01/2000\","
                    + "\"matricula\":123456,\"statusEmprestimoLivros\":\"EM_ABERTO\"}";

    @Test
    void separaPrenomeESobrenome() {
        assertArrayEquals(new String[] {"João", "Pedro da Silva"},
                EstudanteTranslator.separarNome("João Pedro da Silva"));
        assertArrayEquals(new String[] {"Maria", ""}, EstudanteTranslator.separarNome("  Maria "));
        assertArrayEquals(new String[] {"", ""}, EstudanteTranslator.separarNome(null));
    }

    @Test
    void extraiIdDoSga() {
        assertEquals("7", EstudanteTranslator.extrairIdSGA(ESTUDANTE_JSON));
    }

    @Test
    void traduzSgaParaCanonico() {
        EstudanteCanonico c = EstudanteTranslator.sgaParaCanonico(ESTUDANTE_JSON, "uuid-1");

        assertEquals("uuid-1", c.getIdCanonico());
        assertEquals("João", c.getPrenome());
        assertEquals("Pedro da Silva", c.getSobrenome());
        assertEquals("João Pedro da Silva", c.getNomeCompleto());
        assertEquals("123456", c.getMatricula());
        assertEquals("EM_ABERTO", c.getStatusBiblioteca());
        assertEquals("ATIVO", c.getStatusAcademico());
    }

    @Test
    void traduzCanonicoParaUsuarioDoSb() {
        EstudanteCanonico c = EstudanteTranslator.sgaParaCanonico(ESTUDANTE_JSON, "uuid-1");
        JsonObject usuario = JsonParser.parseString(EstudanteTranslator.canonicoParaUsuarioJson(c)).getAsJsonObject();

        assertEquals("João", usuario.get("prenome").getAsString());
        assertEquals("Pedro da Silva", usuario.get("sobrenome").getAsString());
        assertEquals("ATIVO", usuario.get("situacaoMatricula").getAsString());
        assertFalse(usuario.has("matricula"), "o SB não conhece a matrícula do SGA");
    }
}
