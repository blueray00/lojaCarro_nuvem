package br.org.edu.ifrn.LojaCarro;

import br.org.edu.ifrn.LojaCarro.model.Carro;
import br.org.edu.ifrn.LojaCarro.model.enums.*;
import br.org.edu.ifrn.LojaCarro.repository.AgendamentoRepository;
import br.org.edu.ifrn.LojaCarro.repository.CarroRepository;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.Map;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AgendamentoIntegrationTest {

    @Value("${app.jwt.secret}")
    private String segredoJwt;

    @Value("${app.jwt.issuer}")
    private String emissorJwt;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CarroRepository carroRepository;

    @Autowired
    private AgendamentoRepository agendamentoRepository;

    private Carro carro;
    private Carro outroCarro;
    private LocalDateTime inicio;

    @MockitoBean
    private RabbitTemplate rabbitTemplate;

    @BeforeEach
    void preparar() {

        carro = criarCarro("Corolla");
        outroCarro = criarCarro("Onix");

        inicio = LocalDate.now(
                        ZoneId.of("America/Fortaleza"))
                .with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                .atTime(14, 0);
    }

    @AfterEach
    void limpar() {

        agendamentoRepository.deleteAll(
                agendamentoRepository
                        .findAllByCarroIdOrderByInicioAsc(carro.getId())
        );

        agendamentoRepository.deleteAll(
                agendamentoRepository
                        .findAllByCarroIdOrderByInicioAsc(outroCarro.getId())
        );

        carroRepository.deleteById(carro.getId());
        carroRepository.deleteById(outroCarro.getId());
    }

    private Carro criarCarro(String modelo) {

        Carro c = new Carro();

        c.setMarca("Marca Teste");
        c.setModelo(modelo);
        c.setAnoFabricacao(2023);
        c.setAnoModelo(2024);
        c.setCor("Prata");
        c.setQuilometragem(10000);
        c.setCombustivel(Combustivel.FLEX);
        c.setTransmissao(Transmissao.MANUAL);
        c.setPreco(new BigDecimal("80000.00"));
        c.setDescricao("Veiculo para teste de integracao");
        c.setSituacao(SituacaoVeiculo.DISPONIVEL);
        c.setFotografia("teste.jpg");
        c.setAtivo(true);

        return carroRepository.saveAndFlush(c);
    }

    private RequestPostProcessor cliente(Long id) {

        return jwt()
                .jwt(j -> j
                        .subject(id.toString())
                        .claim("perfil", "CLIENTE"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_CLIENTE")
                );
    }

    private RequestPostProcessor administrador() {

        return jwt()
                .jwt(j -> j
                        .subject("999")
                        .claim("perfil", "ADMIN"))
                .authorities(
                        new SimpleGrantedAuthority("ROLE_ADMIN")
                );
    }

    private String corpo(
            Long carroId,
            LocalDateTime horario
    ) throws Exception {

        return objectMapper.writeValueAsString(
                Map.of(
                        "carroId", carroId,
                        "inicio", horario.toString()
                )
        );
    }

    private Long agendar(
            Long clienteId,
            Long carroId,
            LocalDateTime horario
    ) throws Exception {

        String resposta = mockMvc.perform(
                        post("/agendamentos")
                                .with(cliente(clienteId))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo(carroId, horario))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMADO"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return objectMapper.readTree(resposta)
                .get("id")
                .asLong();
    }

    // TESTE 1 - CRIACAO E PERSISTENCIA

    @Test
    void deveCriarEPersistirAgendamento() throws Exception {

        Long id = agendar(101L, carro.getId(), inicio);

        var salvo = agendamentoRepository.findById(id)
                .orElseThrow();

        assertEquals(101L, salvo.getClienteId());
        assertEquals(inicio, salvo.getInicio());
        assertEquals(inicio.plusMinutes(30), salvo.getFim());

        assertEquals(
                StatusAgendamento.CONFIRMADO,
                salvo.getStatus()
        );
    }

    // TESTE 2 - CONFLITO DE HORARIOS

    @Test
    void deveImpedirAgendamentoSobreposto() throws Exception {

        agendar(101L, carro.getId(), inicio);

        mockMvc.perform(
                        post("/agendamentos")
                                .with(cliente(102L))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo(
                                        carro.getId(),
                                        inicio.plusMinutes(15)
                                ))
                )
                .andExpect(status().isConflict());
    }

    // TESTE 3 - HORARIO SEM CONFLITO

    @Test
    void devePermitirHorarioPosterior() throws Exception {

        agendar(101L, carro.getId(), inicio);

        agendar(
                102L,
                carro.getId(),
                inicio.plusHours(1)
        );

        assertEquals(
                2,
                agendamentoRepository
                        .findAllByCarroIdOrderByInicioAsc(carro.getId())
                        .size()
        );
    }

    // TESTE 4 - VEICULOS DIFERENTES

    @Test
    void devePermitirMesmoHorarioParaVeiculosDiferentes()
            throws Exception {

        agendar(101L, carro.getId(), inicio);

        agendar(102L, outroCarro.getId(), inicio);

        assertEquals(
                1,
                agendamentoRepository
                        .findAllByCarroIdOrderByInicioAsc(carro.getId())
                        .size()
        );

        assertEquals(
                1,
                agendamentoRepository
                        .findAllByCarroIdOrderByInicioAsc(outroCarro.getId())
                        .size()
        );
    }

    // TESTE 5 - CANCELAMENTO LIBERA HORARIO

    @Test
    void deveLiberarHorarioAposCancelamento() throws Exception {

        Long id = agendar(101L, carro.getId(), inicio);

        mockMvc.perform(
                        put("/agendamentos/{id}/cancelar", id)
                                .with(cliente(101L))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELADO"));

        agendar(102L, carro.getId(), inicio);
    }

    // TESTE 6 - PRIVACIDADE

    @Test
    void deveImpedirCancelamentoPorOutroCliente()
            throws Exception {

        Long id = agendar(101L, carro.getId(), inicio);

        mockMvc.perform(
                        put("/agendamentos/{id}/cancelar", id)
                                .with(cliente(102L))
                )
                .andExpect(status().isNotFound());

        assertEquals(
                StatusAgendamento.CONFIRMADO,
                agendamentoRepository.findById(id)
                        .orElseThrow()
                        .getStatus()
        );
    }

    // TESTE 7 - AUTENTICACAO OBRIGATORIA

    @Test
    void deveImpedirAgendamentoSemAutenticacao()
            throws Exception {

        mockMvc.perform(
                        post("/agendamentos")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo(carro.getId(), inicio))
                )
                .andExpect(status().isUnauthorized());
    }

    // TESTE 8 - AUTORIZACAO ADMINISTRATIVA

    @Test
    void deveImpedirClienteDeAcessarListagemAdministrativa()
            throws Exception {

        mockMvc.perform(
                        get("/agendamentos/admin")
                                .with(cliente(101L))
                )
                .andExpect(status().isForbidden());
    }

    // TESTE 9 - CANCELAMENTO ADMINISTRATIVO

    @Test
    void devePermitirCancelamentoPeloAdministrador()
            throws Exception {

        Long id = agendar(101L, carro.getId(), inicio);

        mockMvc.perform(
                        put("/agendamentos/{id}/cancelar", id)
                                .with(administrador())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELADO"));
    }

    // TESTE 10 - CONSULTA INDIVIDUAL

    @Test
    void deveListarSomenteAgendamentosDoCliente()
            throws Exception {

        Long id = agendar(101L, carro.getId(), inicio);

        agendar(102L, outroCarro.getId(), inicio);

        mockMvc.perform(
                        get("/agendamentos/meus")
                                .with(cliente(101L))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(id.intValue()))
                .andExpect(jsonPath("$[0].clienteId")
                        .value(101));
    }

    // TESTE 11 - CONCORRENCIA

    @Test
    void deveImpedirDoisAgendamentosSimultaneos()
            throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(2);

        CountDownLatch preparados = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);

        try {

            Callable<Integer> primeiraRequisicao = () -> {

                preparados.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new TimeoutException();
                }

                return mockMvc.perform(
                                post("/agendamentos")
                                        .with(cliente(101L))
                                        .contentType(
                                                MediaType.APPLICATION_JSON
                                        )
                                        .content(corpo(
                                                carro.getId(),
                                                inicio
                                        ))
                        )
                        .andReturn()
                        .getResponse()
                        .getStatus();
            };

            Callable<Integer> segundaRequisicao = () -> {

                preparados.countDown();

                if (!iniciar.await(10, TimeUnit.SECONDS)) {
                    throw new TimeoutException();
                }

                return mockMvc.perform(
                                post("/agendamentos")
                                        .with(cliente(102L))
                                        .contentType(
                                                MediaType.APPLICATION_JSON
                                        )
                                        .content(corpo(
                                                carro.getId(),
                                                inicio
                                        ))
                        )
                        .andReturn()
                        .getResponse()
                        .getStatus();
            };

            Future<Integer> primeira =
                    executor.submit(primeiraRequisicao);

            Future<Integer> segunda =
                    executor.submit(segundaRequisicao);

            assertTrue(
                    preparados.await(10, TimeUnit.SECONDS)
            );

            iniciar.countDown();

            int status1 = primeira.get(30, TimeUnit.SECONDS);
            int status2 = segunda.get(30, TimeUnit.SECONDS);

            List<Integer> resultados =
                    List.of(status1, status2);

            assertTrue(resultados.contains(201));
            assertTrue(resultados.contains(409));

            long confirmados = agendamentoRepository
                    .findAllByCarroIdOrderByInicioAsc(carro.getId())
                    .stream()
                    .filter(a -> a.getStatus()
                            == StatusAgendamento.CONFIRMADO)
                    .count();

            assertEquals(1L, confirmados);

        } finally {

            iniciar.countDown();
            executor.shutdownNow();
            executor.awaitTermination(30, TimeUnit.SECONDS);
        }
    }
    private String gerarTokenReal(
            String perfil,
            Instant expiracao
    ) {

        byte[] chave = Base64.getDecoder().decode(segredoJwt);

        var secretKey = new SecretKeySpec(
                chave,
                "HmacSHA256"
        );

        JwtEncoder encoder = new NimbusJwtEncoder(
                new ImmutableSecret<>(secretKey)
        );

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(emissorJwt)
                .subject("101")
                .issuedAt(Instant.now().minusSeconds(7200))
                .expiresAt(expiracao)
                .claim("perfil", perfil)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return encoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

// TESTE 12 - TOKEN INVALIDO

    @Test
    void deveRejeitarTokenInvalido() throws Exception {

        mockMvc.perform(
                        get("/agendamentos/meus")
                                .header(
                                        "Authorization",
                                        "Bearer token-invalido"
                                )
                )
                .andExpect(status().isUnauthorized());
    }

// TESTE 13 - TOKEN ADULTERADO

    @Test
    void deveRejeitarTokenAdulterado() throws Exception {

        String token = gerarTokenReal(
                "CLIENTE",
                Instant.now().plusSeconds(3600)
        );

        String[] partes = token.split("\\.");

        String assinatura = partes[2];

        char primeiro = assinatura.charAt(0) == 'A'
                ? 'B'
                : 'A';

        partes[2] = primeiro + assinatura.substring(1);

        String adulterado = String.join(".", partes);

        mockMvc.perform(
                        get("/agendamentos/meus")
                                .header(
                                        "Authorization",
                                        "Bearer " + adulterado
                                )
                )
                .andExpect(status().isUnauthorized());
    }

// TESTE 14 - TOKEN EXPIRADO

    @Test
    void deveRejeitarTokenExpirado() throws Exception {

        String token = gerarTokenReal(
                "CLIENTE",
                Instant.now().minusSeconds(3600)
        );

        mockMvc.perform(
                        get("/agendamentos/meus")
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());
    }

// TESTE 15 - PROTECAO DO ESTOQUE

    @Test
    void deveImpedirClienteDeExcluirVeiculo() throws Exception {

        String token = gerarTokenReal(
                "CLIENTE",
                Instant.now().plusSeconds(3600)
        );

        mockMvc.perform(
                        delete("/carro/{id}", carro.getId())
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isForbidden());

        assertTrue(
                carroRepository.findById(carro.getId())
                        .orElseThrow()
                        .isAtivo()
        );
    }

// TESTE 16 - TOKEN VALIDO

    @Test
    void deveAceitarTokenValido() throws Exception {

        String token = gerarTokenReal(
                "CLIENTE",
                Instant.now().plusSeconds(3600)
        );

        mockMvc.perform(
                        get("/agendamentos/meus")
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isOk());
    }
}