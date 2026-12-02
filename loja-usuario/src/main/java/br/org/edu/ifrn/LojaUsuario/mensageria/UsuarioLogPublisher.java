package br.org.edu.ifrn.LojaUsuario.mensageria;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class UsuarioLogPublisher {

    private static final Logger logger =
            LoggerFactory.getLogger(UsuarioLogPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String fila;

    public UsuarioLogPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @Value("${app.rabbitmq.fila:sistema.logs}") String fila
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.fila = fila;
    }

    public void enviarLog(
            String quemFez,
            String acao,
            String afetado,
            Long id,
            String resultado,
            String detalhes
    ) {

        try {

            Map<String, Object> log = new LinkedHashMap<>();

            log.put("quemFez", quemFez);
            log.put("acao", acao);
            log.put("afetado", afetado);
            log.put("id", id);
            log.put("resultado", resultado);
            log.put("detalhes", detalhes);
            log.put("dataHora", LocalDateTime.now(
                    ZoneId.of("America/Fortaleza")
            ).toString());

            byte[] json = objectMapper.writeValueAsBytes(log);

            Message mensagem = MessageBuilder
                    .withBody(json)
                    .setContentType("application/json")
                    .setContentEncoding("UTF-8")
                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                    .build();

            rabbitTemplate.send("", fila, mensagem);

            logger.info(
                    "Log JSON enviado ao RabbitMQ: {} - {}",
                    acao,
                    afetado
            );

        } catch (Exception e) {

            logger.error(
                    "Falha ao enviar log de usuario. Acao: {}",
                    acao,
                    e
            );
        }
    }
}