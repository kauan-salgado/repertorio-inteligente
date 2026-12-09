package br.com.repertorio;

import java.util.ArrayList;
import java.util.List;

/** Monta o repertório: depois de cada música, escolhe a que melhor emenda nela. */
public final class SugestorDeRepertorio {

    /** Uma posição do repertório e por que a música foi parar ali. */
    public record Passo(Musica musica, Compatibilidade compatibilidade) {
    }

    private final AvaliadorDeCompatibilidade avaliador;

    public SugestorDeRepertorio(AvaliadorDeCompatibilidade avaliador) {
        this.avaliador = avaliador;
    }

    public List<Passo> sugerir(Musica abertura, List<Musica> acervo, int quantidade) {
        if (quantidade < 1) {
            throw new IllegalArgumentException("O repertório precisa de pelo menos uma música.");
        }
        List<Musica> disponiveis = new ArrayList<>(acervo);
        disponiveis.removeIf(musica -> musica.id() == abertura.id());
        List<Passo> repertorio = new ArrayList<>();
        repertorio.add(new Passo(abertura, Compatibilidade.abertura()));
        Musica atual = abertura;
        while (repertorio.size() < quantidade && !disponiveis.isEmpty()) {
            Passo proximo = melhorEmenda(atual, disponiveis);
            repertorio.add(proximo);
            disponiveis.remove(proximo.musica());
            atual = proximo.musica();
        }
        return List.copyOf(repertorio);
    }

    private Passo melhorEmenda(Musica atual, List<Musica> candidatas) {
        Passo melhor = null;
        for (Musica candidata : candidatas) {
            Compatibilidade compatibilidade = avaliador.avaliar(atual, candidata);
            if (melhor == null || compatibilidade.pontos() > melhor.compatibilidade().pontos()) {
                melhor = new Passo(candidata, compatibilidade);
            }
        }
        return melhor;
    }
}
