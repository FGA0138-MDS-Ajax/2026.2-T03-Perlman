package br.com.motivafit.bootstrap;

import br.com.motivafit.entity.Usuario;
import br.com.motivafit.enums.Perfil;
import br.com.motivafit.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@Profile("prod & !dev")
@Order(1)
public class DadosProducaoBootstrap implements CommandLineRunner {
    private final JdbcTemplate jdbc;
    private final UsuarioRepository usuarios;
    private final CargaDadosIniciais carga;
    private final String emailSuperusuario;

    public DadosProducaoBootstrap(JdbcTemplate jdbc, UsuarioRepository usuarios, CargaDadosIniciais carga,
                                 @Value("${admin.bootstrap.email}") String emailSuperusuario) {
        this.jdbc = jdbc;
        this.usuarios = usuarios;
        this.carga = carga;
        this.emailSuperusuario = emailSuperusuario;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // O bloqueio impede duas instâncias de executarem a carga simultaneamente.
        Boolean concluida = jdbc.queryForObject(
                "SELECT concluida_em IS NOT NULL FROM carga_inicial WHERE nome = 'producao-v1' FOR UPDATE",
                Boolean.class);
        if (Boolean.TRUE.equals(concluida)) return;

        Usuario responsavel = usuarios.findByEmail(emailSuperusuario)
                .filter(usuario -> usuario.getPerfil() == Perfil.SUPERUSUARIO && Boolean.TRUE.equals(usuario.getAtivo()))
                .orElseThrow(() -> new IllegalStateException(
                        "CARGA_SEM_RESPONSAVEL: configure um superusuário ativo em SUPERUSUARIO_EMAIL e SUPERUSUARIO_SENHA"));

        var catalogo = carga.criarCatalogo();
        carga.criarTreinos(List.of(responsavel), catalogo);
        carga.criarRefreshTokenRevogado(responsavel, "prod-seed");
        // A marca só é persistida se todos os dados forem gravados com sucesso.
        jdbc.update("UPDATE carga_inicial SET concluida_em = now() WHERE nome = 'producao-v1'");
    }
}
