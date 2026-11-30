package br.org.edu.ifrn.LojaUsuario.repository;

import br.org.edu.ifrn.LojaUsuario.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
}