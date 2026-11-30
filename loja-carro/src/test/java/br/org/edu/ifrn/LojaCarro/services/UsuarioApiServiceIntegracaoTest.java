package br.org.edu.ifrn.LojaCarro.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioApiServiceIntegracaoTest {

    @Test
    void deveConsultarUsuarioNoLojaUsuario() {

        UsuarioApiService service = new UsuarioApiService();

        String nome = service.buscarNomePorId(1L);
        boolean gerente = service.usuarioEhGerente(1L);

        assertEquals("Usuario Teste", nome);
        assertTrue(gerente);
    }
}
