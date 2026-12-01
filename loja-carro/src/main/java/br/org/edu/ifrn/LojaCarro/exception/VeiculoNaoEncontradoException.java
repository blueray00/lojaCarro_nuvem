package br.org.edu.ifrn.LojaCarro.exception;

import br.org.edu.ifrn.LojaCarro.CarroException;

public class VeiculoNaoEncontradoException extends CarroException {

    public VeiculoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}