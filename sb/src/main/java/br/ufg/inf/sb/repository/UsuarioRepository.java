package br.ufg.inf.sb.repository;

import br.ufg.inf.sb.model.Usuario;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UsuarioRepository extends MongoRepository<Usuario, String> {
}
