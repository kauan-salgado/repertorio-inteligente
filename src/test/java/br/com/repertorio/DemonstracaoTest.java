package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A versão hospedada: músicas lidas dos scripts SQL e guardadas na memória. */
class DemonstracaoTest {

    @Test
    void leColunasTextosComAspaENumeros() {
        String script = """
                -- comentário com 'aspas' que deve ser ignorado
                INSERT INTO musicas (titulo, artista, tom, ritmo, bpm, progressao) VALUES
                    ('Pingo D''Água', 'Dupla Exemplo', 'G', 'modão', 78, 'G D Em C'),
                    ('Segunda', '', 'Em', '', 0, '');
                """;

        List<Musica> musicas = CargaDeMusicas.ler(script);

        assertEquals(2, musicas.size());
        assertEquals("Pingo D'Água", musicas.get(0).titulo());
        assertEquals(78, musicas.get(0).bpm());
        assertEquals("G D Em C", musicas.get(0).textoDaProgressao());
        assertTrue(musicas.get(1).progressao().isEmpty());
    }

    @Test
    void scriptQuebradoDaErroClaro() {
        String script = "INSERT INTO musicas (titulo, tom) VALUES ('Sem fim', 'G'";

        assertThrows(IllegalArgumentException.class, () -> CargaDeMusicas.ler(script));
    }

    @Test
    void carregaTodasAsMusicasDosScriptsDoBanco() {
        List<Musica> exemplos = CargaDeMusicas.doRecurso("/banco/exemplos.sql");
        List<Musica> show = CargaDeMusicas.doRecurso("/banco/repertorio-show-sertanejo.sql");

        assertEquals(10, exemplos.size());
        // O acervo do show cresce quando cifras novas são exportadas; as 99 da lista original nunca saem.
        assertTrue(show.size() >= 99, "o show tem " + show.size() + " músicas");
    }

    @Test
    void repositorioEmMemoriaNumeraListaEmOrdemEExclui() {
        Musica zebra = musica("zebra");
        Musica agua = musica("Água Viva");
        MusicaRepositoryEmMemoria repositorio = new MusicaRepositoryEmMemoria(List.of(zebra, agua), 10);

        assertEquals(List.of("Água Viva", "zebra"), repositorio.listar().stream().map(Musica::titulo).toList());
        assertEquals("zebra", repositorio.buscarPorId(1).orElseThrow().titulo());
        assertTrue(repositorio.excluir(1));
        assertFalse(repositorio.excluir(1));
        assertEquals(1, repositorio.listar().size());
    }

    @Test
    void repositorioEmMemoriaRecusaPassarDoLimite() {
        MusicaRepositoryEmMemoria repositorio = new MusicaRepositoryEmMemoria(List.of(musica("Uma")), 1);

        assertThrows(IllegalArgumentException.class, () -> repositorio.salvar(musica("Outra")));
    }

    @Test
    void folhaDoShowNumeraAsMusicasEExplicaAEmenda() {
        Musica abertura = new Musica(1, "Estrada", "Dupla", Tom.ler("G").orElseThrow(), "", 0, List.of());
        Musica segunda = new Musica(2, "Porteira", "", Tom.ler("G").orElseThrow(), "", 0, List.of());
        List<SugestorDeRepertorio.Passo> passos = List.of(
                new SugestorDeRepertorio.Passo(abertura, Compatibilidade.abertura()),
                new SugestorDeRepertorio.Passo(segunda, new Compatibilidade(35, List.of("mesmo tom (G)"))));

        String folha = FolhaDoShow.emTexto(passos);

        assertTrue(folha.contains("01. Estrada - Dupla (tom G)"));
        assertTrue(folha.contains("02. Porteira (tom G)"));
        assertTrue(folha.contains("mesmo tom (G)"));
    }

    @Test
    void acervoExportadoVoltaIgualQuandoLido() {
        List<Musica> acervo = List.of(
                new Musica(1, "Pingo D'Água", "Dupla", Tom.ler("Am").orElseThrow(), "modão", 80,
                        LeitorDeCifra.extrairAcordes("Am Dm E Am")),
                new Musica(2, "Sem Cifra", "", Tom.ler("G").orElseThrow(), "", 0, List.of()));

        List<Musica> lidas = CargaDeMusicas.ler(ExportadorDeAcervo.emSql(acervo));

        assertEquals(2, lidas.size());
        assertEquals("Pingo D'Água", lidas.get(0).titulo());
        assertEquals("Am Dm E Am", lidas.get(0).textoDaProgressao());
        assertEquals("modão", lidas.get(0).ritmo());
        assertTrue(lidas.get(1).progressao().isEmpty());
    }

    @Test
    void exportarAcervoVazioAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> ExportadorDeAcervo.emSql(List.of()));
    }

    private static Musica musica(String titulo) {
        return new Musica(0, titulo, "", Tom.ler("C").orElseThrow(), "", 0, List.of());
    }
}
