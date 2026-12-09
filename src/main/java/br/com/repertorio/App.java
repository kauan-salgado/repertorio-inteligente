package br.com.repertorio;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

/** Abre o Repertório Inteligente: como site (padrão) ou como menu de terminal ("terminal"). */
public final class App {

    private static final String URL_PADRAO = "jdbc:mysql://localhost:3307/repertorio";
    private static final String USUARIO_PADRAO = "repertorio";
    private static final String PORTA_PADRAO = "8090";
    private static final String MODO_TERMINAL = "terminal";
    private static final String MODO_MYSQL = "mysql";
    private static final String MODO_DEMONSTRACAO = "demo";
    /** Só o repertório real: as músicas inventadas de exemplo ganhariam sempre, por terem acordes cadastrados. */
    private static final List<String> SCRIPTS_DE_DEMONSTRACAO = List.of("/banco/repertorio-show-sertanejo.sql");
    private static final int LIMITE_DA_DEMONSTRACAO = 500;
    private static final String ARQUIVO_DA_FOLHA = "folha-do-show.txt";
    private static final String MODO_EXPORTAR = "exportar";
    private static final String ARQUIVO_DO_ACERVO = "banco/repertorio-show-sertanejo.sql";
    private static final String FIM_DA_CIFRA = ".";
    private static final int SUGESTOES_DE_EMENDA = 5;

    private final Scanner teclado;
    private final MusicaRepository musicas;
    private final AvaliadorDeCompatibilidade avaliador = new AvaliadorDeCompatibilidade();
    private final SugestorDeRepertorio sugestor = new SugestorDeRepertorio(avaliador);
    private List<SugestorDeRepertorio.Passo> ultimoRepertorio = List.of();

    App(Scanner teclado, MusicaRepository musicas) {
        this.teclado = teclado;
        this.musicas = musicas;
    }

    public static void main(String[] args) {
        Optional<MusicaRepository> escolhido = variavel("REPERTORIO_MODO", MODO_MYSQL).equals(MODO_DEMONSTRACAO)
                ? Optional.of(repositorioDeDemonstracao())
                : repositorioMySql();
        if (escolhido.isEmpty()) {
            System.out.println("Defina a variável REPERTORIO_DB_SENHA antes de abrir o programa (veja o README).");
            return;
        }
        MusicaRepository repositorio = escolhido.get();
        if (args.length > 0 && args[0].equals(MODO_EXPORTAR)) {
            exportar(repositorio);
            return;
        }
        boolean pediuTerminal = args.length > 0 && args[0].equals(MODO_TERMINAL);
        if (pediuTerminal) {
            try (Scanner teclado = new Scanner(System.in)) {
                new App(teclado, repositorio).executar();
            }
            return;
        }
        abrirSite(repositorio);
    }

    /** Leva o acervo do MySQL, com as cifras coladas, para o script que a versão online carrega. */
    private static void exportar(MusicaRepository repositorio) {
        try {
            List<Musica> acervo = repositorio.listar();
            Path salvo = ExportadorDeAcervo.salvar(acervo, Path.of(ARQUIVO_DO_ACERVO));
            long comAcordes = acervo.stream().filter(musica -> !musica.progressao().isEmpty()).count();
            System.out.println(acervo.size() + " músicas exportadas (" + comAcordes + " com acordes) para " + salvo);
        } catch (IOException erro) {
            System.out.println("Não foi possível gravar " + ARQUIVO_DO_ACERVO + ": " + erro.getMessage());
        }
    }

    private static Optional<MusicaRepository> repositorioMySql() {
        String senha = System.getenv("REPERTORIO_DB_SENHA");
        if (senha == null || senha.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(new MusicaRepositoryMySql(
                variavel("REPERTORIO_DB_URL", URL_PADRAO), variavel("REPERTORIO_DB_USUARIO", USUARIO_PADRAO), senha));
    }

    /** Versão hospedada: sem MySQL, carrega na memória as mesmas músicas dos scripts do banco. */
    private static MusicaRepository repositorioDeDemonstracao() {
        List<Musica> iniciais = new ArrayList<>();
        for (String script : SCRIPTS_DE_DEMONSTRACAO) {
            iniciais.addAll(CargaDeMusicas.doRecurso(script));
        }
        System.out.println("Modo demonstração: " + iniciais.size() + " músicas na memória.");
        return new MusicaRepositoryEmMemoria(iniciais, LIMITE_DA_DEMONSTRACAO);
    }

    private static void abrirSite(MusicaRepository repositorio) {
        // Serviços de hospedagem informam a porta pela variável PORT; aí o site precisa aceitar acessos de fora.
        String portaDaHospedagem = System.getenv("PORT");
        boolean hospedado = portaDaHospedagem != null && !portaDaHospedagem.isBlank();
        int porta = Integer.parseInt(hospedado ? portaDaHospedagem : variavel("REPERTORIO_PORTA", PORTA_PADRAO));
        try {
            new ServidorWeb(new ApiDoRepertorio(repositorio), porta, hospedado).iniciar();
            System.out.println("Repertório Inteligente no ar. Abra http://localhost:" + porta + " no navegador.");
            System.out.println("Para encerrar, aperte Ctrl+C.");
        } catch (IOException erro) {
            System.out.println("Não foi possível abrir a porta " + porta + ": " + erro.getMessage());
        }
    }

    void executar() {
        boolean continuar = true;
        while (continuar) {
            mostrarMenu();
            String opcao = perguntar("Escolha uma opção");
            try {
                continuar = atender(opcao);
            } catch (IllegalArgumentException erro) {
                System.out.println("Atenção: " + erro.getMessage());
            } catch (BancoIndisponivelException erro) {
                System.out.println("Erro no banco de dados: " + erro.getMessage()
                        + " Confira se o MySQL está ligado. Detalhe: " + erro.getCause().getMessage());
            }
        }
        System.out.println("Até o próximo show!");
    }

    private void mostrarMenu() {
        System.out.println();
        System.out.println("===== REPERTÓRIO INTELIGENTE =====");
        System.out.println("1 - Cadastrar música colando a cifra");
        System.out.println("2 - Listar músicas");
        System.out.println("3 - Sugerir repertório");
        System.out.println("4 - Ver o que emenda bem com uma música");
        System.out.println("5 - Excluir música");
        System.out.println("6 - Salvar o último repertório em arquivo (" + ARQUIVO_DA_FOLHA + ")");
        System.out.println("0 - Sair");
    }

    private boolean atender(String opcao) {
        switch (opcao) {
            case "1" -> cadastrar();
            case "2" -> listar();
            case "3" -> sugerirRepertorio();
            case "4" -> mostrarEmendas();
            case "5" -> excluir();
            case "6" -> salvarFolha();
            case "0" -> {
                return false;
            }
            default -> System.out.println("Opção inválida.");
        }
        return true;
    }

    private void cadastrar() {
        String titulo = perguntar("Título");
        String artista = perguntar("Artista");
        List<Acorde> acordes = LeitorDeCifra.extrairAcordes(lerCifra());
        if (acordes.isEmpty()) {
            throw new IllegalArgumentException("Não encontrei acordes na cifra. Nada foi salvo.");
        }
        Tom tom = confirmarTom(Harmonia.detectarTom(acordes));
        List<Acorde> trecho = Harmonia.trechoPrincipal(acordes);
        String ritmo = perguntar("Ritmo (xote, vaneira, modão...; Enter para pular)");
        int bpm = perguntarNumero("Andamento em bpm (Enter se não souber)", 0);
        Musica salva = musicas.salvar(new Musica(0, titulo, artista, tom, ritmo, bpm, trecho));
        System.out.println("Salva com o número " + salva.id() + ". Sequência principal: "
                + salva.textoDaProgressao() + " (" + String.join(" – ", Harmonia.graus(trecho, tom)) + ")");
    }

    private String lerCifra() {
        System.out.println("Cole a cifra. Para terminar, digite um ponto (.) sozinho numa linha.");
        StringBuilder cifra = new StringBuilder();
        while (teclado.hasNextLine()) {
            String linha = teclado.nextLine();
            if (linha.strip().equals(FIM_DA_CIFRA)) {
                break;
            }
            cifra.append(linha).append('\n');
        }
        return cifra.toString();
    }

    private Tom confirmarTom(Tom palpite) {
        String resposta = perguntar("Tom detectado: " + palpite.nome() + ". Enter para aceitar ou digite o tom certo");
        if (resposta.isEmpty()) {
            return palpite;
        }
        return Tom.ler(resposta).orElseThrow(() -> new IllegalArgumentException("Tom não reconhecido: " + resposta));
    }

    private void listar() {
        List<Musica> acervo = musicas.listar();
        if (acervo.isEmpty()) {
            System.out.println("Nenhuma música cadastrada ainda.");
            return;
        }
        for (Musica musica : acervo) {
            System.out.println(descrever(musica) + " | " + musica.textoDaProgressao());
        }
    }

    private void sugerirRepertorio() {
        Musica abertura = escolherMusica("Número da música de abertura");
        int quantidade = perguntarNumero("Quantas músicas no repertório", 10);
        List<SugestorDeRepertorio.Passo> repertorio = sugestor.sugerir(abertura, musicas.listar(), quantidade);
        ultimoRepertorio = repertorio;
        System.out.println();
        System.out.println("----- REPERTÓRIO SUGERIDO -----");
        int posicao = 1;
        for (SugestorDeRepertorio.Passo passo : repertorio) {
            System.out.println(posicao + ". " + descrever(passo.musica()));
            System.out.println("     " + textoDosMotivos(passo.compatibilidade()));
            posicao++;
        }
    }

    private void salvarFolha() {
        if (ultimoRepertorio.isEmpty()) {
            System.out.println("Peça uma sugestão de repertório (opção 3) antes de salvar.");
            return;
        }
        try {
            Path salvo = FolhaDoShow.salvar(ultimoRepertorio, Path.of(ARQUIVO_DA_FOLHA));
            System.out.println("Folha do show salva em " + salvo);
        } catch (IOException erro) {
            System.out.println("Não foi possível salvar o arquivo: " + erro.getMessage());
        }
    }

    private void mostrarEmendas() {
        Musica atual = escolherMusica("Número da música");
        List<Musica> outras = musicas.listar().stream().filter(musica -> musica.id() != atual.id()).toList();
        System.out.println("Depois de " + descrever(atual) + ", as melhores emendas são:");
        outras.stream()
                .map(musica -> new SugestorDeRepertorio.Passo(musica, avaliador.avaliar(atual, musica)))
                .sorted((a, b) -> Integer.compare(b.compatibilidade().pontos(), a.compatibilidade().pontos()))
                .limit(SUGESTOES_DE_EMENDA)
                .forEach(passo -> System.out.println("- " + descrever(passo.musica()) + ": "
                        + textoDosMotivos(passo.compatibilidade())));
    }

    private void excluir() {
        long id = perguntarNumero("Número da música a excluir", 0);
        System.out.println(musicas.excluir(id) ? "Música excluída." : "Não existe música com esse número.");
    }

    private Musica escolherMusica(String pergunta) {
        listar();
        long id = perguntarNumero(pergunta, 0);
        Optional<Musica> musica = musicas.buscarPorId(id);
        return musica.orElseThrow(() -> new IllegalArgumentException("Não existe música com o número " + id + "."));
    }

    private static String descrever(Musica musica) {
        String artista = musica.artista().isEmpty() ? "" : " - " + musica.artista();
        String ritmo = musica.ritmo().isEmpty() ? "" : ", " + musica.ritmo();
        return "[" + musica.id() + "] " + musica.titulo() + artista + " (tom " + musica.tom().nome() + ritmo + ")";
    }

    private static String textoDosMotivos(Compatibilidade compatibilidade) {
        if (compatibilidade.motivos().isEmpty()) {
            return "sem ligação harmônica forte; era a melhor opção que restava";
        }
        return String.join("; ", compatibilidade.motivos());
    }

    private String perguntar(String pergunta) {
        System.out.print(pergunta + ": ");
        return teclado.hasNextLine() ? teclado.nextLine().strip() : "0";
    }

    private int perguntarNumero(String pergunta, int padrao) {
        String resposta = perguntar(pergunta);
        if (resposta.isEmpty()) {
            return padrao;
        }
        try {
            return Integer.parseInt(resposta);
        } catch (NumberFormatException erro) {
            throw new IllegalArgumentException("Digite só números: \"" + resposta + "\" não vale.");
        }
    }

    private static String variavel(String nome, String padrao) {
        String valor = System.getenv(nome);
        return valor == null || valor.isBlank() ? padrao : valor;
    }
}
