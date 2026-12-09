package br.com.repertorio;

import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Guarda as músicas na memória do programa. Usado na versão de demonstração hospedada na internet,
 * onde não há MySQL: tudo volta ao acervo inicial quando o servidor reinicia.
 */
public final class MusicaRepositoryEmMemoria implements MusicaRepository {

    private static final Comparator<Musica> POR_TITULO = Comparator.comparing(Musica::titulo, ordemAlfabetica());

    private final Map<Long, Musica> musicas = new LinkedHashMap<>();
    private final int limite;
    private long proximoId = 1;

    /**
     * @param iniciais músicas que já começam no acervo
     * @param limite   máximo de músicas, para ninguém encher a memória do servidor
     */
    public MusicaRepositoryEmMemoria(List<Musica> iniciais, int limite) {
        this.limite = limite;
        iniciais.forEach(this::salvar);
    }

    @Override
    public synchronized Musica salvar(Musica musica) {
        if (musicas.size() >= limite) {
            throw new IllegalArgumentException("O acervo de demonstração está cheio (" + limite + " músicas).");
        }
        Musica salva = musica.comId(proximoId++);
        musicas.put(salva.id(), salva);
        return salva;
    }

    @Override
    public synchronized List<Musica> listar() {
        List<Musica> ordenadas = new ArrayList<>(musicas.values());
        ordenadas.sort(POR_TITULO);
        return List.copyOf(ordenadas);
    }

    @Override
    public synchronized Optional<Musica> buscarPorId(long id) {
        return Optional.ofNullable(musicas.get(id));
    }

    @Override
    public synchronized boolean atualizar(Musica musica) {
        if (!musicas.containsKey(musica.id())) {
            return false;
        }
        musicas.put(musica.id(), musica);
        return true;
    }

    @Override
    public synchronized boolean excluir(long id) {
        return musicas.remove(id) != null;
    }

    /** Ignora acento e maiúscula, como a ordenação do MySQL. */
    private static Collator ordemAlfabetica() {
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        collator.setStrength(Collator.PRIMARY);
        return collator;
    }
}
