package br.org.edu.ifrn.LojaCarro.controllers;

import br.org.edu.ifrn.LojaCarro.dto.AgendamentoRequest;
import br.org.edu.ifrn.LojaCarro.dto.AgendamentoResponse;
import br.org.edu.ifrn.LojaCarro.services.AgendamentoService;
import br.org.edu.ifrn.LojaCarro.services.LogService;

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
    private final LogService logService;

    public AgendamentoController(
            AgendamentoService agendamentoService,
            LogService logService
    ) {
        this.agendamentoService = agendamentoService;
        this.logService = logService;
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

    // REGISTRAR FALHAS

    private void registrarFalha(
            String acao,
            String afetado,
            Long id,
            RuntimeException e
    ) {

        String detalhes = "Falha na operacao.";

        if (e instanceof ResponseStatusException erro) {

            detalhes = "HTTP " + erro.getStatusCode().value()
                    + " | " + erro.getReason();
        }

        logService.warn(
                acao,
                afetado,
                id,
                "ERRO",
                detalhes
        );
    }

    // CONSULTAR DISPONIBILIDADE

    @GetMapping("/disponibilidade")
    public ResponseEntity<List<LocalTime>> disponibilidade(

            @RequestParam Long carroId,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate data

    ) {

        try {

            List<LocalTime> horarios =
                    agendamentoService.consultarDisponibilidade(
                            carroId,
                            data
                    );

            logService.info(
                    "CONSULTA_DISPONIBILIDADE",
                    "CARRO",
                    carroId,
                    "SUCESSO",
                    "DATA: " + data
                            + " | HORARIOS DISPONIVEIS: "
                            + horarios.size()
            );

            return ResponseEntity.ok(horarios);

        } catch (RuntimeException e) {

            registrarFalha(
                    "CONSULTA_DISPONIBILIDADE",
                    "CARRO",
                    carroId,
                    e
            );

            throw e;
        }
    }

    // CRIAR AGENDAMENTO

    @PostMapping
    public ResponseEntity<AgendamentoResponse> agendar(

            @AuthenticationPrincipal Jwt jwt,

            @RequestBody AgendamentoRequest dados

    ) {

        try {

            Long clienteId = identificarUsuario(jwt);

            AgendamentoResponse agendamento =
                    agendamentoService.agendar(clienteId, dados);

            logService.info(
                    "AGENDAMENTO",
                    "AGENDAMENTO",
                    agendamento.id(),
                    "SUCESSO",
                    "CLIENTE: " + clienteId
                            + " | CARRO: " + agendamento.carroId()
                            + " | INICIO: " + agendamento.inicio()
                            + " | FIM: " + agendamento.fim()
            );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(agendamento);

        } catch (RuntimeException e) {

            registrarFalha(
                    "AGENDAMENTO",
                    "AGENDAMENTO",
                    null,
                    e
            );

            throw e;
        }
    }

    // CONSULTAR MEUS AGENDAMENTOS

    @GetMapping("/meus")
    public ResponseEntity<List<AgendamentoResponse>> listarMeus(

            @AuthenticationPrincipal Jwt jwt

    ) {

        try {

            Long clienteId = identificarUsuario(jwt);

            List<AgendamentoResponse> agendamentos =
                    agendamentoService.listarMeus(clienteId);

            logService.info(
                    "LISTAGEM",
                    "AGENDAMENTOS",
                    null,
                    "SUCESSO",
                    "CLIENTE: " + clienteId
                            + " | QUANTIDADE: "
                            + agendamentos.size()
            );

            return ResponseEntity.ok(agendamentos);

        } catch (RuntimeException e) {

            registrarFalha(
                    "LISTAGEM",
                    "AGENDAMENTOS",
                    null,
                    e
            );

            throw e;
        }
    }

    // CANCELAR AGENDAMENTO

    @PutMapping("/{id}/cancelar")
    public ResponseEntity<AgendamentoResponse> cancelar(

            @PathVariable Long id,

            @AuthenticationPrincipal Jwt jwt

    ) {

        try {

            Long usuarioId = identificarUsuario(jwt);

            boolean admin =
                    "ADMIN".equals(jwt.getClaimAsString("perfil"));

            AgendamentoResponse agendamento =
                    agendamentoService.cancelar(
                            id,
                            usuarioId,
                            admin
                    );

            logService.info(
                    "CANCELAMENTO",
                    "AGENDAMENTO",
                    id,
                    "SUCESSO",
                    "STATUS: " + agendamento.status()
            );

            return ResponseEntity.ok(agendamento);

        } catch (RuntimeException e) {

            registrarFalha(
                    "CANCELAMENTO",
                    "AGENDAMENTO",
                    id,
                    e
            );

            throw e;
        }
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

        try {

            List<AgendamentoResponse> agendamentos =
                    agendamentoService.listarTodos(
                            data,
                            carroId
                    );

            logService.info(
                    "LISTAGEM",
                    "AGENDAMENTOS",
                    null,
                    "SUCESSO",
                    "DATA: " + data
                            + " | CARRO: " + carroId
                            + " | QUANTIDADE: "
                            + agendamentos.size()
            );

            return ResponseEntity.ok(agendamentos);

        } catch (RuntimeException e) {

            registrarFalha(
                    "LISTAGEM",
                    "AGENDAMENTOS",
                    null,
                    e
            );

            throw e;
        }
    }

    // MARCAR COMO REALIZADO

    @PutMapping("/{id}/realizar")
    public ResponseEntity<AgendamentoResponse> realizar(

            @PathVariable Long id

    ) {

        try {

            AgendamentoResponse agendamento =
                    agendamentoService.realizar(id);

            logService.info(
                    "REALIZACAO",
                    "AGENDAMENTO",
                    id,
                    "SUCESSO",
                    "STATUS: " + agendamento.status()
            );

            return ResponseEntity.ok(agendamento);

        } catch (RuntimeException e) {

            registrarFalha(
                    "REALIZACAO",
                    "AGENDAMENTO",
                    id,
                    e
            );

            throw e;
        }
    }
}