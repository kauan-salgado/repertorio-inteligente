package br.com.repertorio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Escreve o repertório sugerido como uma folha de texto, para imprimir ou colar no palco. */
public final class FolhaDoShow {

    private static final String TITULO = "FOLHA DO SHOW - Repertório Inteligente";
    private static final String SEM_LIGACAO = "sem ligação harmônica forte; era a melhor opção que restava";

    private FolhaDoShow() {
    }

    public static String emTexto(List<SugestorDeRepertorio.Passo> passos) {
        StringBuilder folha = new StringBuilder(TITULO).append('\n')
                .append("=".repeat(TITULO.length())).append("\n\n");
        int posicao = 1;
        for (SugestorDeRepertorio.Passo passo : passos) {
            Musica musica = passo.musica();
            String artista = musica.artista().isEmpty() ? "" : " - " + musica.artista();
            folha.append(String.format("%02d. %s%s (tom %s)%n", posicao, musica.titulo(), artista, musica.tom().nome()));
            List<String> motivos = passo.compatibilidade().motivos();
            folha.append("    ").append(motivos.isEmpty() ? SEM_LIGACAO : String.join("; ", motivos)).append("\n\n");
            posicao++;
        }
        return folha.toString();
    }

    /** Grava a folha num arquivo .txt e devolve o caminho completo dele. */
    public static Path salvar(List<SugestorDeRepertorio.Passo> passos, Path arquivo) throws IOException {
        Files.writeString(arquivo, emTexto(passos), StandardCharsets.UTF_8);
        return arquivo.toAbsolutePath();
    }
}
