package br.com.repertorio;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/** Tira os acordes de uma cifra colada. A letra é descartada e nunca é guardada. */
public final class LeitorDeCifra {

    private static final Pattern ESPACOS_ESPECIAIS = Pattern.compile("[\\t\\u00A0\\u2000-\\u200B\\u202F\\u3000]");
    /** Marcadores como [Intro] ou [Refrão] no começo de uma linha de acordes. */
    private static final Pattern MARCADOR_DE_PARTE = Pattern.compile("\\[[^\\]]*\\]");

    private LeitorDeCifra() {
    }

    /** Só conta a linha em que todas as palavras são acordes; linha de letra fica de fora. */
    public static List<Acorde> extrairAcordes(String cifra) {
        List<Acorde> acordes = new ArrayList<>();
        for (String linha : normalizarEspacos(cifra).split("\\R")) {
            acordes.addAll(acordesDaLinha(linha));
        }
        return List.copyOf(acordes);
    }

    /** Texto copiado de site costuma trazer espaços especiais e tabulações no lugar do espaço comum. */
    static String normalizarEspacos(String texto) {
        return ESPACOS_ESPECIAIS.matcher(texto).replaceAll(" ");
    }

    private static List<Acorde> acordesDaLinha(String linha) {
        String limpa = MARCADOR_DE_PARTE.matcher(linha).replaceAll(" ").replace("|", " ").strip();
        if (limpa.isEmpty()) {
            return List.of();
        }
        List<Acorde> acordes = new ArrayList<>();
        for (String palavra : limpa.split("\\s+")) {
            Optional<Acorde> acorde = Acorde.ler(palavra);
            if (acorde.isEmpty()) {
                return List.of();
            }
            acordes.add(acorde.get());
        }
        return acordes;
    }
}
