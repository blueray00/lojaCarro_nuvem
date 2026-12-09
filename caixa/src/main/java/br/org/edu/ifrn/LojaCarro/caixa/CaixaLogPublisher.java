package br.org.edu.ifrn.LojaCarro.caixa;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class CaixaLogPublisher {

    private static final Logger logger =
            LoggerFactory.getLogger(CaixaLogPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    @Value("${app.rabbitmq.fila:sistema.logs}")
    private String fila = "sistema.logs";
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CaixaLogPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void enviarLog(
            String acao,
            Long id,
            String mensagem) {

        Map<String, Object> log = new LinkedHashMap<>();

        log.put("quemFez", getQuemFez());
        log.put("acao", acao);
        log.put("afetado", "CAIXA");
        log.put("id", id);
        log.put("resultado", "SUCESSO");
        log.put("detalhes", mensagem);

        log.put("dataHora", LocalDateTime.now(
                ZoneId.of("America/Fortaleza")
        ).toString());

        if (TransactionSynchronizationManager
                .isActualTransactionActive()
                && TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager
                    .registerSynchronization(
                            new TransactionSynchronization() {

                                @Override
                                public void afterCommit() {
                                    publicar(log);
                                }
                            }
                    );

        } else {
            publicar(log);
        }
    }

    private void publicar(Map<String, Object> log) {

        try {

            rabbitTemplate.send(
                    "",
                    fila,
                    MessageBuilder
                            .withBody(objectMapper.writeValueAsBytes(log))
                            .setContentType("application/json")
                            .setContentEncoding("UTF-8")
                            .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                            .build()
            );

            logger.info("Log JSON enviado: {}", log.get("acao"));

        } catch (Exception e) {

            logger.error("Falha ao enviar log de auditoria.", e);
        }
    }

    private String getQuemFez() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return "SISTEMA";
        }

        String perfil = authentication.getAuthorities()
                .stream()
                .map(autoridade -> autoridade.getAuthority())
                .filter(autoridade -> autoridade.startsWith("ROLE_"))
                .map(autoridade -> autoridade.substring(5))
                .findFirst()
                .orElse("USUARIO");

        return perfil + " #" + authentication.getName();
    }
}