package br.org.edu.ifrn.LojaCarro.adm.exception;

public class OperacaoAdmNaoEncontradaException extends RuntimeException {

    public OperacaoAdmNaoEncontradaException(String mensagem) {
        super(mensagem);
    }
}