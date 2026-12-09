package br.com.repertorio;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Uma música do acervo.
 *
 * @param id         número no banco; 0 enquanto não foi salva
 * @param ritmo      xote, vaneira, modão...; vazio quando não informado
 * @param bpm        andamento; 0 quando não se sabe
 * @param progressao sequência principal de acordes, no tom em que a música é tocada
 */
public record Musica(
        long id,
        String titulo,
        String artista,
        Tom tom,
        String ritmo,
        int bpm,
        List<Acorde> progressao) {

    public Musica {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("Informe o título da música.");
        }
        if (tom == null) {
            throw new IllegalArgumentException("Informe o tom da música.");
        }
        if (bpm < 0) {
            throw new IllegalArgumentException("O andamento não pode ser negativo.");
        }
        titulo = titulo.strip();
        artista = artista == null ? "" : artista.strip();
        ritmo = ritmo == null ? "" : ritmo.strip();
        progressao = List.copyOf(progressao);
    }

    /** Sequência em graus, já girada para a forma que permite comparar duas músicas. */
    public List<String> grausCanonicos() {
        return Harmonia.formaCanonica(Harmonia.graus(progressao, tom));
    }

    public String textoDaProgressao() {
        return progressao.stream().map(Acorde::nome).collect(Collectors.joining(" "));
    }

    public Musica comId(long novoId) {
        return new Musica(novoId, titulo, artista, tom, ritmo, bpm, progressao);
    }
}
