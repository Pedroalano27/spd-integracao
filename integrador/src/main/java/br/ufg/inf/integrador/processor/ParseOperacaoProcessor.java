package br.ufg.inf.integrador.processor;

import br.ufg.inf.publicador.CrudOperation;
import com.google.gson.Gson;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

/**
 * Consumidor do evento: converte o JSON recebido do Redis em CrudOperation e descarta
 * eventos que o integrador não trata (entidades diferentes de Estudante ou eventos de origem ODM).
 */
public class ParseOperacaoProcessor implements Processor {

    private final Gson gson = new Gson();

    @Override
    public void process(Exchange exchange) {
        String json = exchange.getIn().getBody(String.class);
        CrudOperation op = gson.fromJson(json, CrudOperation.class);

        exchange.setProperty(Props.ORIGINAL, op);
        exchange.setProperty(Props.IGNORAR, false);

        boolean suportado = op != null
                && op.getOperation() != null
                && "Estudante".equalsIgnoreCase(op.getEntity())
                && op.getSource() == CrudOperation.Source.ORM;

        if (!suportado) {
            exchange.setProperty(Props.IGNORAR, true);
            return;
        }
        exchange.setProperty(Props.OPERACAO, op.getOperation().name());
        exchange.setProperty(Props.ID_SGA, EstudanteTranslator.extrairIdSGA(op.getData()));
    }
}
