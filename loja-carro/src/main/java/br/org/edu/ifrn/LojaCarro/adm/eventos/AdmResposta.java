package br.org.edu.ifrn.LojaCarro.adm.eventos;

public record AdmResposta(
        String eventoId,
        String status,
        String mensagem
) {}