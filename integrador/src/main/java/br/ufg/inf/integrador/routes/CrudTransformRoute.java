package br.ufg.inf.integrador.routes;

import br.ufg.inf.integrador.persistencia.CanonicoStore;
import br.ufg.inf.integrador.processor.CanonicoParaUsuarioProcessor;
import br.ufg.inf.integrador.processor.ParaCanonicoProcessor;
import br.ufg.inf.integrador.processor.ParseOperacaoProcessor;
import br.ufg.inf.integrador.processor.PersistenciaProcessor;
import br.ufg.inf.integrador.processor.Props;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;

/**
 * Rota Camel do integrador (SGA/ORM -> SB/ODM). Padrões de integração aplicados:
 * Consumidor Orientado a Evento (entrada em direct:crud), Tradutor de Mensagens (dois
 * processadores em torno do Modelo de Dados Canônico), Roteador Baseado em Conteúdo
 * (choice por operação) e Receptor Idempotente (ParaCanonicoProcessor).
 */
public class CrudTransformRoute extends RouteBuilder {

    public static final String ENTRADA = "direct:crud";

    private final CanonicoStore store;
    private final String sbUrl;

    public CrudTransformRoute(CanonicoStore store, String sbUrl) {
        this.store = store;
        this.sbUrl = sbUrl;
    }

    @Override
    public void configure() {

        // Retentativas: se o SB estiver fora do ar, tenta 3 vezes (a cada 2 s) antes de desistir.
        onException(Exception.class)
                .maximumRedeliveries(3)
                .redeliveryDelay(2000)
                .handled(true)
                .log(LoggingLevel.ERROR, "❌ Falha ao integrar após retentativas: ${exception.message}");

        from(ENTRADA)
                .routeId("crud-transformer")
                .log("📥 Evento recebido: ${body}")

                // 1) interpreta o evento e descarta o que não é do escopo
                .process(new ParseOperacaoProcessor())
                .choice()
                    .when(exchangeProperty(Props.IGNORAR).isEqualTo(true))
                        .log("⏭️  Evento fora do escopo do integrador: ignorado")
                        .stop()
                .end()

                // 2) Tradutor SGA -> modelo canônico (+ idempotência via MapeamentoID)
                .process(new ParaCanonicoProcessor(store))
                .choice()
                    .when(exchangeProperty(Props.IGNORAR).isEqualTo(true))
                        .stop()
                .end()

                // 3) Tradutor modelo canônico -> SB (corpo JSON + caminho REST)
                .process(new CanonicoParaUsuarioProcessor())

                // 4) Roteador baseado em conteúdo: operação -> método HTTP
                .choice()
                    .when(exchangeProperty(Props.OPERACAO).isEqualTo("CREATE"))
                        .setHeader(Exchange.HTTP_METHOD, constant("POST"))
                    .when(exchangeProperty(Props.OPERACAO).isEqualTo("UPDATE"))
                        .setHeader(Exchange.HTTP_METHOD, constant("PUT"))
                    .otherwise()
                        .setHeader(Exchange.HTTP_METHOD, constant("DELETE"))
                .end()

                // 5) chama a API REST do SB (ODM/MongoDB)
                .toD(sbUrl + "${exchangeProperty." + Props.CAMINHO_SB + "}"
                        + "?throwExceptionOnFailure=false&bridgeEndpoint=true")
                .log("📤 SB respondeu HTTP ${header.CamelHttpResponseCode}: ${body}")

                // 6) registra canônico + mapeamento de ids
                .process(new PersistenciaProcessor(store));
    }
}
