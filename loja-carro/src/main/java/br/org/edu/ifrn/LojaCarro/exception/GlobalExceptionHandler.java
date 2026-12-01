package br.org.edu.ifrn.LojaCarro.exception;

import br.org.edu.ifrn.LojaCarro.CarroException;
import br.org.edu.ifrn.LojaCarro.services.LogService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private final LogService logService;

    public GlobalExceptionHandler(LogService logService) {
        this.logService = logService;
    }

    // DADOS INVALIDOS - 400

    @ExceptionHandler(CarroException.class)
    public ResponseEntity<Map<String, String>> handleCarroException(
            CarroException ex) {

        logService.error(
                "ERRO",
                "CARRO",
                null,
                "ERRO",
                "MENSAGEM: " + ex.getMessage()
        );

        return ResponseEntity
                .badRequest()
                .body(Map.of("erro", ex.getMessage()));
    }

    // VEICULO NAO ENCONTRADO - 404

    @ExceptionHandler(VeiculoNaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> handleVeiculoNaoEncontrado(
            VeiculoNaoEncontradoException ex) {

        logService.warn(
                "CONSULTA",
                "CARRO",
                null,
                "ERRO",
                ex.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of("erro", ex.getMessage()));
    }

    // EXCECOES COM STATUS HTTP DEFINIDO

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleResponseStatusException(
            ResponseStatusException ex) {

        String mensagem = ex.getReason() != null
                ? ex.getReason()
                : "Nao foi possivel concluir a operacao.";

        if (ex.getStatusCode().is5xxServerError()) {
            mensagem = "Ocorreu um erro interno no servidor.";
        }

        return ResponseEntity
                .status(ex.getStatusCode())
                .body(Map.of("erro", mensagem));
    }

    // LIMITE DE UPLOAD - 413

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> handleMaxUploadSize(
            MaxUploadSizeExceededException ex) {

        return ResponseEntity
                .status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Map.of(
                        "erro",
                        "A fotografia deve possuir no maximo 5 MB."
                ));
    }
}