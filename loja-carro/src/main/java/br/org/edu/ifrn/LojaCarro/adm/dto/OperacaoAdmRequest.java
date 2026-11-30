package br.org.edu.ifrn.LojaCarro.adm.dto;

public record OperacaoAdmRequest(
        Long usuarioId,
        String modulo,
        String acao,
        String descricao
) {
}
