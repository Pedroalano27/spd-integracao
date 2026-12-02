package br.ufg.inf.publicador;

/**
 * Mensagem de evento (Event Message) publicada no canal Pub/Sub do Redis a cada
 * operação de escrita (CREATE, UPDATE, DELETE) feita em um sistema de persistência.
 */
public class CrudOperation {

    public enum OperationType { CREATE, UPDATE, DELETE }

    /** Camada de persistência que originou o evento. */
    public enum Source { ORM, ODM }

    private String entity;
    private OperationType operation;
    private Source source;
    private String data;       // JSON da entidade, como existe no sistema de origem
    private String timestamp;

    public CrudOperation() {
    }

    public CrudOperation(String entity, OperationType operation, Source source, String data, String timestamp) {
        this.entity = entity;
        this.operation = operation;
        this.source = source;
        this.data = data;
        this.timestamp = timestamp;
    }

    public String getEntity() { return entity; }
    public void setEntity(String entity) { this.entity = entity; }

    public OperationType getOperation() { return operation; }
    public void setOperation(OperationType operation) { this.operation = operation; }

    public Source getSource() { return source; }
    public void setSource(Source source) { this.source = source; }

    public String getData() { return data; }
    public void setData(String data) { this.data = data; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    @Override
    public String toString() {
        return "CrudOperation{entity='" + entity + "', operation=" + operation
                + ", source=" + source + ", data='" + data + "', timestamp='" + timestamp + "'}";
    }
}
