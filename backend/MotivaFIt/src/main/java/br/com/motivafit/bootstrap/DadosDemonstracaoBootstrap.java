package br.com.motivafit.bootstrap;

import br.com.motivafit.entity.*;
import br.com.motivafit.enums.*;
import br.com.motivafit.repository.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Component
@Profile("dev")
public class DadosDemonstracaoBootstrap implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final CargaDadosIniciais carga;
    private final ConviteAdminRepository convites;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Value("${admin.bootstrap.email:superusuario-test@motivafit.com}")
    private String emailSuperusuario;

    @Value("${admin.bootstrap.senha-temporaria:SenhaBootstrapTeste123!}")
    private String senhaSuperusuario;

    public DadosDemonstracaoBootstrap(UsuarioRepository usuarios, CargaDadosIniciais carga,
                                     ConviteAdminRepository convites, PasswordEncoder passwordEncoder,
                                     JdbcTemplate jdbcTemplate) {
        this.usuarios = usuarios;
        this.carga = carga;
        this.convites = convites;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        limparDadosAplicacao();

        String emailAdmin = emailSuperusuario == null || emailSuperusuario.isBlank()
                ? "superusuario-test@motivafit.com" : emailSuperusuario;
        String senhaAdmin = senhaSuperusuario == null || senhaSuperusuario.isBlank()
                ? "SenhaBootstrapTeste123!" : senhaSuperusuario;
        Usuario superusuario = criarUsuario(emailAdmin, senhaAdmin, Perfil.SUPERUSUARIO);
        List<Usuario> usuariosDemo = new ArrayList<>();
        for (int i = 1; i <= 4; i++) {
            usuariosDemo.add(criarUsuario("usuario-teste-%02d@motivafit.com".formatted(i), "SenhaBootstrapTeste123!", Perfil.USUARIO));
        }

        List<CatalogoExercicio> itens = carga.criarCatalogo();
        carga.criarTreinos(usuariosDemo, itens);

        carga.criarRefreshTokenRevogado(usuariosDemo.getFirst(), "dev-seed");
        criarConviteRevogado(superusuario);
    }

    private void limparDadosAplicacao() {
        jdbcTemplate.execute("TRUNCATE TABLE convite_admin, registro_diario, exercicio, treino, refresh_token, catalogo_exercicio, usuario RESTART IDENTITY CASCADE");
    }

    private Usuario criarUsuario(String email, String senha, Perfil perfil) {
        return usuarios.findByEmail(email).orElseGet(() -> {
            Usuario novo = new Usuario();
            novo.setEmail(email);
            novo.setSenhaHash(passwordEncoder.encode(senha));
            novo.setPerfil(perfil);
            novo.setAtivo(true);
            return usuarios.save(novo);
        });
    }

    private void criarConviteRevogado(Usuario superusuario) {
        String hash = "dev-seed-invite-revoked";
        if (convites.findByTokenHash(hash).isPresent()) return;
        ConviteAdmin convite = new ConviteAdmin();
        convite.setConvidador(superusuario);
        convite.setEmail("administrador-convidado@motivafit.com");
        convite.setTokenHash(hash);
        convite.setExpiraEm(Instant.now().minusSeconds(3600));
        convite.setEstado(Estado.REVOGADO);
        convites.save(convite);
    }
}
