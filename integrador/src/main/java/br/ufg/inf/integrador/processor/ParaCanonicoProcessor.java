package br.ufg.inf.integrador.processor;

import br.ufg.inf.integrador.model.EstudanteCanonico;
import br.ufg.inf.integrador.model.MapeamentoID;
import br.ufg.inf.integrador.persistencia.CanonicoStore;
import br.ufg.inf.publicador.CrudOperation;
import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.util.Optional;
import java.util.UUID;

/**
 * Tradutor SGA -> Modelo de Dados Canônico. Também aplica o padrão Receptor Idempotente:
 * um CREATE repetido para o mesmo id do SGA é ignorado, e UPDATE/DELETE sem mapeamento também.
 */
public class ParaCanonicoProcessor implements Processor {

    private final CanonicoStore store;

    public ParaCanonicoProcessor(CanonicoStore store) {
        this.store = store;
    }

    @Override
    public void process(Exchange exchange) {
        CrudOperation op = exchange.getProperty(Props.ORIGINAL, CrudOperation.class);
        String idSGA = exchange.getProperty(Props.ID_SGA, String.class);
        Optional<MapeamentoID> mapeamento = store.mapeamentoPorIdSGA(idSGA);

        switch (op.getOperation()) {
            case CREATE -> {
                if (mapeamento.isPresent()) {
                    System.out.println("⏭️  CREATE repetido para idSGA=" + idSGA + " (já integrado): ignorado");
                    exchange.setProperty(Props.IGNORAR, true);
                    return;
                }
                exchange.setProperty(Props.CANONICO,
                        EstudanteTranslator.sgaParaCanonico(op.getData(), UUID.randomUUID().toString()));
            }
            case UPDATE, DELETE -> {
                if (mapeamento.isEmpty()) {
                    System.out.println("⏭️  " + op.getOperation() + " de idSGA=" + idSGA
                            + " sem mapeamento (nunca integrado): ignorado");
                    exchange.setProperty(Props.IGNORAR, true);
                    return;
                }
                MapeamentoID m = mapeamento.get();
                EstudanteCanonico canonico = EstudanteTranslator.sgaParaCanonico(op.getData(), m.getIdCanonico());
                exchange.setProperty(Props.CANONICO, canonico);
                exchange.setProperty(Props.ID_SB, m.getIdSB());
            }
        }
    }
}
