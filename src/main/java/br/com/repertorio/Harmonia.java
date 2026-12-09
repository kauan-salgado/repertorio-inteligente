package br.com.repertorio;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Regras de harmonia usadas para comparar músicas. */
public final class Harmonia {

    static final int TAMANHO_DO_TRECHO = 4;
    private static final String[] GRAUS = {"I", "bII", "II", "bIII", "III", "IV", "#IV", "V", "bVI", "VI", "bVII", "VII"};
    private static final Set<Integer> GRAUS_MAIORES_DO_TOM = Set.of(0, 5, 7);
    private static final Set<Integer> GRAUS_MENORES_DO_TOM = Set.of(2, 4, 9);
    private static final int SEXTO_GRAU = 9;
    private static final int PESO_DO_PRIMEIRO_ACORDE = 2;
    private static final int PESO_DO_ULTIMO_ACORDE = 1;

    private Harmonia() {
    }

    /** Sobe (ou desce, se negativo) todos os acordes o mesmo número de semitons. */
    public static List<Acorde> transpor(List<Acorde> acordes, int semitons) {
        return acordes.stream()
                .map(acorde -> new Acorde(
                        Math.floorMod(acorde.fundamental() + semitons, Acorde.NOTAS_NA_OITAVA), acorde.menor()))
                .toList();
    }

    /**
     * Converte os acordes em graus do tom (G D Em C em Sol vira I, V, vi, IV).
     * Tom menor usa o maior relativo, para Em e G darem os mesmos graus.
     */
    public static List<String> graus(List<Acorde> acordes, Tom tom) {
        return acordes.stream().map(acorde -> grau(acorde, tom.tonicaDoMaiorRelativo())).toList();
    }

    /** Menor rotação da sequência: "vi IV I V" e "I V vi IV" são a mesma roda de acordes. */
    public static List<String> formaCanonica(List<String> graus) {
        List<String> melhor = graus;
        for (int inicio = 1; inicio < graus.size(); inicio++) {
            List<String> rotacao = new ArrayList<>(graus.subList(inicio, graus.size()));
            rotacao.addAll(graus.subList(0, inicio));
            if (String.join(" ", rotacao).compareTo(String.join(" ", melhor)) < 0) {
                melhor = rotacao;
            }
        }
        return List.copyOf(melhor);
    }

    /** Trecho de quatro acordes que mais se repete na cifra; a cifra inteira se for curta. */
    public static List<Acorde> trechoPrincipal(List<Acorde> acordes) {
        List<Acorde> semRepetidos = semRepeticaoSeguida(acordes);
        if (semRepetidos.size() <= TAMANHO_DO_TRECHO) {
            return semRepetidos;
        }
        Map<List<Acorde>, Integer> contagem = new LinkedHashMap<>();
        for (int inicio = 0; inicio + TAMANHO_DO_TRECHO <= semRepetidos.size(); inicio++) {
            contagem.merge(List.copyOf(semRepetidos.subList(inicio, inicio + TAMANHO_DO_TRECHO)), 1, Integer::sum);
        }
        List<Acorde> maisFrequente = semRepetidos.subList(0, TAMANHO_DO_TRECHO);
        int maiorContagem = 0;
        for (Map.Entry<List<Acorde>, Integer> trecho : contagem.entrySet()) {
            if (trecho.getValue() > maiorContagem) {
                maiorContagem = trecho.getValue();
                maisFrequente = trecho.getKey();
            }
        }
        return List.copyOf(maisFrequente);
    }

    /** Escolhe o tom em que mais acordes da cifra se encaixam. É um palpite: o músico confirma. */
    public static Tom detectarTom(List<Acorde> acordes) {
        if (acordes.isEmpty()) {
            throw new IllegalArgumentException("Sem acordes não dá para detectar o tom.");
        }
        int melhorTonica = 0;
        int melhorPontuacao = -1;
        for (int tonica = 0; tonica < Acorde.NOTAS_NA_OITAVA; tonica++) {
            int pontuacao = pontuacaoDoTom(acordes, tonica);
            if (pontuacao > melhorPontuacao) {
                melhorPontuacao = pontuacao;
                melhorTonica = tonica;
            }
        }
        Acorde primeiro = acordes.get(0);
        boolean comecaNoSextoGrau = primeiro.menor() && distancia(primeiro, melhorTonica) == SEXTO_GRAU;
        return comecaNoSextoGrau ? new Tom(primeiro.fundamental(), true) : new Tom(melhorTonica, false);
    }

    private static String grau(Acorde acorde, int tonicaMaior) {
        String nome = GRAUS[distancia(acorde, tonicaMaior)];
        return acorde.menor() ? nome.toLowerCase() : nome;
    }

    private static int distancia(Acorde acorde, int tonicaMaior) {
        return Math.floorMod(acorde.fundamental() - tonicaMaior, Acorde.NOTAS_NA_OITAVA);
    }

    private static List<Acorde> semRepeticaoSeguida(List<Acorde> acordes) {
        List<Acorde> resultado = new ArrayList<>();
        for (Acorde acorde : acordes) {
            if (resultado.isEmpty() || !resultado.get(resultado.size() - 1).equals(acorde)) {
                resultado.add(acorde);
            }
        }
        return List.copyOf(resultado);
    }

    private static int pontuacaoDoTom(List<Acorde> acordes, int tonica) {
        int pontuacao = 0;
        for (Acorde acorde : acordes) {
            pontuacao += pertenceAoTom(acorde, tonica) ? 1 : 0;
        }
        if (ehRepouso(acordes.get(0), tonica)) {
            pontuacao += PESO_DO_PRIMEIRO_ACORDE;
        }
        if (ehRepouso(acordes.get(acordes.size() - 1), tonica)) {
            pontuacao += PESO_DO_ULTIMO_ACORDE;
        }
        return pontuacao;
    }

    private static boolean pertenceAoTom(Acorde acorde, int tonica) {
        Set<Integer> grausDoTipo = acorde.menor() ? GRAUS_MENORES_DO_TOM : GRAUS_MAIORES_DO_TOM;
        return grausDoTipo.contains(distancia(acorde, tonica));
    }

    /** Primeiro grau maior ou sexto grau menor: onde a música costuma começar e terminar. */
    private static boolean ehRepouso(Acorde acorde, int tonica) {
        int grau = distancia(acorde, tonica);
        return acorde.menor() ? grau == SEXTO_GRAU : grau == 0;
    }
}
