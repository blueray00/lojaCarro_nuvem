package br.org.edu.ifrn.LojaCarro.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.beans.factory.annotation.Value;

@Service
public class UsuarioApiService {

    private final RestClient restClient;

    @Autowired
    public UsuarioApiService(
            @Value("${app.usuario.api-url:http://localhost:8081}")
            String usuarioApiUrl
    ) {
        this(RestClient.builder()
                .baseUrl(usuarioApiUrl)
                .build());
    }

    public UsuarioApiService(RestClient restClient) {
        this.restClient = restClient;
    }

    public String buscarNomePorId(Long usuarioId) {

        UsuarioResponse usuario = buscarUsuarioPorId(usuarioId);

        return usuario.getNome();
    }

    public boolean usuarioEhGerente(Long usuarioId) {

        UsuarioResponse usuario = buscarUsuarioPorId(usuarioId);

        return usuario.getCargo() != null
                && "gerente".equalsIgnoreCase(
                usuario.getCargo().trim()
        );
    }

    private UsuarioResponse buscarUsuarioPorId(Long usuarioId) {

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        UsuarioResponse usuario = restClient.get()
                .uri("/usuarios/{id}", usuarioId)
                .headers(headers -> {

                    if (authentication instanceof JwtAuthenticationToken jwt
                            && jwt.isAuthenticated()) {

                        headers.setBearerAuth(
                                jwt.getToken().getTokenValue()
                        );
                    }

                })
                .retrieve()
                .body(UsuarioResponse.class);

        if (usuario == null) {
            throw new RuntimeException(
                    "Usuario nao encontrado."
            );
        }

        return usuario;
    }

    private static class UsuarioResponse {

        private Long id;
        private String nome;
        private String cargo;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getNome() {
            return nome;
        }

        public void setNome(String nome) {
            this.nome = nome;
        }

        public String getCargo() {
            return cargo;
        }

        public void setCargo(String cargo) {
            this.cargo = cargo;
        }
    }
}