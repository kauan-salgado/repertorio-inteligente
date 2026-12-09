package br.com.repertorio;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/** O que a página pede ao programa. Recebe textos simples e devolve JSON. */
public final class ApiDoRepertorio {

    private static final int QUANTIDADE_MAXIMA = 100;
    private static final int SUGESTOES_DE_EMENDA = 5;
    private static final int TAMANHO_MAXIMO_DO_NOME = 150;
    private static final int TAMANHO_MAXIMO_DO_RITMO = 40;
    private static final int BPM_MAXIMO = 400;

    private final MusicaRepository musicas;
    private final AvaliadorDeCompatibilidade avaliador = new AvaliadorDeCompatibilidade();
    private final SugestorDeRepertorio sugestor = new SugestorDeRepertorio(avaliador);

    public ApiDoRepertorio(MusicaRepository musicas) {
        this.musicas = musicas;
    }

    public String listar() {
        return Json.lista(musicas.listar().stream().map(ApiDoRepertorio::musicaEmJson).toList());
    }

    /** Lê a cifra e devolve o tom detectado e a sequência principal, sem salvar nada. */
    public String analisar(String cifra) {
        LeitorDePaginaDeCifra.Pagina pagina = paginaDa(cifra);
        Tom tom = pagina.tom().orElseGet(() -> Harmonia.detectarTom(pagina.acordes()));
        List<Acorde> trecho = Harmonia.trechoPrincipal(pagina.acordes());
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("tom", Json.texto(tom.nome()));
        campos.put("progressao", Json.texto(trecho.stream().map(Acorde::nome).collect(Collectors.joining(" "))));
        campos.put("graus", Json.listaDeTextos(Harmonia.graus(trecho, tom)));
        campos.put("titulo", Json.texto(pagina.titulo()));
        campos.put("artista", Json.texto(pagina.artista()));
        campos.put("tomVeioDaPagina", String.valueOf(pagina.tom().isPresent()));
        return Json.objeto(campos);
    }

    /** Campos esperados: titulo, artista, cifra, tom (vazio = detectar), ritmo e bpm. */
    /**
     * Cadastra a música. Se já existe uma com o mesmo título (sem contar acento nem maiúscula),
     * ela é atualizada: a cifra entra no lugar e os acordes vão para o tom em que ela é tocada no show.
     */
    public String cadastrar(Map<String, String> campos) {
        LeitorDePaginaDeCifra.Pagina pagina = paginaDa(campos.getOrDefault("cifra", ""));
        String titulo = limitado(informadoOu(campos.get("titulo"), pagina.titulo()), TAMANHO_MAXIMO_DO_NOME, "título");
        String artista = limitado(informadoOu(campos.get("artista"), pagina.artista()), TAMANHO_MAXIMO_DO_NOME, "artista");
        String ritmo = limitado(campos.getOrDefault("ritmo", ""), TAMANHO_MAXIMO_DO_RITMO, "ritmo");
        String tomDigitado = campos.getOrDefault("tom", "");
        int bpm = lerBpm(campos.getOrDefault("bpm", ""));
        Optional<Musica> existente = mesmoTitulo(titulo);
        if (existente.isPresent()) {
            return atualizarCom(existente.get(), pagina, artista, ritmo, tomDigitado, bpm);
        }
        Tom tom = tomInformadoOuDetectado(tomDigitado, pagina);
        Musica nova = new Musica(0, titulo, artista, tom, ritmo, bpm, Harmonia.trechoPrincipal(pagina.acordes()));
        return musicaEmJson(musicas.salvar(nova), false);
    }

    /** O que não veio preenchido continua como estava; os acordes da cifra vão para o tom do show. */
    private String atualizarCom(Musica antiga, LeitorDePaginaDeCifra.Pagina pagina,
                                String artista, String ritmo, String tomDigitado, int bpm) {
        Tom tomDaCifra = pagina.tom().orElseGet(() -> Harmonia.detectarTom(pagina.acordes()));
        Tom tomDoShow = tomDigitado.isBlank() ? antiga.tom() : tomInformadoOuDetectado(tomDigitado, pagina);
        int semitons = tomDoShow.tonicaDoMaiorRelativo() - tomDaCifra.tonicaDoMaiorRelativo();
        List<Acorde> noTomDoShow = Harmonia.transpor(Harmonia.trechoPrincipal(pagina.acordes()), semitons);
        Musica atualizada = new Musica(antiga.id(), antiga.titulo(),
                artista.isBlank() ? antiga.artista() : artista,
                tomDoShow,
                ritmo.isBlank() ? antiga.ritmo() : ritmo,
                bpm == 0 ? antiga.bpm() : bpm,
                noTomDoShow);
        musicas.atualizar(atualizada);
        return musicaEmJson(atualizada, true);
    }

    private Optional<Musica> mesmoTitulo(String titulo) {
        String procurado = semAcentoNemMaiuscula(titulo);
        return musicas.listar().stream()
                .filter(musica -> semAcentoNemMaiuscula(musica.titulo()).equals(procurado))
                .findFirst();
    }

    private static String semAcentoNemMaiuscula(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .strip();
    }

    public String excluir(long id) {
        if (!musicas.excluir(id)) {
            throw new IllegalArgumentException("Não existe música com o número " + id + ".");
        }
        return Json.objeto(Map.of("excluida", "true"));
    }

    public String repertorio(long idDaAbertura, int quantidade) {
        return Json.lista(passos(idDaAbertura, quantidade).stream().map(ApiDoRepertorio::passoEmJson).toList());
    }

    /** O mesmo repertório, como folha de texto para baixar. */
    public String repertorioEmTexto(long idDaAbertura, int quantidade) {
        return FolhaDoShow.emTexto(passos(idDaAbertura, quantidade));
    }

    private List<SugestorDeRepertorio.Passo> passos(long idDaAbertura, int quantidade) {
        if (quantidade < 1 || quantidade > QUANTIDADE_MAXIMA) {
            throw new IllegalArgumentException("A quantidade vai de 1 a " + QUANTIDADE_MAXIMA + " músicas.");
        }
        return sugestor.sugerir(buscar(idDaAbertura), musicas.listar(), quantidade);
    }

    /** As músicas que melhor emendam depois da música informada. */
    public String emendas(long id) {
        Musica atual = buscar(id);
        List<String> melhores = musicas.listar().stream()
                .filter(musica -> musica.id() != atual.id())
                .map(musica -> new SugestorDeRepertorio.Passo(musica, avaliador.avaliar(atual, musica)))
                .sorted(Comparator.comparingInt(
                        (SugestorDeRepertorio.Passo passo) -> passo.compatibilidade().pontos()).reversed())
                .limit(SUGESTOES_DE_EMENDA)
                .map(ApiDoRepertorio::passoEmJson)
                .toList();
        return Json.lista(melhores);
    }

    private Musica buscar(long id) {
        return musicas.buscarPorId(id)
                .orElseThrow(() -> new IllegalArgumentException("Não existe música com o número " + id + "."));
    }

    private static LeitorDePaginaDeCifra.Pagina paginaDa(String cifra) {
        LeitorDePaginaDeCifra.Pagina pagina = LeitorDePaginaDeCifra.ler(cifra);
        if (pagina.acordes().isEmpty()) {
            throw new IllegalArgumentException(
                    "Não encontrei acordes na cifra. As linhas de acordes precisam ter só acordes.");
        }
        return pagina;
    }

    private static String informadoOu(String informado, String daPagina) {
        return informado == null || informado.isBlank() ? daPagina : informado;
    }

    /** Vale primeiro o tom digitado, depois o que a página informa e, por último, o palpite pelos acordes. */
    private static Tom tomInformadoOuDetectado(String informado, LeitorDePaginaDeCifra.Pagina pagina) {
        if (informado.isBlank()) {
            return pagina.tom().orElseGet(() -> Harmonia.detectarTom(pagina.acordes()));
        }
        return Tom.ler(informado)
                .orElseThrow(() -> new IllegalArgumentException("Tom não reconhecido: " + informado.strip()));
    }

    private static int lerBpm(String texto) {
        if (texto.isBlank()) {
            return 0;
        }
        try {
            int bpm = Integer.parseInt(texto.strip());
            if (bpm < 0 || bpm > BPM_MAXIMO) {
                throw new IllegalArgumentException("O andamento vai de 0 a " + BPM_MAXIMO + " bpm.");
            }
            return bpm;
        } catch (NumberFormatException erro) {
            throw new IllegalArgumentException("O andamento precisa ser um número.");
        }
    }

    private static String limitado(String texto, int tamanhoMaximo, String nomeDoCampo) {
        if (texto.strip().length() > tamanhoMaximo) {
            throw new IllegalArgumentException(
                    "O campo " + nomeDoCampo + " aceita até " + tamanhoMaximo + " letras.");
        }
        return texto.strip();
    }

    /** Resposta do cadastro: a música e se ela já existia (e foi atualizada). */
    private static String musicaEmJson(Musica musica, boolean atualizada) {
        String json = musicaEmJson(musica);
        return json.substring(0, json.length() - 1) + ",\"atualizada\":" + atualizada + "}";
    }

    private static String musicaEmJson(Musica musica) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("id", String.valueOf(musica.id()));
        campos.put("titulo", Json.texto(musica.titulo()));
        campos.put("artista", Json.texto(musica.artista()));
        campos.put("tom", Json.texto(musica.tom().nome()));
        campos.put("ritmo", Json.texto(musica.ritmo()));
        campos.put("bpm", String.valueOf(musica.bpm()));
        campos.put("progressao", Json.texto(musica.textoDaProgressao()));
        campos.put("graus", Json.listaDeTextos(Harmonia.graus(musica.progressao(), musica.tom())));
        return Json.objeto(campos);
    }

    private static String passoEmJson(SugestorDeRepertorio.Passo passo) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("musica", musicaEmJson(passo.musica()));
        campos.put("pontos", String.valueOf(passo.compatibilidade().pontos()));
        campos.put("motivos", Json.listaDeTextos(passo.compatibilidade().motivos()));
        return Json.objeto(campos);
    }
}
