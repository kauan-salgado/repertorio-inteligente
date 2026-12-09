package br.com.repertorio;

import java.util.List;
import java.util.Optional;

/** Onde as músicas ficam guardadas. O resto do programa não sabe que é MySQL. */
public interface MusicaRepository {

    /** Guarda a música e devolve uma cópia com o número que ela recebeu. */
    Musica salvar(Musica musica);

    List<Musica> listar();

    Optional<Musica> buscarPorId(long id);

    /** Troca os dados da música que tem o mesmo número; devolve falso se ela não existe. */
    boolean atualizar(Musica musica);

    /** Devolve verdadeiro quando a música existia e foi apagada. */
    boolean excluir(long id);
}
