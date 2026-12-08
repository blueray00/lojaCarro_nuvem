package br.org.edu.ifrn.LojaUsuario.integration;

import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import br.org.edu.ifrn.LojaUsuario.security.JwtService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    private User cliente;
    private User admin;

    @BeforeEach
    void preparar() {

        repository.deleteAll();

        cliente = criarUsuario(
                "Cliente Teste",
                "cliente@teste.com",
                Perfil.CLIENTE
        );

        admin = criarUsuario(
                "Administrador Teste",
                "admin@teste.com",
                Perfil.ADMIN
        );
    }

    private User criarUsuario(
            String nome,
            String email,
            Perfil perfil
    ) {

        User usuario = new User();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenha(
                passwordEncoder.encode("Senha@123")
        );
        usuario.setPerfil(perfil);
        usuario.setCargo(perfil.name());

        return repository.saveAndFlush(usuario);
    }

    @Test
    void deveCadastrarClienteSemExporSenha() throws Exception {

        String json = objectMapper.writeValueAsString(
                Map.of(
                        "nome", "Novo Cliente",
                        "email", "novo@teste.com",
                        "senha", "Senha@123"
                )
        );

        mockMvc.perform(
                post("/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        User salvo = repository
                .findByEmailIgnoreCase("novo@teste.com")
                .orElseThrow();

        assertNotEquals("Senha@123", salvo.getSenha());

        assertTrue(
                passwordEncoder.matches(
                        "Senha@123",
                        salvo.getSenha()
                )
        );
    }

    @Test
    void naoDevePermitirCadastroPublicoComoAdmin()
            throws Exception {

        String json = objectMapper.writeValueAsString(
                Map.of(
                        "nome", "Novo Usuario",
                        "email", "novo@teste.com",
                        "senha", "Senha@123",
                        "perfil", "ADMIN",
                        "cargo", "ADMIN"
                )
        );

        mockMvc.perform(
                post("/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.cargo").value("CLIENTE"));

        User salvo = repository
                .findByEmailIgnoreCase("novo@teste.com")
                .orElseThrow();

        assertEquals(Perfil.CLIENTE, salvo.getPerfil());
    }

    @Test
    void deveRejeitarCadastroComDadosInvalidos()
            throws Exception {

        String json = objectMapper.writeValueAsString(
                Map.of(
                        "nome", "",
                        "email", "email-invalido",
                        "senha", "123"
                )
        );

        mockMvc.perform(
                post("/auth/cadastro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        )
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveRealizarLoginEGerarToken() throws Exception {

        String json = objectMapper.writeValueAsString(
                Map.of(
                        "email", "cliente@teste.com",
                        "senha", "Senha@123"
                )
        );

        mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario.perfil")
                        .value("CLIENTE"))
                .andExpect(jsonPath("$.usuario.senha")
                        .doesNotExist());
    }

    @Test
    void deveRejeitarLoginComSenhaIncorreta()
            throws Exception {

        String json = objectMapper.writeValueAsString(
                Map.of(
                        "email", "cliente@teste.com",
                        "senha", "SenhaErrada"
                )
        );

        mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveBloquearConsultaSemAutenticacao()
            throws Exception {

        mockMvc.perform(
                get("/usuarios")
        )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveBloquearClienteEmEndpointAdministrativo()
            throws Exception {

        String token = jwtService.gerarToken(cliente);

        mockMvc.perform(
                get("/usuarios")
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirConsultaDeUsuariosPorAdmin()
            throws Exception {

        String token = jwtService.gerarToken(admin);

        mockMvc.perform(
                get("/usuarios/" + cliente.getId())
                        .header(
                                "Authorization",
                                "Bearer " + token
                        )
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome")
                        .value("Cliente Teste"))
                .andExpect(jsonPath("$.perfil")
                        .value("CLIENTE"))
                .andExpect(jsonPath("$.senha")
                        .doesNotExist());
    }
    @Test
    void deveRejeitarTokenInvalido() throws Exception {

        mockMvc.perform(
                        get("/usuarios")
                                .header(
                                        "Authorization",
                                        "Bearer token-invalido"
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenAdulterado() throws Exception {

        String token = jwtService.gerarToken(admin);

        String[] partes = token.split("\\.");

        String assinatura = partes[2];

        char primeiro = assinatura.charAt(0) == 'A'
                ? 'B'
                : 'A';

        partes[2] = primeiro + assinatura.substring(1);

        String tokenAdulterado = String.join(".", partes);

        mockMvc.perform(
                        get("/usuarios")
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenAdulterado
                                )
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveRejeitarTokenExpirado() throws Exception {

        Instant agora = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("loja-usuario")
                .subject(admin.getId().toString())
                .issuedAt(agora.minusSeconds(7200))
                .expiresAt(agora.minusSeconds(3600))
                .claim("perfil", "ADMIN")
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        String tokenExpirado = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        mockMvc.perform(
                        get("/usuarios")
                                .header(
                                        "Authorization",
                                        "Bearer " + tokenExpirado
                                )
                )
                .andExpect(status().isUnauthorized());
    }
}