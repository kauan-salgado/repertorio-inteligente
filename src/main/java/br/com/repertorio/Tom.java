package br.com.repertorio;

import java.util.Optional;

/** O tom de uma música: a tônica (0 = Dó ... 11 = Si) e se é menor. */
public record Tom(int tonica, boolean menor) {

    private static final int TERCA_MENOR = 3;
    private static final int QUINTA_JUSTA = 7;

    /** Lê textos como "G", "Em" ou "Bb". Vazio se não for um tom. */
    public static Optional<Tom> ler(String texto) {
        return Acorde.ler(texto).map(acorde -> new Tom(acorde.fundamental(), acorde.menor()));
    }

    public String nome() {
        return new Acorde(tonica, menor).nome();
    }

    /** Tônica do tom maior que usa as mesmas notas (Em devolve Sol; G devolve Sol). */
    public int tonicaDoMaiorRelativo() {
        return menor ? Math.floorMod(tonica + TERCA_MENOR, Acorde.NOTAS_NA_OITAVA) : tonica;
    }

    /** Passos no círculo de quintas: 0 = mesmas notas, 1 = tom vizinho, até 6. */
    public int distanciaNoCirculoDeQuintas(Tom outro) {
        int diferenca = Math.abs(posicaoNoCirculo() - outro.posicaoNoCirculo());
        return Math.min(diferenca, Acorde.NOTAS_NA_OITAVA - diferenca);
    }

    private int posicaoNoCirculo() {
        return Math.floorMod(tonicaDoMaiorRelativo() * QUINTA_JUSTA, Acorde.NOTAS_NA_OITAVA);
    }
}
