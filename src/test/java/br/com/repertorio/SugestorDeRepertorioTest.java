package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class SugestorDeRepertorioTest {

    private final AvaliadorDeCompatibilidade avaliador = new AvaliadorDeCompatibilidade();
    private final SugestorDeRepertorio sugestor = new SugestorDeRepertorio(avaliador);

    private static Musica musica(long id, String tom, String ritmo, int bpm, String progressao) {
        return new Musica(id, "Música " + id, "Artista Teste", Tom.ler(tom).orElseThrow(), ritmo, bpm,
                LeitorDeCifra.extrairAcordes(progressao));
    }

    @Test
    void mesmoTomEMesmaSequenciaSomamOsDoisBonus() {
        Musica atual = musica(1, "G", "", 0, "G D Em C");
        Musica candidata = musica(2, "G", "", 0, "G D Em C");

        Compatibilidade resultado = avaliador.avaliar(atual, candidata);

        assertEquals(AvaliadorDeCompatibilidade.PONTOS_MESMA_SEQUENCIA
                + AvaliadorDeCompatibilidade.PONTOS_MESMO_TOM, resultado.pontos());
    }

    @Test
    void mesmaSequenciaEmTomDistanteSugereTranspor() {
        Musica atual = musica(1, "G", "", 0, "G D Em C");
        Musica candidata = musica(2, "A", "", 0, "A E F#m D");

        Compatibilidade resultado = avaliador.avaliar(atual, candidata);

        assertEquals(AvaliadorDeCompatibilidade.PONTOS_MESMA_SEQUENCIA, resultado.pontos());
        assertTrue(resultado.motivos().stream().anyMatch(motivo -> motivo.contains("transpondo de A para G")));
    }

    @Test
    void tomRelativoValeMaisQueTomVizinho() {
        Musica atual = musica(1, "G", "", 0, "G C D G");
        Musica relativa = musica(2, "Em", "", 0, "Em Am B Em");
        Musica vizinha = musica(3, "D", "", 0, "D Bm G A");

        assertTrue(avaliador.avaliar(atual, relativa).pontos() > avaliador.avaliar(atual, vizinha).pontos());
    }

    @Test
    void ritmoIgualEAndamentoParecidoDaoPontosExtras() {
        Musica atual = musica(1, "G", "xote", 96, "G C D G");
        Musica candidata = musica(2, "A", "Xote", 100, "A F#m D E");

        Compatibilidade resultado = avaliador.avaliar(atual, candidata);

        assertEquals(AvaliadorDeCompatibilidade.PONTOS_MESMO_RITMO
                + AvaliadorDeCompatibilidade.PONTOS_ANDAMENTO_PARECIDO, resultado.pontos());
    }

    @Test
    void mesmoRitmoValeMaisQueTomVizinho() {
        Musica atual = musica(1, "G", "xote", 0, "G C D G");
        Musica mesmoRitmoTomDistante = musica(2, "A", "xote", 0, "A F#m D E");
        Musica outroRitmoTomVizinho = musica(3, "D", "vaneira", 0, "D Bm G A");

        assertTrue(avaliador.avaliar(atual, mesmoRitmoTomDistante).pontos()
                > avaliador.avaliar(atual, outroRitmoTomVizinho).pontos());
    }

    @Test
    void andamentoDesconhecidoNaoDaPonto() {
        Musica atual = musica(1, "G", "", 0, "G C D G");
        Musica candidata = musica(2, "A", "", 0, "A F#m D E");

        assertEquals(0, avaliador.avaliar(atual, candidata).pontos());
    }

    @Test
    void repertorioComecaNaAberturaESegueAMelhorEmenda() {
        Musica abertura = musica(1, "G", "", 0, "G D Em C");
        Musica distante = musica(2, "F#", "", 0, "F# B C# F#");
        Musica mesmoTom = musica(3, "G", "", 0, "G C D G");
        Musica gemea = musica(4, "G", "", 0, "G D Em C");

        List<SugestorDeRepertorio.Passo> repertorio =
                sugestor.sugerir(abertura, List.of(abertura, distante, mesmoTom, gemea), 4);

        assertEquals(List.of(1L, 4L, 3L, 2L), repertorio.stream().map(passo -> passo.musica().id()).toList());
    }

    @Test
    void repertorioNaoRepeteMusicaEParaQuandoOAcervoAcaba() {
        Musica abertura = musica(1, "G", "", 0, "G D Em C");
        Musica outra = musica(2, "D", "", 0, "D G A D");

        List<SugestorDeRepertorio.Passo> repertorio = sugestor.sugerir(abertura, List.of(abertura, outra), 10);

        assertEquals(2, repertorio.size());
    }

    @Test
    void repertorioComZeroMusicasAvisaOErro() {
        Musica abertura = musica(1, "G", "", 0, "G D Em C");

        assertThrows(IllegalArgumentException.class, () -> sugestor.sugerir(abertura, List.of(abertura), 0));
    }
}
