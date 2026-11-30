package br.org.edu.ifrn.LojaCarro.adm.mensageria;

import br.org.edu.ifrn.LojaCarro.adm.eventos.AdmResposta;
import br.org.edu.ifrn.LojaCarro.adm.service.AdmService;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class AdmRespostaConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(AdmRespostaConsumer.class);

    private final AdmService admService;
    private final ObjectMapper objectMapper;

    public AdmRespostaConsumer(
            AdmService admService,
            ObjectMapper objectMapper) {

        this.admService = admService;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "${app.rabbitmq.fila-resposta-adm}")
    public void receber(String json) throws JsonProcessingException {

        AdmResposta resposta =
                objectMapper.readValue(json, AdmResposta.class);

        if ("CONFIRMADO".equals(resposta.status())) {

            admService.confirmar(resposta.eventoId());

            log.info(
                    "ADM recebeu resposta: evento={} status={}",
                    resposta.eventoId(),
                    resposta.status()
            );
        }
    }
}