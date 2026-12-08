package br.org.edu.ifrn.LojaUsuario.services;

import br.org.edu.ifrn.LojaUsuario.dto.LoginRequest;
import br.org.edu.ifrn.LojaUsuario.dto.LoginResponse;
import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import br.org.edu.ifrn.LojaUsuario.security.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository repository;
    private BCryptPasswordEncoder encoder;
    private JwtService jwtService;
    private AuthService service;
    private User usuario;

    @BeforeEach
    void preparar() {

        repository = mock(UserRepository.class);
        encoder = new BCryptPasswordEncoder();
        jwtService = mock(JwtService.class);

        service = new AuthService(
                repository,
                encoder,
                jwtService
        );

        usuario = new User();
        usuario.setId(1L);
        usuario.setNome("Cliente Teste");
        usuario.setEmail("cliente@teste.com");
        usuario.setSenha(encoder.encode("Senha@123"));
        usuario.setPerfil(Perfil.CLIENTE);
        usuario.setCargo("CLIENTE");

        when(repository.findByEmailIgnoreCase(
                "cliente@teste.com"
        )).thenReturn(Optional.of(usuario));

        when(jwtService.gerarToken(usuario))
                .thenReturn("token-teste");

        when(jwtService.getExpiration())
                .thenReturn(3600L);
    }

    @Test
    void deveAutenticarComCredenciaisValidas() {

        LoginResponse resposta = service.login(
                new LoginRequest(
                        "cliente@teste.com",
                        "Senha@123"
                )
        );

        assertEquals("token-teste", resposta.token());
        assertEquals("Bearer", resposta.tipo());
        assertEquals(3600L, resposta.expiresIn());
        assertEquals(Perfil.CLIENTE, resposta.usuario().perfil());

        verify(jwtService).gerarToken(usuario);
    }

    @Test
    void deveRejeitarSenhaIncorreta() {

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.login(
                        new LoginRequest(
                                "cliente@teste.com",
                                "SenhaErrada"
                        )
                )
        );

        assertEquals(401, erro.getStatusCode().value());

        verifyNoInteractions(jwtService);
    }

    @Test
    void deveRejeitarUsuarioInexistente() {

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.login(
                        new LoginRequest(
                                "inexistente@teste.com",
                                "Senha@123"
                        )
                )
        );

        assertEquals(401, erro.getStatusCode().value());

        verifyNoInteractions(jwtService);
    }

    @Test
    void deveNormalizarEmailNoLogin() {

        LoginResponse resposta = service.login(
                new LoginRequest(
                        "  CLIENTE@TESTE.COM  ",
                        "Senha@123"
                )
        );

        assertNotNull(resposta.token());

        verify(repository)
                .findByEmailIgnoreCase("cliente@teste.com");
    }

    @Test
    void deveRejeitarSenhaMaiorQue72Bytes() {

        ResponseStatusException erro = assertThrows(
                ResponseStatusException.class,
                () -> service.login(
                        new LoginRequest(
                                "cliente@teste.com",
                                "á".repeat(40)
                        )
                )
        );

        assertEquals(401, erro.getStatusCode().value());

        verifyNoInteractions(repository, jwtService);
    }
}