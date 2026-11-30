package br.org.edu.ifrn.LojaCarro.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class UsuarioApiServiceIntegracaoTest {

    private UsuarioApiService service;
    private MockRestServiceServer server;

    @BeforeEach
    void setUp() {

        RestClient.Builder builder = RestClient.builder()
                .baseUrl("http://localhost:8081");

        server = MockRestServiceServer.bindTo(builder).build();

        service = new UsuarioApiService(builder.build());
    }

    @Test
    void deveConsultarUsuarioNoLojaUsuario() {

        server.expect(requestTo("http://localhost:8081/usuarios/1"))
                .andRespond(withSuccess("""
                        {
                            "id": 1,
                            "nome": "Usuario Teste",
                            "cargo": "gerente"
                        }
                        """, MediaType.APPLICATION_JSON));

        String nome = service.buscarNomePorId(1L);

        assertEquals("Usuario Teste", nome);

        server.verify();
    }

    @Test
    void deveIdentificarUsuarioGerente() {

        server.expect(requestTo("http://localhost:8081/usuarios/1"))
                .andRespond(withSuccess("""
                        {
                            "id": 1,
                            "nome": "Usuario Teste",
                            "cargo": "gerente"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertTrue(service.usuarioEhGerente(1L));

        server.verify();
    }

    @Test
    void deveIdentificarUsuarioQueNaoEhGerente() {

        server.expect(requestTo("http://localhost:8081/usuarios/2"))
                .andRespond(withSuccess("""
                        {
                            "id": 2,
                            "nome": "Usuario Comum",
                            "cargo": "vendedor"
                        }
                        """, MediaType.APPLICATION_JSON));

        assertFalse(service.usuarioEhGerente(2L));

        server.verify();
    }
}