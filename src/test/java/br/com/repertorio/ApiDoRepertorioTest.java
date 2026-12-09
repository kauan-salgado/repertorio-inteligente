package br.com.repertorio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ApiDoRepertorioTest {

    /** Guarda as músicas na memória, para testar sem banco de dados. */
    private static final class RepositorioEmMemoria implements MusicaRepository {

        private final List<Musica> guardadas = new ArrayList<>();
        private long proximoId = 1;

        @Override
        public Musica salvar(Musica musica) {
            Musica salva = musica.comId(proximoId++);
            guardadas.add(salva);
            return salva;
        }

        @Override
        public List<Musica> listar() {
            return List.copyOf(guardadas);
        }

        @Override
        public Optional<Musica> buscarPorId(long id) {
            return guardadas.stream().filter(musica -> musica.id() == id).findFirst();
        }

        @Override
        public boolean excluir(long id) {
            return guardadas.removeIf(musica -> musica.id() == id);
        }
    }

    private final ApiDoRepertorio api = new ApiDoRepertorio(new RepositorioEmMemoria());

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
    void excluirMusicaQueNaoExisteAvisaOErro() {
        assertThrows(IllegalArgumentException.class, () -> api.excluir(42));
    }
}
