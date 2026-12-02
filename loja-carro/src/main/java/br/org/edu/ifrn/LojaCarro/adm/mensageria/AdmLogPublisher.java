package br.org.edu.ifrn.LojaCarro.adm.mensageria;

import br.org.edu.ifrn.LojaCarro.adm.eventos.ModuloEvento;
import br.org.edu.ifrn.LojaCarro.services.LogService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class AdmLogPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(AdmLogPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final LogService logService;
    private final String fila;
    private final String filaRespostaAdm;

    public AdmLogPublisher(
            RabbitTemplate rabbitTemplate,
            ObjectMapper objectMapper,
            LogService logService,
            @Value("${app.rabbitmq.fila}") String fila,
            @Value("${app.rabbitmq.fila-resposta-adm}")
            String filaRespostaAdm) {

        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.logService = logService;
        this.fila = fila;
        this.filaRespostaAdm = filaRespostaAdm;
    }

    @TransactionalEventListener
    public void publicar(ModuloEvento evento) {

        try {

            Map<String, Object> dados = new LinkedHashMap<>();

            dados.put("quemFez", logService.getQuemFez());
            dados.put("acao", evento.acao());
            dados.put("afetado", evento.modulo());
            dados.put("id", evento.entidadeId());
            dados.put("resultado", "SUCESSO");
            dados.put("detalhes", evento.descricao());

            dados.put("dataHora", LocalDateTime.now(
                    ZoneId.of("America/Fortaleza")
            ).toString());

            // Preservar os campos do evento original
            dados.put("eventoId", evento.eventoId());
            dados.put("modulo", evento.modulo());
            dados.put("entidadeId", evento.entidadeId());
            dados.put("descricao", evento.descricao());
            dados.put("ocorridoEm", evento.ocorridoEm());

            MessageBuilder builder = MessageBuilder
                    .withBody(objectMapper.writeValueAsBytes(dados));

            builder.setContentType("application/json");
            builder.setContentEncoding("UTF-8");
            builder.setDeliveryMode(MessageDeliveryMode.PERSISTENT);

            if ("ADM".equals(evento.modulo())) {

                builder.setReplyTo(filaRespostaAdm);
                builder.setCorrelationId(evento.eventoId());
            }

            Message mensagem = builder.build();

            rabbitTemplate.send("", fila, mensagem);

            log.info(
                    "Evento JSON enviado: modulo={} acao={} id={}",
                    evento.modulo(),
                    evento.acao(),
                    evento.eventoId()
            );

        } catch (Exception exception) {

            log.error(
                    "Operacao salva, mas nao foi possivel publicar o evento {}",
                    evento.eventoId(),
                    exception
            );
        }
    }
}