package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ApiDoRepertorioTest {

    private static final int LIMITE = 100;

    /** Sem banco de dados: o mesmo repositório em memória da versão de demonstração. */
    private final ApiDoRepertorio api = new ApiDoRepertorio(new MusicaRepositoryEmMemoria(List.of(), LIMITE));

    private String cadastrar(String titulo, String cifra) {
        return api.cadastrar(Map.of("titulo", titulo, "cifra", cifra));
    }

    @Test
    void jsonProtegeAspasEQuebrasDeLinha() {
        assertEquals("\"diz \\\"oi\\\"\\ne tchau\"", Json.texto("diz \"oi\"\ne tchau"));
    }

    @Test
    void analisarDevolveTomSequenciaEGraus() {
        String resposta = api.analisar("G D Em C\nlinha de letra inventada\nG D Em C");

        assertEquals("{\"tom\":\"G\",\"progressao\":\"G D Em C\",\"graus\":[\"I\",\"V\",\"vi\",\"IV\"],"
                + "\"titulo\":\"\",\"artista\":\"\",\"tomVeioDaPagina\":false}", resposta);
    }

    @Test
    void cadastrarPaginaColadaPreencheTituloArtistaETomSozinho() {
        String pagina = "Canção de Teste\nDupla Inventada\nTom: Em\nEm  C  G  D\nlinha de letra inventada\n";

        String resposta = api.cadastrar(Map.of("cifra", pagina));

        assertTrue(resposta.contains("\"titulo\":\"Canção de Teste\""));
        assertTrue(resposta.contains("\"artista\":\"Dupla Inventada\""));
        assertTrue(resposta.contains("\"tom\":\"Em\""));
    }

    @Test
    void cadastrarSemTomInformadoUsaOTomDetectado() {
        String resposta = cadastrar("Música Teste", "D A Bm G");

        assertTrue(resposta.contains("\"id\":1"));
        assertTrue(resposta.contains("\"tom\":\"D\""));
    }

    @Test
    void cadastrarRespeitaOTomCorrigidoPeloMusico() {
        String resposta = api.cadastrar(Map.of("titulo", "Música Teste", "cifra", "Em C G D", "tom", "G"));

        assertTrue(resposta.contains("\"tom\":\"G\""));
    }

    @Test
    void cadastrarCifraSemAcordesAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> cadastrar("Música Teste", "só letra, nenhum acorde"));
    }

    @Test
    void cadastrarComAndamentoQueNaoEhNumeroAvisaOErro() {
        Map<String, String> campos = Map.of("titulo", "Música Teste", "cifra", "G C D", "bpm", "rápido");

        assertThrows(IllegalArgumentException.class, () -> api.cadastrar(campos));
    }

    @Test
    void repertorioComecaNaAberturaETrazOsMotivos() {
        cadastrar("Abertura", "G D Em C");
        cadastrar("Distante", "F# B C# F#");
        cadastrar("Gêmea", "G D Em C");

        String resposta = api.repertorio(1, 3);

        assertTrue(resposta.indexOf("Abertura") < resposta.indexOf("Gêmea"));
        assertTrue(resposta.indexOf("Gêmea") < resposta.indexOf("Distante"));
        assertTrue(resposta.contains("mesmo tom (G)"));
    }

    @Test
    void repertorioDeMusicaQueNaoExisteAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> api.repertorio(99, 3));
    }

    @Test
    void emendasNaoIncluemAPropriaMusica() {
        cadastrar("Primeira", "G D Em C");
        cadastrar("Segunda", "G C D G");

        String resposta = api.emendas(1);

        assertTrue(resposta.contains("Segunda"));
        assertTrue(!resposta.contains("Primeira"));
    }

    @Test
    void colarCifraDeMusicaQueJaExisteAtualizaEmVezDeDuplicar() {
        MusicaRepositoryEmMemoria repositorio = new MusicaRepositoryEmMemoria(
                List.of(new Musica(0, "Pra Não Pensar em Você", "", Tom.ler("A").orElseThrow(), "", 0, List.of())), 10);
        ApiDoRepertorio apiComAcervo = new ApiDoRepertorio(repositorio);
        String pagina = "Pra Nao Pensar Em Voce\nDupla Inventada\nTom: G\nG  D  Em  C\nlinha de letra inventada\n";

        String resposta = apiComAcervo.cadastrar(Map.of("cifra", pagina));

        assertEquals(1, repositorio.listar().size());
        assertTrue(resposta.contains("\"atualizada\":true"));
        assertTrue(resposta.contains("\"tom\":\"A\""), "continua no tom do show");
        assertTrue(resposta.contains("\"progressao\":\"A E F#m D\""), "acordes levados de G para A");
        assertTrue(resposta.contains("\"artista\":\"Dupla Inventada\""));
    }

    @Test
    void atualizarMantemORitmoQuandoNaoVemPreenchido() {
        MusicaRepositoryEmMemoria repositorio = new MusicaRepositoryEmMemoria(
                List.of(new Musica(0, "Boate Azul", "", Tom.ler("Am").orElseThrow(), "modão", 80, List.of())), 10);

        new ApiDoRepertorio(repositorio).cadastrar(Map.of("titulo", "boate azul", "cifra", "Am Dm E Am"));

        Musica atualizada = repositorio.buscarPorId(1).orElseThrow();
        assertEquals("modão", atualizada.ritmo());
        assertEquals(80, atualizada.bpm());
        assertEquals("Am Dm E Am", atualizada.textoDaProgressao());
    }

    @Test
    void cadastrarMusicaNovaRespondeQueNaoFoiAtualizacao() {
        assertTrue(cadastrar("Inédita", "G D Em C").contains("\"atualizada\":false"));
    }

    @Test
    void excluirMusicaQueNaoExisteAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> api.excluir(42));
    }
}
