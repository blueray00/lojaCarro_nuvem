package br.org.edu.ifrn.LojaUsuario.controllers;

import br.org.edu.ifrn.LojaUsuario.dto.CadastroRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginResponse;
import br.org.edu.ifrn.LojaUsuario.dto.UsuarioResponse;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.services.AuthService;
import br.org.edu.ifrn.LojaUsuario.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService service;
    private final AuthService authService;

    public AuthController(
            UserService service,
            AuthService authService) {

        this.service = service;
        this.authService = authService;
    }

    @PostMapping("/cadastro")
    public ResponseEntity<UsuarioResponse> cadastrar(
            @Valid @RequestBody CadastroRequest dados) {

        User usuario = service.cadastrar(dados);

        URI location = URI.create(
                "/usuarios/" + usuario.getId()
        );

        return ResponseEntity
                .created(location)
                .body(UsuarioResponse.from(usuario));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest dados) {

        return ResponseEntity.ok(
                authService.login(dados)
        );
    }
}