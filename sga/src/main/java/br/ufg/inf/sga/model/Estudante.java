package br.ufg.inf.sga.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Entidade Estudante do SGA, mapeada para a tabela relacional "estudante" (ORM).
 */
@DatabaseTable(tableName = "estudante")
public class Estudante {

    @DatabaseField(generatedId = true)
    private int id;

    @DatabaseField
    private String nomeCompleto;

    @DatabaseField
    private String dataDeNascimento;

    @DatabaseField
    private int matricula;

    /** QUITADO ou EM_ABERTO: pendências com a biblioteca (impede emissão de diploma). */
    @DatabaseField
    private String statusEmprestimoLivros = "QUITADO";

    public Estudante() {
        // construtor sem argumentos exigido pelo ORMLite
    }

    public Estudante(String nomeCompleto, String dataDeNascimento, int matricula) {
        this.nomeCompleto = nomeCompleto;
        this.dataDeNascimento = dataDeNascimento;
        this.matricula = matricula;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNomeCompleto() { return nomeCompleto; }
    public void setNomeCompleto(String nomeCompleto) { this.nomeCompleto = nomeCompleto; }

    public String getDataDeNascimento() { return dataDeNascimento; }
    public void setDataDeNascimento(String dataDeNascimento) { this.dataDeNascimento = dataDeNascimento; }

    public int getMatricula() { return matricula; }
    public void setMatricula(int matricula) { this.matricula = matricula; }

    public String getStatusEmprestimoLivros() { return statusEmprestimoLivros; }
    public void setStatusEmprestimoLivros(String s) { this.statusEmprestimoLivros = s; }

    @Override
    public String toString() {
        return "Estudante{id=" + id + ", nomeCompleto='" + nomeCompleto + "', matricula=" + matricula
                + ", statusEmprestimoLivros=" + statusEmprestimoLivros + "}";
    }
}
