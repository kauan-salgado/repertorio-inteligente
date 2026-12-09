package br.com.repertorio;

import java.util.ArrayList;
import java.util.List;

/** Dá nota para a emenda entre duas músicas. Quanto mais pontos, melhor a passagem. */
public final class AvaliadorDeCompatibilidade {

    static final int PONTOS_MESMA_SEQUENCIA = 50;
    static final int PONTOS_MESMO_TOM = 35;
    static final int PONTOS_TOM_RELATIVO = 30;
    static final int PONTOS_TOM_VIZINHO = 15;
    /** Em baile, trocar de ritmo quebra a pista mais do que ir para um tom vizinho. */
    static final int PONTOS_MESMO_RITMO = 30;
    static final int PONTOS_ANDAMENTO_PARECIDO = 10;
    static final int DIFERENCA_MAXIMA_DE_BPM = 10;

    public Compatibilidade avaliar(Musica atual, Musica candidata) {
        List<String> motivos = new ArrayList<>();
        int pontos = pontosDaSequencia(atual, candidata, motivos)
                + pontosDoTom(atual, candidata, motivos)
                + pontosDoRitmo(atual, candidata, motivos)
                + pontosDoAndamento(atual, candidata, motivos);
        return new Compatibilidade(pontos, motivos);
    }

    private int pontosDaSequencia(Musica atual, Musica candidata, List<String> motivos) {
        if (!temMesmaSequencia(atual, candidata)) {
            return 0;
        }
        motivos.add("mesma sequência de acordes (" + String.join(" – ", Harmonia.graus(candidata.progressao(), candidata.tom())) + ")");
        boolean tomDistante = atual.tom().distanciaNoCirculoDeQuintas(candidata.tom()) > 1;
        if (tomDistante) {
            motivos.add("transpondo de " + candidata.tom().nome() + " para " + atual.tom().nome()
                    + " os acordes ficam iguais");
        }
        return PONTOS_MESMA_SEQUENCIA;
    }

    private int pontosDoTom(Musica atual, Musica candidata, List<String> motivos) {
        String tons = atual.tom().nome() + " e " + candidata.tom().nome();
        int distancia = atual.tom().distanciaNoCirculoDeQuintas(candidata.tom());
        if (atual.tom().equals(candidata.tom())) {
            motivos.add("mesmo tom (" + atual.tom().nome() + ")");
            return PONTOS_MESMO_TOM;
        }
        if (distancia == 0) {
            motivos.add("tom relativo (" + tons + ")");
            return PONTOS_TOM_RELATIVO;
        }
        if (distancia == 1) {
            motivos.add("tom vizinho (" + tons + ")");
            return PONTOS_TOM_VIZINHO;
        }
        return 0;
    }

    private int pontosDoRitmo(Musica atual, Musica candidata, List<String> motivos) {
        boolean mesmoRitmo = !atual.ritmo().isEmpty() && atual.ritmo().equalsIgnoreCase(candidata.ritmo());
        if (!mesmoRitmo) {
            return 0;
        }
        motivos.add("mesmo ritmo (" + candidata.ritmo() + ")");
        return PONTOS_MESMO_RITMO;
    }

    private int pontosDoAndamento(Musica atual, Musica candidata, List<String> motivos) {
        boolean andamentoConhecido = atual.bpm() > 0 && candidata.bpm() > 0;
        if (!andamentoConhecido || Math.abs(atual.bpm() - candidata.bpm()) > DIFERENCA_MAXIMA_DE_BPM) {
            return 0;
        }
        motivos.add("andamento parecido (" + atual.bpm() + " e " + candidata.bpm() + " bpm)");
        return PONTOS_ANDAMENTO_PARECIDO;
    }

    private boolean temMesmaSequencia(Musica atual, Musica candidata) {
        boolean ambasTemAcordes = !atual.progressao().isEmpty() && !candidata.progressao().isEmpty();
        return ambasTemAcordes && atual.grausCanonicos().equals(candidata.grausCanonicos());
    }
}
