
package br.org.edu.ifrn.LojaCarro.adm.dto;

import java.time.LocalDateTime;

public record OperacaoAdmResponse(
        Long id,
        Long usuarioId,
        String modulo,
        String acao,
        String descricao,
        String status,
        LocalDateTime dataHora
) {
}