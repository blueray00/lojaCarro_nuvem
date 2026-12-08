package br.org.edu.ifrn.LojaUsuario.services;

import br.org.edu.ifrn.LojaUsuario.dto.CadastroRequest;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class UserServiceTest {

    private UserRepository repository;
    private BCryptPasswordEncoder encoder;
    private UserService service;

    @BeforeEach
    void preparar() {

        repository = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        service = new UserService(repository, encoder);

        when(repository.saveAndFlush(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void deveCadastrarUsuarioComoCliente() {

        User usuario = service.cadastrar(
                new CadastroRequest(
                        "Cliente Teste",
                        "cliente@teste.com",
                        "Senha@123"
                )
        );

        assertEquals(Perfil.CLIENTE, usuario.getPerfil());
        assertEquals("CLIENTE", usuario.getCargo());

        verify(repository).saveAndFlush(usuario);
    }

    @Test
    void deveCriptografarSenhaAntesDeSalvar() {

        User usuario = service.cadastrar(
                new CadastroRequest(
                        "Cliente Teste",
                        "cliente@teste.com",
                        "Senha@123"
                )
        );

        assertNotEquals("Senha@123", usuario.getSenha());

        assertTrue(
                encoder.matches("Senha@123", usuario.getSenha())
        );
    }

    @Test
    void deveNormalizarNomeEEmail() {

        User usuario = service.cadastrar(
                new CadastroRequest(
                        "  Cliente Teste  ",
                        "  CLIENTE@TESTE.COM  ",
                        "Senha@123"
                )
        );

        assertEquals("Cliente Teste", usuario.getNome());
        assertEquals("cliente@teste.com", usuario.getEmail());
    }

    @Test
    void deveRejeitarEmailDuplicado() {

        when(repository.existsByEmailIgnoreCase(
                "cliente@teste.com"
        )).thenReturn(true);

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.cadastrar(
                        new CadastroRequest(
                                "Cliente Teste",
                                "cliente@teste.com",
                                "Senha@123"
                        )
                )
        );

        assertEquals(409, erro.getStatusCode().value());

        verify(repository, never())
                .saveAndFlush(any(User.class));
    }

    @Test
    void deveRejeitarSenhaMaiorQue72Bytes() {

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.cadastrar(
                        new CadastroRequest(
                                "Cliente Teste",
                                "cliente@teste.com",
                                "á".repeat(40)
                        )
                )
        );

        assertEquals(400, erro.getStatusCode().value());

        verifyNoInteractions(repository);
    }

    @Test
    void deveTratarViolacaoDeIntegridade() {

        when(repository.saveAndFlush(any(User.class)))
                .thenThrow(
                        new DataIntegrityViolationException(
                                "Email duplicado"
                        )
                );

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.cadastrar(
                        new CadastroRequest(
                                "Cliente Teste",
                                "cliente@teste.com",
                                "Senha@123"
                        )
                )
        );

        assertEquals(409, erro.getStatusCode().value());
    }
}