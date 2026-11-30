package br.org.edu.ifrn.LojaUsuario.services;

import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository repository;

    public UserService(UserRepository repository) {
        this.repository = repository;
    }

    public User criar(User user) {
        return repository.save(user);
    }

    public List<User> listar() {
        return repository.findAll();
    }

    public Optional<User> buscarPorId(Long id) {
        return repository.findById(id);
    }

    public User atualizar(Long id, User user) {

        Optional<User> usuarioExistente = repository.findById(id);

        if (usuarioExistente.isEmpty()) {
            return null;
        }

        User usuario = usuarioExistente.get();

        usuario.setNome(user.getNome());
        usuario.setCargo(user.getCargo());

        return repository.save(usuario);
    }

    public boolean excluir(Long id) {

        Optional<User> usuarioExistente = repository.findById(id);

        if (usuarioExistente.isEmpty()) {
            return false;
        }

        repository.deleteById(id);

        return true;
    }
}