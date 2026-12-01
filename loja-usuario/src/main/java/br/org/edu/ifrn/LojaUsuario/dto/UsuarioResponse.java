package br.org.edu.ifrn.LojaUsuario.dto;

import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;

public record UsuarioResponse(
        Long id,
        String nome,
        String email,
        String cargo,
        Perfil perfil
) {

    public static UsuarioResponse from(User user) {
        return new UsuarioResponse(
                user.getId(),
                user.getNome(),
                user.getEmail(),
                user.getCargo(),
                user.getPerfil()
        );
    }
}