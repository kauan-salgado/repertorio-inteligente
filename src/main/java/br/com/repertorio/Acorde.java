package br.com.repertorio;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Um acorde reduzido ao que importa para comparar músicas: a nota fundamental
 * (0 = Dó ... 11 = Si) e se é menor. Sétimas, nonas e baixos invertidos são ignorados.
 */
public record Acorde(int fundamental, boolean menor) {

    static final int NOTAS_NA_OITAVA = 12;
    private static final String[] NOMES = {"C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"};
    private static final String NOTAS_NATURAIS = "C.D.EF.G.A.B";
    private static final Pattern FORMATO = Pattern.compile("^([A-G])([#b]?)(.*)$");
    private static final Pattern SUFIXO_VALIDO =
            Pattern.compile("^(?:maj|min|dim|aug|sus|add|[mM]|[0-9]|[()+°º#b,-]|/[A-G][#b]?)*$");

    public Acorde {
        if (fundamental < 0 || fundamental >= NOTAS_NA_OITAVA) {
            throw new IllegalArgumentException("Nota fora da oitava: " + fundamental);
        }
    }

    /** Lê textos como "G", "Am7", "C#m7(b5)", "D/F#" ou "Bb7M". Vazio se não for acorde. */
    public static Optional<Acorde> ler(String texto) {
        if (texto == null) {
            return Optional.empty();
        }
        Matcher partes = FORMATO.matcher(texto.strip());
        if (!partes.matches() || !SUFIXO_VALIDO.matcher(partes.group(3)).matches()) {
            return Optional.empty();
        }
        int nota = NOTAS_NATURAIS.indexOf(partes.group(1)) + alteracao(partes.group(2));
        return Optional.of(new Acorde(Math.floorMod(nota, NOTAS_NA_OITAVA), ehMenor(partes.group(3))));
    }

    public String nome() {
        return NOMES[fundamental] + (menor ? "m" : "");
    }

    private static int alteracao(String acidente) {
        return switch (acidente) {
            case "#" -> 1;
            case "b" -> -1;
            default -> 0;
        };
    }

    private static boolean ehMenor(String sufixo) {
        return sufixo.startsWith("m") && !sufixo.startsWith("maj");
    }
}
