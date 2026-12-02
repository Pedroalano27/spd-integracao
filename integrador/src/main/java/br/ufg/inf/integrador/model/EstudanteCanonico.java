package br.ufg.inf.integrador.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Modelo de Dados Canônico (Canonical Data Model) do Estudante.
 * Unifica os atributos do SGA (Estudante) e do SB (Usuario); nenhum dos dois sistemas
 * conhece o modelo do outro, apenas este modelo intermediário.
 */
@DatabaseTable(tableName = "estudante_canonico")
public class EstudanteCanonico {

    @DatabaseField(id = true)
    private String idCanonico;      // UUID, independente dos ids locais

    @DatabaseField
    private String prenome;

    @DatabaseField
    private String sobrenome;

    @DatabaseField
    private String nomeCompleto;

    @DatabaseField
    private String dataDeNascimento;

    @DatabaseField
    private String matricula;

    @DatabaseField
    private String statusAcademico;     // origem: SB.situacaoMatricula

    @DatabaseField
    private String statusBiblioteca;    // origem: SGA.statusEmprestimoLivros

    public EstudanteCanonico() {
    }

    public String getIdCanonico() { return idCanonico; }
    public void setIdCanonico(String idCanonico) { this.idCanonico = idCanonico; }

    public String getPrenome() { return prenome; }
    public void setPrenome(String prenome) { this.prenome = prenome; }

    public String getSobrenome() { return sobrenome; }
    public void setSobrenome(String sobrenome) { this.sobrenome = sobrenome; }

    public String getNomeCompleto() { return nomeCompleto; }
    public void setNomeCompleto(String nomeCompleto) { this.nomeCompleto = nomeCompleto; }

    public String getDataDeNascimento() { return dataDeNascimento; }
    public void setDataDeNascimento(String dataDeNascimento) { this.dataDeNascimento = dataDeNascimento; }

    public String getMatricula() { return matricula; }
    public void setMatricula(String matricula) { this.matricula = matricula; }

    public String getStatusAcademico() { return statusAcademico; }
    public void setStatusAcademico(String statusAcademico) { this.statusAcademico = statusAcademico; }

    public String getStatusBiblioteca() { return statusBiblioteca; }
    public void setStatusBiblioteca(String statusBiblioteca) { this.statusBiblioteca = statusBiblioteca; }

    @Override
    public String toString() {
        return "EstudanteCanonico{idCanonico=" + idCanonico + ", prenome=" + prenome
                + ", sobrenome=" + sobrenome + ", matricula=" + matricula + "}";
    }
}
