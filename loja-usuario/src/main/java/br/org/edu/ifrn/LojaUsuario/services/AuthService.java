package br.org.edu.ifrn.LojaUsuario.services;

import br.org.edu.ifrn.LojaUsuario.dto.LoginRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginResponse;
import br.org.edu.ifrn.LojaUsuario.dto.UsuarioResponse;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import br.org.edu.ifrn.LojaUsuario.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(
            UserRepository repository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest dados) {

        String email = dados.email()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (dados.senha()
                .getBytes(StandardCharsets.UTF_8).length > 72) {
            throw credenciaisInvalidas();
        }

        User usuario = repository
                .findByEmailIgnoreCase(email)
                .orElseThrow(this::credenciaisInvalidas);

        if (usuario.getSenha() == null
                || usuario.getPerfil() == null
                || !passwordEncoder.matches(
                dados.senha(),
                usuario.getSenha())) {

            throw credenciaisInvalidas();
        }

        String token = jwtService.gerarToken(usuario);

        return new LoginResponse(
                token,
                "Bearer",
                jwtService.getExpiration(),
                UsuarioResponse.from(usuario)
        );
    }

    private ResponseStatusException credenciaisInvalidas() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "E-mail ou senha invalidos."
        );
    }
}