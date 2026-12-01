package br.com.motivafit;

import br.com.motivafit.bootstrap.DadosProducaoBootstrap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@Import(TestcontainersConfiguration.class)
@ActiveProfiles("prod")
@TestPropertySource(properties = {
        "JWT_SECRET=bW90aXZhZml0LXRlc3RzLW9ubHktc2VjcmV0LWtleS13aXRoLW1vcmUtdGhhbi0zMi1ieXRlcw==",
        "JWT_ISSUER=motivafit-test",
        "admin.bootstrap.email=bootstrap-prod@test.com",
        "admin.bootstrap.senha-temporaria=TesteProducao123!"
})
@SpringBootTest
@Transactional
class DadosProducaoBootstrapTests {
    @Autowired JdbcTemplate jdbc;
    @Autowired DadosProducaoBootstrap bootstrap;

    @Test
    void inicializacaoProdPersisteCargaComDonoEProtegeToken() {
        assertEquals(1, quantidade("usuario"));
        assertEquals(20, quantidade("catalogo_exercicio"));
        assertEquals(12, quantidade("treino"));
        assertEquals(48, quantidade("exercicio"));
        assertEquals(36, quantidade("registro_diario"));
        assertEquals(1, quantidade("refresh_token"));
        assertEquals(0, quantidade("convite_admin"));
        assertEquals(6L, jdbc.queryForObject("SELECT count(*) FROM treino WHERE visibilidade = 'PUBLICO'", Long.class));
        assertEquals(12L, jdbc.queryForObject("SELECT count(*) FROM treino t JOIN usuario u ON u.id = t.usuario_id WHERE u.email = 'bootstrap-prod@test.com'", Long.class));
        assertEquals(1L, jdbc.queryForObject("SELECT count(*) FROM refresh_token WHERE revogacao IS NOT NULL AND validade < now()", Long.class));
        assertTrue(concluida());
    }

    @Test
    void reinicializacaoNaoDuplicaNemRecriaDadosRemovidos() {
        jdbc.update("DELETE FROM registro_diario");
        jdbc.update("UPDATE catalogo_exercicio SET nome = 'Nome editado' WHERE nome = 'Supino reto'");
        bootstrap.run();
        bootstrap.run();
        assertEquals(0, quantidade("registro_diario"));
        assertEquals(20, quantidade("catalogo_exercicio"));
        assertEquals(12, quantidade("treino"));
        assertEquals(48, quantidade("exercicio"));
        assertEquals(1, quantidade("refresh_token"));
        assertEquals(1L, jdbc.queryForObject("SELECT count(*) FROM catalogo_exercicio WHERE nome = 'Nome editado'", Long.class));
    }

    @Test
    void cargaParcialReutilizaDadosSemSobrescreverPersonalizacoes() {
        jdbc.update("UPDATE carga_inicial SET concluida_em = NULL");
        jdbc.update("DELETE FROM registro_diario WHERE chave_idempotencia = 'registro-demo-01-01'");
        jdbc.update("UPDATE catalogo_exercicio SET grupo_muscular = 'Personalizado' WHERE nome = 'Supino reto'");
        jdbc.update("UPDATE exercicio SET meta = 'Meta personalizada'");
        bootstrap.run();
        assertEquals(20, quantidade("catalogo_exercicio"));
        assertEquals(12, quantidade("treino"));
        assertEquals(48, quantidade("exercicio"));
        assertEquals(36, quantidade("registro_diario"));
        assertEquals(1, quantidade("refresh_token"));
        assertEquals("Personalizado", jdbc.queryForObject("SELECT grupo_muscular FROM catalogo_exercicio WHERE nome = 'Supino reto'", String.class));
        assertEquals(48L, jdbc.queryForObject("SELECT count(*) FROM exercicio WHERE meta = 'Meta personalizada'", Long.class));
        assertTrue(concluida());
    }

    private long quantidade(String tabela) {
        return jdbc.queryForObject("SELECT count(*) FROM " + tabela, Long.class);
    }

    private boolean concluida() {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT concluida_em IS NOT NULL FROM carga_inicial WHERE nome = 'producao-v1'", Boolean.class));
    }
}
