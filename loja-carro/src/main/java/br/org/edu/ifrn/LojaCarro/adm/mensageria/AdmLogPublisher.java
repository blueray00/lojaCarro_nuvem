package br.org.edu.ifrn.LojaCarro.adm.mensageria;

import br.org.edu.ifrn.LojaCarro.adm.eventos.ModuloEvento;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class AdmLogPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(AdmLogPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final String fila;
    private final String filaRespostaAdm;

    public AdmLogPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            @Value("${app.rabbitmq.fila}") String fila,
            @Value("${app.rabbitmq.fila-resposta-adm}") String filaRespostaAdm) {

        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.fila = fila;
        this.filaRespostaAdm = filaRespostaAdm;
    }

    @TransactionalEventListener
    public void publicar(ModuloEvento evento) {

        try {
            String json = objectMapper.writeValueAsString(evento);

            rabbitTemplate.convertAndSend("", fila, json, mensagem -> {

                mensagem.getMessageProperties()
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT);

                if ("ADM".equals(evento.modulo())) {

                    mensagem.getMessageProperties()
                            .setReplyTo(filaRespostaAdm);

                    mensagem.getMessageProperties()
                            .setCorrelationId(evento.eventoId());
                }

                return mensagem;
            });

            log.info(
                    "Evento enviado: modulo={} acao={} id={}",
                    evento.modulo(),
                    evento.acao(),
                    evento.eventoId()
            );

        } catch (JsonProcessingException | AmqpException exception) {

            log.error(
                    "Operação salva, mas não foi possível publicar o evento {}",
                    evento.eventoId(),
                    exception
            );
        }
    }
}