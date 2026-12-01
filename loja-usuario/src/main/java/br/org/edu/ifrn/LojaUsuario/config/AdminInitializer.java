package br.org.edu.ifrn.LojaUsuario.config;

import br.org.edu.ifrn.LojaUsuario.model.User;
import br.org.edu.ifrn.LojaUsuario.model.enums.Perfil;
import br.org.edu.ifrn.LojaUsuario.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger logger =
            LoggerFactory.getLogger(AdminInitializer.class);

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email:}")
    private String email;

    @Value("${app.admin.password:}")
    private String senha;

    public AdminInitializer(
            UserRepository repository,
            PasswordEncoder passwordEncoder) {

        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (email.isBlank() && senha.isBlank()) {
            return;
        }

        if (email.isBlank() || senha.isBlank()) {
            throw new IllegalStateException(
                    "Configure o e-mail e a senha do administrador."
            );
        }

        String emailNormalizado = email.trim()
                .toLowerCase(Locale.ROOT);

        Optional<User> existente =
                repository.findByEmailIgnoreCase(emailNormalizado);

        if (existente.isPresent()) {

            if (existente.get().getPerfil() != Perfil.ADMIN) {
                throw new IllegalStateException(
                        "O e-mail administrativo pertence a um cliente."
                );
            }

            return;
        }

        if (senha.length() < 12 ||
                senha.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new IllegalStateException(
                    "A senha administrativa deve possuir pelo menos "
                            + "12 caracteres e no maximo 72 bytes."
            );
        }

        User admin = new User();

        admin.setNome("Administrador");
        admin.setEmail(emailNormalizado);
        admin.setSenha(passwordEncoder.encode(senha));
        admin.setCargo("GERENTE");
        admin.setPerfil(Perfil.ADMIN);

        repository.save(admin);

        logger.info("Administrador inicial criado com sucesso.");
    }
}