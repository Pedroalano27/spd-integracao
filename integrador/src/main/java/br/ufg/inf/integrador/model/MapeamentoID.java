package br.ufg.inf.integrador.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Entidade de mapeamento de identificadores: relaciona o id canônico (UUID) aos ids locais
 * de cada sistema (SGA: inteiro; SB: ObjectId em String). Permite localizar o registro
 * correspondente em UPDATE/DELETE e garante idempotência no CREATE.
 */
@DatabaseTable(tableName = "mapeamento_id")
public class MapeamentoID {

    @DatabaseField(id = true)
    private String idCanonico;

    @DatabaseField(index = true)
    private String idSGA;

    @DatabaseField(index = true)
    private String idSB;

    @DatabaseField
    private String ultimaAtualizacao;

    public MapeamentoID() {
    }

    public MapeamentoID(String idCanonico, String idSGA, String idSB, String ultimaAtualizacao) {
        this.idCanonico = idCanonico;
        this.idSGA = idSGA;
        this.idSB = idSB;
        this.ultimaAtualizacao = ultimaAtualizacao;
    }

    public String getIdCanonico() { return idCanonico; }
    public void setIdCanonico(String idCanonico) { this.idCanonico = idCanonico; }

    public String getIdSGA() { return idSGA; }
    public void setIdSGA(String idSGA) { this.idSGA = idSGA; }

    public String getIdSB() { return idSB; }
    public void setIdSB(String idSB) { this.idSB = idSB; }

    public String getUltimaAtualizacao() { return ultimaAtualizacao; }
    public void setUltimaAtualizacao(String ultimaAtualizacao) { this.ultimaAtualizacao = ultimaAtualizacao; }

    @Override
    public String toString() {
        return "MapeamentoID{idCanonico=" + idCanonico + ", idSGA=" + idSGA + ", idSB=" + idSB + "}";
    }
}
