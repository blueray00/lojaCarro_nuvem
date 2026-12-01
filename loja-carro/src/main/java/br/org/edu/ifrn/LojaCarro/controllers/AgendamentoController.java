package br.org.edu.ifrn.LojaCarro.controllers;

import br.org.edu.ifrn.LojaCarro.dto.AgendamentoRequest;
import br.org.edu.ifrn.LojaCarro.dto.AgendamentoResponse;
import br.org.edu.ifrn.LojaCarro.services.AgendamentoService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
@RequestMapping("/agendamentos")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;

    public AgendamentoController(
            AgendamentoService agendamentoService
    ) {
        this.agendamentoService = agendamentoService;
    }

    // IDENTIFICAR USUARIO PELO JWT

    private Long identificarUsuario(Jwt jwt) {

        if (jwt == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Autenticacao obrigatoria."
            );
        }

        try {

            Long id = Long.valueOf(jwt.getSubject());

            if (id <= 0) {
                throw new NumberFormatException();
            }

            return id;

        } catch (NumberFormatException e) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuario invalido."
            );
        }
    }

    // CONSULTAR DISPONIBILIDADE

    @GetMapping("/disponibilidade")
    public ResponseEntity<List<LocalTime>> disponibilidade(

            @RequestParam Long carroId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate data

    ) {

        return ResponseEntity.ok(
                agendamentoService.consultarDisponibilidade(
                        carroId,
                        data
                )
        );
    }

    // CRIAR AGENDAMENTO

    @PostMapping
    public ResponseEntity<AgendamentoResponse> agendar(

            @AuthenticationPrincipal Jwt jwt,

            @RequestBody AgendamentoRequest dados

    ) {

        Long clienteId = identificarUsuario(jwt);

        AgendamentoResponse agendamento =
                agendamentoService.agendar(clienteId, dados);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(agendamento);
    }

    // CONSULTAR MEUS AGENDAMENTOS

    @GetMapping("/meus")
    public ResponseEntity<List<AgendamentoResponse>> listarMeus(

            @AuthenticationPrincipal Jwt jwt

    ) {

        return ResponseEntity.ok(
                agendamentoService.listarMeus(
                        identificarUsuario(jwt)
                )
        );
    }

    // CANCELAR AGENDAMENTO

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<AgendamentoResponse> cancelar(

            @PathVariable Long id,

            @AuthenticationPrincipal Jwt jwt

    ) {

        Long usuarioId = identificarUsuario(jwt);

        boolean admin =
                "ADMIN".equals(jwt.getClaimAsString("perfil"));

        return ResponseEntity.ok(
                agendamentoService.cancelar(
                        id,
                        usuarioId,
                        admin
                )
        );
    }

    // LISTAR TODOS - ADMINISTRADOR

    @GetMapping("/admin")
    public ResponseEntity<List<AgendamentoResponse>> listarTodos(

            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate data,

            @RequestParam(required = false)
            Long carroId

    ) {

        return ResponseEntity.ok(
                agendamentoService.listarTodos(
                        data,
                        carroId
                )
        );
    }

    // MARCAR COMO REALIZADO

    @PutMapping("/{id}/realizar")
    public ResponseEntity<AgendamentoResponse> realizar(

            @PathVariable Long id

    ) {

        return ResponseEntity.ok(
                agendamentoService.realizar(id)
        );
    }
}