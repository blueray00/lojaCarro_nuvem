package br.org.edu.ifrn.LojaCarro.mensageria;

import br.org.edu.ifrn.LojaCarro.caixa.CaixaLogPublisher;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.mockito.ArgumentCaptor;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CaixaLogPublisherTest {

    private RabbitTemplate rabbitTemplate;
    private CaixaLogPublisher publisher;

    @BeforeEach
    void preparar() {

        rabbitTemplate = mock(RabbitTemplate.class);
        publisher = new CaixaLogPublisher(rabbitTemplate);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        "2",
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
                )
        );
    }

    @AfterEach
    void limpar() {

        SecurityContextHolder.clearContext();

        if (TransactionSynchronizationManager
                .isSynchronizationActive()) {

            TransactionSynchronizationManager.clearSynchronization();
        }

        TransactionSynchronizationManager
                .setActualTransactionActive(false);
    }

    @Test
    void devePublicarJsonComAutorAcaoEId() throws Exception {

        publisher.enviarLog(
                "ABERTURA_CAIXA",
                1L,
                "Caixa aberto"
        );

        ArgumentCaptor<Message> captor =
                ArgumentCaptor.forClass(Message.class);

        verify(rabbitTemplate).send(
                eq(""),
                eq("sistema.logs"),
                captor.capture()
        );

        Message mensagem = captor.getValue();

        JsonNode json = new ObjectMapper()
                .readTree(mensagem.getBody());

        assertEquals("ADMIN #2", json.get("quemFez").asText());
        assertEquals("ABERTURA_CAIXA", json.get("acao").asText());
        assertEquals("CAIXA", json.get("afetado").asText());
        assertEquals(1L, json.get("id").asLong());
        assertEquals("SUCESSO", json.get("resultado").asText());

        assertEquals(
                "application/json",
                mensagem.getMessageProperties().getContentType()
        );
    }

    @Test
    void devePublicarSomenteDepoisDoCommit() {

        TransactionSynchronizationManager.initSynchronization();

        TransactionSynchronizationManager
                .setActualTransactionActive(true);

        publisher.enviarLog(
                "ENTRADA_CAIXA",
                1L,
                "Entrada registrada"
        );

        verifyNoInteractions(rabbitTemplate);

        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);

        verify(rabbitTemplate).send(
                eq(""),
                eq("sistema.logs"),
                any(Message.class)
        );
    }

    @Test
    void naoDevePublicarSucessoQuandoOcorrerRollback() {

        TransactionSynchronizationManager.initSynchronization();

        TransactionSynchronizationManager
                .setActualTransactionActive(true);

        publisher.enviarLog(
                "ENTRADA_CAIXA",
                1L,
                "Entrada registrada"
        );

        TransactionSynchronizationManager
                .getSynchronizations()
                .forEach(sincronizacao ->
                        sincronizacao.afterCompletion(
                                TransactionSynchronization.STATUS_ROLLED_BACK
                        )
                );

        verifyNoInteractions(rabbitTemplate);
    }
}