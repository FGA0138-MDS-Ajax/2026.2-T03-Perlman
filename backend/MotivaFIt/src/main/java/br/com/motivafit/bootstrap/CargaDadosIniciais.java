package br.com.motivafit.bootstrap;

import br.com.motivafit.entity.*;
import br.com.motivafit.enums.*;
import br.com.motivafit.repository.*;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Dados compartilhados pelos bootstraps; o chamador controla a transação. */
@Component
public class CargaDadosIniciais {
    private final CatalogoExercicioRepository catalogo;
    private final TreinoRepository treinos;
    private final ExercicioRepository exercicios;
    private final RegistroDiarioRepository registros;
    private final RefreshTokenRepository refreshTokens;

    public CargaDadosIniciais(CatalogoExercicioRepository catalogo, TreinoRepository treinos,
                             ExercicioRepository exercicios, RegistroDiarioRepository registros,
                             RefreshTokenRepository refreshTokens) {
        this.catalogo = catalogo;
        this.treinos = treinos;
        this.exercicios = exercicios;
        this.registros = registros;
        this.refreshTokens = refreshTokens;
    }

    public List<CatalogoExercicio> criarCatalogo() {
        String[][] musculacao = {
                {"Supino reto", "Peito"}, {"Supino inclinado", "Peito"}, {"Crucifixo", "Peito"},
                {"Puxada frontal", "Costas"}, {"Remada baixa", "Costas"}, {"Levantamento terra", "Costas"},
                {"Desenvolvimento de ombros", "Ombros"}, {"Elevação lateral", "Ombros"},
                {"Rosca direta", "Bíceps"}, {"Rosca martelo", "Bíceps"}, {"Tríceps pulley", "Tríceps"},
                {"Agachamento livre", "Pernas"}, {"Leg press", "Pernas"}, {"Cadeira extensora", "Quadríceps"},
                {"Mesa flexora", "Posterior de coxa"}, {"Panturrilha em pé", "Panturrilhas"}
        };
        String[][] aerobicos = {
                {"Esteira", "Corpo inteiro"}, {"Bicicleta ergométrica", "Corpo inteiro"},
                {"Elíptico", "Corpo inteiro"}, {"Remo ergométrico", "Corpo inteiro"}
        };
        List<CatalogoExercicio> itens = new ArrayList<>();
        for (String[] item : musculacao) itens.add(criarCatalogo(item[0], Modalidade.MUSCULACAO, item[1]));
        for (String[] item : aerobicos) itens.add(criarCatalogo(item[0], Modalidade.AEROBICO, item[1]));
        return itens;
    }

    public void criarTreinos(List<Usuario> usuariosDemo, List<CatalogoExercicio> itens) {
        for (int treinoIndice = 0; treinoIndice < 12; treinoIndice++) {
            Usuario usuario = usuariosDemo.get(treinoIndice % usuariosDemo.size());
            boolean musculacao = treinoIndice % 3 != 0;
            TipoTreino tipo = musculacao ? TipoTreino.MUSCULACAO : TipoTreino.AEROBICO;
            String nomeTreino = musculacao
                    ? "Treino de força %02d".formatted(treinoIndice + 1)
                    : "Treino cardio %02d".formatted(treinoIndice + 1);
            Treino treino = criarTreino(usuario, nomeTreino, tipo,
                    treinoIndice % 2 == 0 ? Visibilidade.PUBLICO : Visibilidade.PRIVADO);

            List<Exercicio> exerciciosTreino = new ArrayList<>();
            for (int exercicioIndice = 0; exercicioIndice < 4; exercicioIndice++) {
                int catalogoIndice = musculacao
                        ? (treinoIndice * 3 + exercicioIndice) % 16
                        : 16 + ((treinoIndice + exercicioIndice) % 4);
                CatalogoExercicio item = itens.get(catalogoIndice);
                exerciciosTreino.add(criarExercicio(treino, item,
                        musculacao ? "4 séries de %d repetições".formatted(8 + exercicioIndice * 2)
                                : "%d minutos".formatted(20 + exercicioIndice * 5),
                        musculacao ? "%d kg".formatted(40 + treinoIndice * 5 + exercicioIndice * 2) : null));
            }

            for (int registroIndice = 0; registroIndice < 3; registroIndice++) {
                Exercicio exercicio = exerciciosTreino.get(registroIndice);
                CatalogoExercicio item = exercicio.getCatalogoExercicio();
                boolean treinoDeForca = item.getModalidade() == Modalidade.MUSCULACAO;
                String chave = "registro-demo-%02d-%02d".formatted(treinoIndice + 1, registroIndice + 1);
                criarRegistro(usuario, item, treino, exercicio, chave,
                        treinoDeForca ? BigDecimal.valueOf(30L + treinoIndice * 5L) : null,
                        treinoDeForca ? 8 + registroIndice * 2 : null,
                        treinoDeForca ? 3 + registroIndice % 2 : null,
                        treinoDeForca ? null : 1200 + registroIndice * 300,
                        treinoDeForca ? null : BigDecimal.valueOf(3000L + registroIndice * 500L));
            }
        }
    }

    private CatalogoExercicio criarCatalogo(String nome, Modalidade modalidade, String grupo) {
        return catalogo.findByNomeIgnoreCase(nome).orElseGet(() -> catalogo.save(new CatalogoExercicio(nome, modalidade, grupo)));
    }

    private Treino criarTreino(Usuario usuario, String nome, TipoTreino tipo, Visibilidade visibilidade) {
        return treinos.findByUsuarioIdAndNome(usuario.getId(), nome).orElseGet(() -> {
            Treino treino = new Treino();
            treino.setUsuarioId(usuario.getId());
            treino.setNome(nome);
            treino.setTipo(tipo);
            treino.setVisibilidade(visibilidade);
            return treinos.save(treino);
        });
    }

    private Exercicio criarExercicio(Treino treino, CatalogoExercicio item, String meta, String recorde) {
        if (exercicios.existsByTreinoIdAndCatalogoExercicioId(treino.getId(), item.getId())) {
            return exercicios.findByTreinoId(treino.getId()).stream()
                    .filter(ex -> ex.getCatalogoExercicio().getId().equals(item.getId())).findFirst().orElseThrow();
        }
        Exercicio exercicio = new Exercicio();
        exercicio.setTreino(treino);
        exercicio.setCatalogoExercicio(item);
        exercicio.setMeta(meta);
        exercicio.setMetaRecorde(recorde);
        return exercicios.save(exercicio);
    }

    private void criarRegistro(Usuario usuario, CatalogoExercicio item, Treino treino, Exercicio exercicio,
                               String chave, BigDecimal carga, Integer repeticoes, Integer series,
                               Integer tempo, BigDecimal distancia) {
        if (registros.findByUsuarioIdAndChaveIdempotencia(usuario.getId(), chave).isPresent()) return;
        RegistroDiario registro = new RegistroDiario();
        registro.setUsuarioId(usuario.getId());
        registro.setCatalogoId(item.getId());
        registro.setTreinoId(treino.getId());
        registro.setExercicioId(exercicio == null ? null : exercicio.getId());
        registro.setTreinoNome(treino.getNome());
        registro.setExercicioNome(item.getNome());
        registro.setCargaKg(carga);
        registro.setRepeticoes(repeticoes);
        registro.setSeries(series);
        registro.setTempoS(tempo);
        registro.setDistanciaM(distancia);
        registro.setExecutadoEm(OffsetDateTime.now().minusDays(1));
        registro.setChaveIdempotencia(chave);
        registros.save(registro);
    }

    public void criarRefreshTokenRevogado(Usuario usuario, String prefixo) {
        String hash = prefixo + "-refresh-token-revoked";
        if (refreshTokens.findByHash(hash).isPresent()) return;
        RefreshToken token = new RefreshToken();
        token.setHash(hash);
        token.setFamilia(prefixo);
        token.setUsuarioId(usuario);
        token.setValidade(Date.from(Instant.now().minusSeconds(3600)));
        token.setRevogacao(Date.from(Instant.now().minusSeconds(3600)));
        refreshTokens.save(token);
    }

}
