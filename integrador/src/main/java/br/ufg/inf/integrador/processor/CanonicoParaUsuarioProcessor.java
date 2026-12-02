package br.ufg.inf.integrador.processor;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

/**
 * Tradutor Modelo de Dados Canônico -> SB (Usuario). Monta o corpo JSON e o caminho REST
 * conforme a operação: POST /usuarios, PUT /usuarios/{id} ou DELETE /usuarios/{id}.
 */
public class CanonicoParaUsuarioProcessor implements Processor {

    @Override
    public void process(Exchange exchange) {
        String operacao = exchange.getProperty(Props.OPERACAO, String.class);
        EstudanteCanonico canonico = exchange.getProperty(Props.CANONICO, EstudanteCanonico.class);
        String idSB = exchange.getProperty(Props.ID_SB, String.class);

        exchange.getIn().setHeader("Content-Type", "application/json;charset=UTF-8");

        switch (operacao) {
            case "CREATE" -> {
                exchange.setProperty(Props.CAMINHO_SB, "/usuarios");
                exchange.getIn().setBody(EstudanteTranslator.canonicoParaUsuarioJson(canonico));
            }
            case "UPDATE" -> {
                exchange.setProperty(Props.CAMINHO_SB, "/usuarios/" + idSB);
                exchange.getIn().setBody(EstudanteTranslator.canonicoParaUsuarioJson(canonico));
            }
            default -> {   // DELETE
                exchange.setProperty(Props.CAMINHO_SB, "/usuarios/" + idSB);
                exchange.getIn().setBody(null);
            }
        }
    }
}
