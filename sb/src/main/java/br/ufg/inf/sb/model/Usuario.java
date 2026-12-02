package br.ufg.inf.sb.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * Usuário da biblioteca (SB), mapeado para a coleção "usuario" do MongoDB (ODM).
 * O nome é guardado separado em prenome e sobrenome.
 */
@Document(collection = "usuario")
public class Usuario {

    @Id
    private String id;          // ObjectId do MongoDB em formato String
    private String prenome;
    private String sobrenome;
    private String situacaoMatricula;   // ex.: ATIVO, INATIVO

    public Usuario() {
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPrenome() { return prenome; }
    public void setPrenome(String prenome) { this.prenome = prenome; }

    public String getSobrenome() { return sobrenome; }
    public void setSobrenome(String sobrenome) { this.sobrenome = sobrenome; }

    public String getSituacaoMatricula() { return situacaoMatricula; }
    public void setSituacaoMatricula(String situacaoMatricula) { this.situacaoMatricula = situacaoMatricula; }
}
