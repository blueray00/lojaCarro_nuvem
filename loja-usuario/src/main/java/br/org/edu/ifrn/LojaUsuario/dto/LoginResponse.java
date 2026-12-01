package br.org.edu.ifrn.LojaUsuario.dto;

public record LoginResponse(
        String token,
        String tipo,
        long expiresIn,
        UsuarioResponse usuario
) {
}