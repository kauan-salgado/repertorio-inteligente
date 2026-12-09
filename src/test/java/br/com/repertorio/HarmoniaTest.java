package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class HarmoniaTest {

    private static List<Acorde> acordes(String texto) {
        return LeitorDeCifra.extrairAcordes(texto);
    }

    private static Tom tom(String nome) {
        return Tom.ler(nome).orElseThrow();
    }

    @Test
    void leAcordeComSetimaEBaixoInvertidoIgnorandoOsEnfeites() {
        assertEquals(new Acorde(9, true), Acorde.ler("Am7").orElseThrow());
        assertEquals(new Acorde(2, false), Acorde.ler("D/F#").orElseThrow());
        assertEquals(new Acorde(10, false), Acorde.ler("Bb7M").orElseThrow());
        assertEquals(new Acorde(1, true), Acorde.ler("C#m7(b5)").orElseThrow());
    }

    @Test
    void naoTrataPalavraDaLetraComoAcorde() {
        assertFalse(Acorde.ler("Amor").isPresent());
        assertFalse(Acorde.ler("Estrada").isPresent());
        assertFalse(Acorde.ler("").isPresent());
    }

    @Test
    void extraiSoAsLinhasDeAcordesDeUmaCifraComLetra() {
        String cifra = """
                G          D
                Uma linha de letra inventada
                Em    C
                E outra linha de letra
                """;

        assertEquals(acordes("G D Em C"), acordes(cifra));
    }

    @Test
    void converteAcordesEmGrausDoTom() {
        assertEquals(List.of("I", "V", "vi", "IV"), Harmonia.graus(acordes("G D Em C"), tom("G")));
    }

    @Test
    void mesmaSequenciaEmTonsDiferentesDaOsMesmosGraus() {
        List<String> emSol = Harmonia.graus(acordes("G D Em C"), tom("G"));
        List<String> emRe = Harmonia.graus(acordes("D A Bm G"), tom("D"));

        assertEquals(emSol, emRe);
    }

    @Test
    void formaCanonicaIgualaRodasDeAcordesQueComecamEmPontosDiferentes() {
        List<String> comecandoNoPrimeiro = Harmonia.graus(acordes("G D Em C"), tom("G"));
        List<String> comecandoNoSexto = Harmonia.graus(acordes("Em C G D"), tom("Em"));

        assertEquals(Harmonia.formaCanonica(comecandoNoPrimeiro), Harmonia.formaCanonica(comecandoNoSexto));
    }

    @Test
    void detectaTomMaiorPelosAcordes() {
        assertEquals(tom("G"), Harmonia.detectarTom(acordes("G C D G Em C D G")));
        assertEquals(tom("D"), Harmonia.detectarTom(acordes("D A Bm G D A G D")));
    }

    @Test
    void detectaTomMenorQuandoACifraComecaNoSextoGrau() {
        assertEquals(tom("Em"), Harmonia.detectarTom(acordes("Em C G D Em C G D")));
    }

    @Test
    void detectarTomSemAcordesAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> Harmonia.detectarTom(List.of()));
    }

    @Test
    void trechoPrincipalEhOQueMaisSeRepete() {
        List<Acorde> cifra = acordes("A E G D Em C G D Em C G D Em C");

        assertEquals(acordes("G D Em C"), Harmonia.trechoPrincipal(cifra));
    }

    @Test
    void trechoPrincipalDeCifraCurtaEhACifraSemRepeticaoSeguida() {
        assertEquals(acordes("G C D"), Harmonia.trechoPrincipal(acordes("G G C D D")));
    }

    @Test
    void tomRelativoTemDistanciaZeroETomVizinhoTemDistanciaUm() {
        assertEquals(0, tom("G").distanciaNoCirculoDeQuintas(tom("Em")));
        assertEquals(1, tom("G").distanciaNoCirculoDeQuintas(tom("D")));
        assertEquals(1, tom("G").distanciaNoCirculoDeQuintas(tom("C")));
        assertEquals(6, tom("C").distanciaNoCirculoDeQuintas(tom("F#")));
        assertTrue(tom("C").distanciaNoCirculoDeQuintas(tom("A")) > 1);
    }
}
