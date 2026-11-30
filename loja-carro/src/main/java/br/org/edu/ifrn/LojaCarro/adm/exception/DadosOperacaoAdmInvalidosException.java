package br.org.edu.ifrn.LojaCarro.adm.exception;

public class DadosOperacaoAdmInvalidosException extends RuntimeException {

    public DadosOperacaoAdmInvalidosException(String mensagem) {
        super(mensagem);
    }
}