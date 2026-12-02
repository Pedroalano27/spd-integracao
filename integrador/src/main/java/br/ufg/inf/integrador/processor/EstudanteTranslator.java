package br.ufg.inf.integrador.processor;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Tradutores de mensagens (Message Translator) em torno do Modelo de Dados Canônico:
 * SGA (Estudante) -> canônico -> SB (Usuario). Funções puras, fáceis de testar.
 */
public final class EstudanteTranslator {

    private static final String STATUS_ACADEMICO_PADRAO = "ATIVO";
    private static final String STATUS_BIBLIOTECA_PADRAO = "QUITADO";

    private EstudanteTranslator() {
    }

    /** Extrai o id (inteiro do SGA) do JSON de um Estudante. */
    public static String extrairIdSGA(String estudanteJson) {
        JsonObject json = JsonParser.parseString(estudanteJson).getAsJsonObject();
        return json.has("id") && !json.get("id").isJsonNull() ? json.get("id").getAsString() : null;
    }

    /** Tradutor 1: Estudante (SGA, JSON) -> EstudanteCanonico. */
    public static EstudanteCanonico sgaParaCanonico(String estudanteJson, String idCanonico) {
        JsonObject json = JsonParser.parseString(estudanteJson).getAsJsonObject();

        String nomeCompleto = texto(json, "nomeCompleto");
        String[] partes = separarNome(nomeCompleto);

        EstudanteCanonico c = new EstudanteCanonico();
        c.setIdCanonico(idCanonico);
        c.setNomeCompleto(nomeCompleto);
        c.setPrenome(partes[0]);
        c.setSobrenome(partes[1]);
        c.setDataDeNascimento(texto(json, "dataDeNascimento"));
        c.setMatricula(texto(json, "matricula"));
        String statusBib = texto(json, "statusEmprestimoLivros");
        c.setStatusBiblioteca(statusBib != null ? statusBib : STATUS_BIBLIOTECA_PADRAO);
        c.setStatusAcademico(STATUS_ACADEMICO_PADRAO);   // o SGA só envia estudantes ativos
        return c;
    }

    /** Tradutor 2: EstudanteCanonico -> Usuario (SB), como JSON para o endpoint REST. */
    public static String canonicoParaUsuarioJson(EstudanteCanonico c) {
        JsonObject usuario = new JsonObject();
        usuario.addProperty("prenome", c.getPrenome());
        usuario.addProperty("sobrenome", c.getSobrenome());
        usuario.addProperty("situacaoMatricula", c.getStatusAcademico());
        return usuario.toString();
    }

    /** "João Pedro da Silva" -> {"João", "Pedro da Silva"}; nome único -> {"Nome", ""}. */
    public static String[] separarNome(String nomeCompleto) {
        if (nomeCompleto == null || nomeCompleto.isBlank()) {
            return new String[] {"", ""};
        }
        String limpo = nomeCompleto.trim().replaceAll("\\s+", " ");
        int espaco = limpo.indexOf(' ');
        if (espaco < 0) {
            return new String[] {limpo, ""};
        }
        return new String[] {limpo.substring(0, espaco), limpo.substring(espaco + 1)};
    }

    private static String texto(JsonObject json, String campo) {
        return json.has(campo) && !json.get(campo).isJsonNull() ? json.get(campo).getAsString() : null;
    }
}
