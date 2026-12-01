package br.org.edu.ifrn.LojaUsuario.services;

import br.org.edu.ifrn.LojaUsuario.dto.AtualizacaoUsuarioRequest;
import br.org.edu.ifrn.LojaUsuario.dto.CadastroRequest;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository repository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User cadastrar(CadastroRequest dados) {

        String nome = dados.nome().trim();

        String email = dados.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (dados.senha().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A senha deve possuir no maximo 72 bytes."
            );
        }

        if (repository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail ja cadastrado."
            );
        }

        User usuario = new User();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(dados.senha()));
        usuario.setPerfil(Perfil.CLIENTE);
        usuario.setCargo("CLIENTE");

        try {
            return repository.saveAndFlush(usuario);

        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Nao foi possivel cadastrar o usuario."
            );
        }
    }

    @Transactional(readOnly = true)
    public List<User> listar() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<User> buscarPorId(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public Optional<User> buscarPorEmail(String email) {
        return repository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional
    public User atualizar(Long id, AtualizacaoUsuarioRequest dados) {

        Optional<User> usuarioExistente = repository.findById(id);

        if (usuarioExistente.isEmpty()) {
            return null;
        }

        User usuario = usuarioExistente.get();

        usuario.setNome(dados.nome().trim());

        return repository.save(usuario);
    }

    @Transactional
    public boolean excluir(Long id) {

        if (!repository.existsById(id)) {
            return false;
        }

        repository.deleteById(id);

        return true;
    }
}