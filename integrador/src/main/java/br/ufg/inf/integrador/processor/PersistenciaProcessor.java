package br.ufg.inf.integrador.processor;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import br.ufg.inf.integrador.model.MapeamentoID;
import br.ufg.inf.integrador.persistencia.CanonicoStore;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.time.Instant;

/**
 * Após a resposta do SB, registra o resultado no modelo canônico e no mapeamento de ids.
 * Só persiste quando o SB respondeu com sucesso (HTTP 2xx).
 */
public class PersistenciaProcessor implements Processor {

    private final CanonicoStore store;

    public PersistenciaProcessor(CanonicoStore store) {
        this.store = store;
    }

    @Override
    public void process(Exchange exchange) {
        Integer status = exchange.getMessage().getHeader(Exchange.HTTP_RESPONSE_CODE, Integer.class);
        String operacao = exchange.getProperty(Props.OPERACAO, String.class);
        EstudanteCanonico canonico = exchange.getProperty(Props.CANONICO, EstudanteCanonico.class);
        String idSGA = exchange.getProperty(Props.ID_SGA, String.class);

        if (status == null || status < 200 || status >= 300) {
            System.err.println("❌ SB recusou a operação " + operacao + " (HTTP " + status + "); nada foi persistido no integrador");
            return;
        }

        switch (operacao) {
            case "CREATE" -> {
                String corpo = exchange.getMessage().getBody(String.class);
                JsonObject resposta = JsonParser.parseString(corpo).getAsJsonObject();
                String idSB = resposta.get("id").getAsString();
                store.salvar(canonico);
                store.salvar(new MapeamentoID(canonico.getIdCanonico(), idSGA, idSB, Instant.now().toString()));
                System.out.println("✅ Integrado: idSGA=" + idSGA + " -> idSB=" + idSB
                        + " (idCanonico=" + canonico.getIdCanonico() + ")");
            }
            case "UPDATE" -> {
                store.salvar(canonico);
                String idSB = exchange.getProperty(Props.ID_SB, String.class);
                store.salvar(new MapeamentoID(canonico.getIdCanonico(), idSGA, idSB, Instant.now().toString()));
                System.out.println("✅ Atualizado: idSGA=" + idSGA + " -> idSB=" + idSB);
            }
            default -> {
                store.remover(canonico.getIdCanonico());
                System.out.println("✅ Removido: idSGA=" + idSGA + " (canônico e mapeamento apagados)");
            }
        }
    }
}
