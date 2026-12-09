package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class LeitorDePaginaDeCifraTest {

    private static final String PAGINA_INVENTADA = """
            Início
            Músicas
            Entrar
            Canção de Teste
            Dupla Inventada
            Cifra: Principal (violão e guitarra)
            Tom: D
            [Intro] D  A  Bm  G

            D             A
            Uma linha de letra inventada
            Bm            G
            Outra linha de letra inventada

            Rodapé do site
            """;

    private static List<Acorde> acordes(String texto) {
        return LeitorDeCifra.extrairAcordes(texto);
    }

    @Test
    void tiraTituloArtistaTomEAcordesDaPaginaColada() {
        LeitorDePaginaDeCifra.Pagina pagina = LeitorDePaginaDeCifra.ler(PAGINA_INVENTADA);

        assertEquals("Canção de Teste", pagina.titulo());
        assertEquals("Dupla Inventada", pagina.artista());
        assertEquals(Tom.ler("D"), pagina.tom());
        assertEquals(acordes("D A Bm G D A Bm G"), pagina.acordes());
    }

    @Test
    void ignoraLinhasDoMenuQueParecemAcordeAntesDaLinhaDoTom() {
        String pagina = "A\nE\nCanção de Teste\nDupla Inventada\nTom: G\nG  C  D  G\n";

        assertEquals(acordes("G C D G"), LeitorDePaginaDeCifra.ler(pagina).acordes());
    }

    @Test
    void comCapotrasteLevaOsAcordesParaOTomReal() {
        String pagina = "Canção de Teste\nDupla Inventada\n"
                + "Tom: A (forma dos acordes no tom de G)\nCapotraste na 2ª casa\nG  D  Em  C\n";

        LeitorDePaginaDeCifra.Pagina lida = LeitorDePaginaDeCifra.ler(pagina);

        assertEquals(Tom.ler("A"), lida.tom());
        assertEquals(acordes("A E F#m D"), lida.acordes());
    }

    @Test
    void usaOLinkParaDescobrirTituloEArtista() {
        String pagina = "https://www.cifraclub.com.br/dupla-inventada/cancao-de-teste/\nTom: Em\nEm  C  G  D\n";

        LeitorDePaginaDeCifra.Pagina lida = LeitorDePaginaDeCifra.ler(pagina);

        assertEquals("Cancao De Teste", lida.titulo());
        assertEquals("Dupla Inventada", lida.artista());
        assertEquals(Tom.ler("Em"), lida.tom());
    }

    @Test
    void aceitaEspacosEspeciaisDeSiteEMarcadoresDeParte() {
        String pagina = "Canção de Teste\nDupla Inventada\n\nTom: E\n\n[Intro] E  F#  G#m7\n\n"
                + "[Primeira Parte]\n\nE    \t  F#\n  letra inventada\n";

        LeitorDePaginaDeCifra.Pagina lida = LeitorDePaginaDeCifra.ler(pagina);

        assertEquals("Canção de Teste", lida.titulo());
        assertEquals(Tom.ler("E"), lida.tom());
        assertEquals(acordes("E F# G#m E F#"), lida.acordes());
    }

    @Test
    void cifraSimplesSemCabecalhoContinuaFuncionando() {
        LeitorDePaginaDeCifra.Pagina lida = LeitorDePaginaDeCifra.ler("G  D\nletra inventada\nEm  C\n");

        assertEquals("", lida.titulo());
        assertTrue(lida.tom().isEmpty());
        assertEquals(acordes("G D Em C"), lida.acordes());
    }
}
