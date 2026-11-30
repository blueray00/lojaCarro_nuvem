package br.org.edu.ifrn.LojaCarro.adm.eventos;

public record ModuloEvento(
        String eventoId,
        String modulo,
        String acao,
        Long entidadeId,
        String descricao,
        String ocorridoEm
) {}