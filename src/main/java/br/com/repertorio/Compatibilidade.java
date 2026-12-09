package br.com.repertorio;

import java.util.List;

/** O quanto uma música emenda bem na anterior, com os motivos em texto para o cantor. */
public record Compatibilidade(int pontos, List<String> motivos) {

    public Compatibilidade {
        motivos = List.copyOf(motivos);
    }

    public static Compatibilidade abertura() {
        return new Compatibilidade(0, List.of("abre o repertório"));
    }
}
