package br.ufg.inf.integrador.processor;

/** Nomes das propriedades do Exchange do Camel compartilhadas entre os processadores da rota. */
public final class Props {

    /** Evento original (CrudOperation). */
    public static final String ORIGINAL = "crudOriginal";
    /** Tipo da operação como texto: CREATE, UPDATE ou DELETE. */
    public static final String OPERACAO = "crudOperacao";
    /** true quando o evento deve ser descartado (outra entidade/origem, idempotência, sem mapeamento). */
    public static final String IGNORAR = "ignorar";
    /** id do estudante no SGA. */
    public static final String ID_SGA = "idSGA";
    /** id do usuário no SB (conhecido em UPDATE/DELETE). */
    public static final String ID_SB = "idSB";
    /** EstudanteCanonico montado pelo primeiro tradutor. */
    public static final String CANONICO = "canonico";
    /** Caminho REST no SB: /usuarios ou /usuarios/{id}. */
    public static final String CAMINHO_SB = "caminhoSB";

    private Props() {
    }
}
