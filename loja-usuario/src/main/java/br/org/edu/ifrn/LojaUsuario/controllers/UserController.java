package br.org.edu.ifrn.LojaUsuario.controllers;

import br.org.edu.ifrn.LojaUsuario.dto.AtualizacaoUsuarioRequest;
import br.org.edu.ifrn.LojaUsuario.dto.UsuarioResponse;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.services.UserService;
import br.org.edu.ifrn.LojaUsuario.mensageria.UsuarioLogPublisher;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/usuarios")
public class UserController {

    private final UserService service;
    private final UsuarioLogPublisher logPublisher;

    public UserController(
            UserService service,
            UsuarioLogPublisher logPublisher) {

        this.service = service;
        this.logPublisher = logPublisher;
    }

    private String getQuemFez() {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return "ANONIMO";
        }

        if (authentication instanceof JwtAuthenticationToken jwt) {

            String id = jwt.getToken().getSubject();

            String perfil = jwt.getToken()
                    .getClaimAsString("perfil");

            return perfil + " #" + id;
        }

        return authentication.getName();
    }

    private void registrarLog(
            String acao,
            Long id,
            String resultado,
            String detalhes) {

        logPublisher.enviarLog(
                getQuemFez(),
                acao,
                "USUARIO",
                id,
                resultado,
                detalhes
        );
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listar() {

        try {

            List<UsuarioResponse> usuarios = service.listar()
                    .stream()
                    .map(UsuarioResponse::from)
                    .toList();

            registrarLog(
                    "LISTAGEM",
                    null,
                    "SUCESSO",
                    "QUANTIDADE: " + usuarios.size()
            );

            return ResponseEntity.ok(usuarios);

        } catch (RuntimeException e) {

            registrarLog(
                    "LISTAGEM",
                    null,
                    "ERRO",
                    "Falha ao listar usuarios."
            );

            throw e;
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<UsuarioResponse> buscarPorId(
            @PathVariable Long id) {

        try {

            var usuario = service.buscarPorId(id);

            if (usuario.isEmpty()) {

                registrarLog(
                        "CONSULTA",
                        id,
                        "ERRO",
                        "Usuario nao encontrado."
                );

                return ResponseEntity.notFound().build();
            }

            UsuarioResponse resposta =
                    UsuarioResponse.from(usuario.get());

            registrarLog(
                    "CONSULTA",
                    id,
                    "SUCESSO",
                    "Usuario consultado."
            );

            return ResponseEntity.ok(resposta);

        } catch (RuntimeException e) {

            registrarLog(
                    "CONSULTA",
                    id,
                    "ERRO",
                    "Falha ao consultar usuario."
            );

            throw e;
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<UsuarioResponse> atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizacaoUsuarioRequest dados) {

        try {

            User usuarioAtualizado = service.atualizar(id, dados);

            if (usuarioAtualizado == null) {

                registrarLog(
                        "ATUALIZACAO",
                        id,
                        "ERRO",
                        "Usuario nao encontrado."
                );

                return ResponseEntity.notFound().build();
            }

            UsuarioResponse resposta =
                    UsuarioResponse.from(usuarioAtualizado);

            registrarLog(
                    "ATUALIZACAO",
                    id,
                    "SUCESSO",
                    "Dados do usuario atualizados."
            );

            return ResponseEntity.ok(resposta);

        } catch (RuntimeException e) {

            registrarLog(
                    "ATUALIZACAO",
                    id,
                    "ERRO",
                    "Falha ao atualizar usuario."
            );

            throw e;
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id) {

        try {

            if (!service.excluir(id)) {

                registrarLog(
                        "EXCLUSAO",
                        id,
                        "ERRO",
                        "Usuario nao encontrado."
                );

                return ResponseEntity.notFound().build();
            }

            registrarLog(
                    "EXCLUSAO",
                    id,
                    "SUCESSO",
                    "Usuario excluido."
            );

            return ResponseEntity.noContent().build();

        } catch (RuntimeException e) {

            registrarLog(
                    "EXCLUSAO",
                    id,
                    "ERRO",
                    "Falha ao excluir usuario."
            );

            throw e;
        }
    }
}