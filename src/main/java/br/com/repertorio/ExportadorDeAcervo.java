package br.com.repertorio;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Escreve o acervo como script SQL, no mesmo formato de banco/*.sql.
 * Serve para levar as cifras coladas no MySQL do computador para a versão online.
 */
public final class ExportadorDeAcervo {

    private static final String CABECALHO = """
            -- Repertório real usado como base: show de sertanejo.
            -- Gerado pelo programa (modo "exportar") a partir do acervo do MySQL local.
            -- Música sem sequência de acordes ainda não teve a cifra colada no programa.
            SET NAMES utf8mb4;
            USE repertorio;

            INSERT INTO musicas (titulo, artista, tom, ritmo, bpm, progressao) VALUES
            """;

    private ExportadorDeAcervo() {
    }

    public static String emSql(List<Musica> musicas) {
        if (musicas.isEmpty()) {
            throw new IllegalArgumentException("O acervo está vazio: não há o que exportar.");
        }
        return musicas.stream()
                .map(ExportadorDeAcervo::linha)
                .collect(Collectors.joining(",\n", CABECALHO, ";\n"));
    }

    /** Grava o script e devolve o caminho completo do arquivo. */
    public static Path salvar(List<Musica> musicas, Path arquivo) throws IOException {
        Files.writeString(arquivo, emSql(musicas), StandardCharsets.UTF_8);
        return arquivo.toAbsolutePath();
    }

    private static String linha(Musica musica) {
        return "    (" + String.join(", ",
                texto(musica.titulo()),
                texto(musica.artista()),
                texto(musica.tom().nome()),
                texto(musica.ritmo()),
                String.valueOf(musica.bpm()),
                texto(musica.textoDaProgressao())) + ")";
    }

    /** Texto entre aspas simples; uma aspa dentro do texto vira duas (''), como manda o SQL. */
    private static String texto(String valor) {
        return "'" + valor.replace("'", "''") + "'";
    }
}
