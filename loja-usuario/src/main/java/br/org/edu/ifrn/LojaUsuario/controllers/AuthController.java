package br.org.edu.ifrn.LojaUsuario.controllers;

import br.org.edu.ifrn.LojaUsuario.dto.CadastroRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginResponse;
import br.org.edu.ifrn.LojaUsuario.dto.UsuarioResponse;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.services.AuthService;
import br.org.edu.ifrn.LojaUsuario.services.UserService;
import br.org.edu.ifrn.LojaUsuario.mensageria.UsuarioLogPublisher;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService service;
    private final AuthService authService;
    private final UsuarioLogPublisher logPublisher;

    public AuthController(
            UserService service,
            AuthService authService,
            UsuarioLogPublisher logPublisher) {

        this.service = service;
        this.authService = authService;
        this.logPublisher = logPublisher;
    }

    @PostMapping("/cadastro")
    public ResponseEntity<UsuarioResponse> cadastrar(
            @Valid @RequestBody CadastroRequest dados) {

        try {

            User usuario = service.cadastrar(dados);

            URI location = URI.create(
                    "/usuarios/" + usuario.getId()
            );

            logPublisher.enviarLog(
                    "ANONIMO",
                    "CADASTRO_USUARIO",
                    "USUARIO",
                    usuario.getId(),
                    "SUCESSO",
                    "Conta de cliente cadastrada."
            );

            return ResponseEntity
                    .created(location)
                    .body(UsuarioResponse.from(usuario));

        } catch (RuntimeException e) {

            logPublisher.enviarLog(
                    "ANONIMO",
                    "CADASTRO_USUARIO",
                    "USUARIO",
                    null,
                    "ERRO",
                    "Falha no cadastro de usuario."
            );

            throw e;
        }
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest dados) {

        try {

            LoginResponse resposta = authService.login(dados);

            UsuarioResponse usuario = resposta.usuario();

            String quemFez =
                    usuario.perfil() + " #" + usuario.id();

            logPublisher.enviarLog(
                    quemFez,
                    "LOGIN",
                    "USUARIO",
                    usuario.id(),
                    "SUCESSO",
                    "Autenticacao realizada com sucesso."
            );

            return ResponseEntity.ok(resposta);

        } catch (RuntimeException e) {

            logPublisher.enviarLog(
                    "ANONIMO",
                    "LOGIN",
                    "USUARIO",
                    null,
                    "ERRO",
                    "Falha na autenticacao."
            );

            throw e;
        }
    }
}