package br.org.edu.ifrn.LojaCarro.adm.controller;

import br.org.edu.ifrn.LojaCarro.adm.dto.OperacaoAdmErroResponse;
import br.org.edu.ifrn.LojaCarro.adm.exception.DadosOperacaoAdmInvalidosException;
import br.org.edu.ifrn.LojaCarro.adm.exception.OperacaoAdmNaoEncontradaException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(assignableTypes = AdmController.class)
public class AdmExceptionHandler {

    @ExceptionHandler(DadosOperacaoAdmInvalidosException.class)
    public ResponseEntity<OperacaoAdmErroResponse> tratarDadosInvalidos(
            DadosOperacaoAdmInvalidosException exception) {

        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(new OperacaoAdmErroResponse(exception.getMessage()));
    }

    @ExceptionHandler(OperacaoAdmNaoEncontradaException.class)
    public ResponseEntity<OperacaoAdmErroResponse> tratarOperacaoNaoEncontrada(
            OperacaoAdmNaoEncontradaException exception) {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(new OperacaoAdmErroResponse(exception.getMessage()));
    }
}