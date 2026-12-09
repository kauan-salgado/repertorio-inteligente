package br.com.repertorio;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Servidor da página. No computador, atende só ele mesmo (localhost);
 * hospedado na internet, atende qualquer endereço.
 */
public final class ServidorWeb {

    private static final int LIMITE_DO_CORPO_EM_BYTES = 200_000;
    private static final String TIPO_JSON = "application/json; charset=utf-8";
    private static final String PASTA_DO_BOOTSTRAP = "/META-INF/resources/webjars/bootstrap/" + versaoDoBootstrap();
    /** Endereço na página → arquivo dentro do programa. */
    private static final Map<String, String> ARQUIVOS = Map.of(
            "/", "/web/index.html",
            "/estilo.css", "/web/estilo.css",
            "/app.js", "/web/app.js",
            "/vendor/bootstrap.min.css", PASTA_DO_BOOTSTRAP + "/css/bootstrap.min.css",
            "/vendor/bootstrap.bundle.min.js", PASTA_DO_BOOTSTRAP + "/js/bootstrap.bundle.min.js");
    private static final Map<String, String> TIPOS = Map.of(
            ".html", "text/html; charset=utf-8",
            ".css", "text/css; charset=utf-8",
            ".js", "text/javascript; charset=utf-8");

    /** @param nomeParaBaixar quando preenchido, o navegador salva a resposta como arquivo com esse nome */
    private record Resposta(int status, String tipo, byte[] corpo, String nomeParaBaixar) {

        Resposta(int status, String tipo, byte[] corpo) {
            this(status, tipo, corpo, null);
        }

        static Resposta json(int status, String corpo) {
            return new Resposta(status, TIPO_JSON, corpo.getBytes(StandardCharsets.UTF_8));
        }

        static Resposta arquivoParaBaixar(String nome, String tipo, String conteudo) {
            return new Resposta(200, tipo, conteudo.getBytes(StandardCharsets.UTF_8), nome);
        }

        static Resposta erro(int status, String mensagem) {
            return json(status, Json.objeto(Map.of("erro", Json.texto(mensagem))));
        }
    }

    private final ApiDoRepertorio api;
    private final int porta;
    private final boolean aceitarAcessosDeFora;

    public ServidorWeb(ApiDoRepertorio api, int porta, boolean aceitarAcessosDeFora) {
        this.api = api;
        this.porta = porta;
        this.aceitarAcessosDeFora = aceitarAcessosDeFora;
    }

    public void iniciar() throws IOException {
        InetSocketAddress endereco = aceitarAcessosDeFora
                ? new InetSocketAddress(porta)
                : new InetSocketAddress(InetAddress.getLoopbackAddress(), porta);
        HttpServer servidor = HttpServer.create(endereco, 0);
        servidor.createContext("/", this::atender);
        servidor.start();
    }

    private void atender(HttpExchange troca) throws IOException {
        Resposta resposta;
        try {
            resposta = rotear(troca);
        } catch (IllegalArgumentException erro) {
            resposta = Resposta.erro(400, erro.getMessage());
        } catch (BancoIndisponivelException erro) {
            System.err.println("Banco indisponível: " + erro.getCause().getMessage());
            resposta = Resposta.erro(503, "Banco de dados indisponível. Confira se o MySQL está ligado.");
        } catch (RuntimeException erro) {
            System.err.println("Erro inesperado: " + erro);
            resposta = Resposta.erro(500, "Erro inesperado no programa.");
        }
        enviar(troca, resposta);
    }

    private Resposta rotear(HttpExchange troca) throws IOException {
        String metodo = troca.getRequestMethod();
        String caminho = troca.getRequestURI().getPath();
        if (metodo.equals("POST")) {
            exigirMesmaOrigem(troca);
            return rotearEnvio(caminho, lerCampos(lerCorpo(troca)));
        }
        if (!metodo.equals("GET")) {
            return Resposta.erro(405, "Método não permitido.");
        }
        Map<String, String> consulta = lerCampos(troca.getRequestURI().getRawQuery());
        return switch (caminho) {
            case "/api/musicas" -> Resposta.json(200, api.listar());
            case "/api/repertorio" -> Resposta.json(200, api.repertorio(
                    numero(consulta, "abertura"), (int) numero(consulta, "quantidade")));
            case "/api/emendas" -> Resposta.json(200, api.emendas(numero(consulta, "id")));
            case "/api/folha" -> folhaParaBaixar(consulta);
            default -> arquivo(caminho);
        };
    }

    /** A folha do show como arquivo: formato=txt (texto para imprimir) ou formato=json (dados). */
    private Resposta folhaParaBaixar(Map<String, String> consulta) {
        long abertura = numero(consulta, "abertura");
        int quantidade = (int) numero(consulta, "quantidade");
        return switch (consulta.getOrDefault("formato", "txt")) {
            case "txt" -> Resposta.arquivoParaBaixar("folha-do-show.txt", "text/plain; charset=utf-8",
                    api.repertorioEmTexto(abertura, quantidade));
            case "json" -> Resposta.arquivoParaBaixar("folha-do-show.json", TIPO_JSON,
                    api.repertorio(abertura, quantidade));
            default -> throw new IllegalArgumentException("Formato desconhecido: use txt ou json.");
        };
    }

    private Resposta rotearEnvio(String caminho, Map<String, String> campos) {
        return switch (caminho) {
            case "/api/musicas" -> Resposta.json(201, api.cadastrar(campos));
            case "/api/analisar" -> Resposta.json(200, api.analisar(campos.getOrDefault("cifra", "")));
            case "/api/excluir" -> Resposta.json(200, api.excluir(numero(campos, "id")));
            default -> Resposta.erro(404, "Endereço não encontrado.");
        };
    }

    /** Recusa envio vindo de outro site aberto no navegador: a origem tem que ser o próprio endereço do site. */
    private static void exigirMesmaOrigem(HttpExchange troca) {
        String origem = troca.getRequestHeaders().getFirst("Origin");
        String endereco = troca.getRequestHeaders().getFirst("Host");
        Set<String> permitidas = endereco == null ? Set.of() : Set.of("http://" + endereco, "https://" + endereco);
        if (origem != null && !permitidas.contains(origem)) {
            throw new IllegalArgumentException("Envio recusado: veio de outra página.");
        }
    }

    private static String lerCorpo(HttpExchange troca) throws IOException {
        try (InputStream entrada = troca.getRequestBody()) {
            byte[] corpo = entrada.readNBytes(LIMITE_DO_CORPO_EM_BYTES + 1);
            if (corpo.length > LIMITE_DO_CORPO_EM_BYTES) {
                throw new IllegalArgumentException("O texto enviado é grande demais.");
            }
            return new String(corpo, StandardCharsets.UTF_8);
        }
    }

    /** Lê pares "campo=valor&campo=valor", como os de um formulário. */
    private static Map<String, String> lerCampos(String texto) {
        Map<String, String> campos = new HashMap<>();
        if (texto == null || texto.isEmpty()) {
            return campos;
        }
        for (String par : texto.split("&")) {
            String[] partes = par.split("=", 2);
            String valor = partes.length > 1 ? partes[1] : "";
            campos.put(decodificar(partes[0]), decodificar(valor));
        }
        return campos;
    }

    private static String decodificar(String texto) {
        return URLDecoder.decode(texto, StandardCharsets.UTF_8);
    }

    private static long numero(Map<String, String> campos, String nome) {
        try {
            return Long.parseLong(campos.getOrDefault(nome, "").strip());
        } catch (NumberFormatException erro) {
            throw new IllegalArgumentException("O campo " + nome + " precisa ser um número.");
        }
    }

    private static Resposta arquivo(String caminho) throws IOException {
        String recurso = ARQUIVOS.get(caminho);
        if (recurso == null) {
            return Resposta.erro(404, "Endereço não encontrado.");
        }
        try (InputStream entrada = ServidorWeb.class.getResourceAsStream(recurso)) {
            if (entrada == null) {
                return Resposta.erro(500, "Arquivo da página não encontrado: " + caminho);
            }
            String extensao = recurso.substring(recurso.lastIndexOf('.'));
            return new Resposta(200, TIPOS.get(extensao), entrada.readAllBytes());
        }
    }

    /** O Maven grava a versão do Bootstrap em versoes.properties na hora de compilar. */
    private static String versaoDoBootstrap() {
        try (InputStream entrada = ServidorWeb.class.getResourceAsStream("/versoes.properties")) {
            Properties versoes = new Properties();
            if (entrada != null) {
                versoes.load(entrada);
            }
            return versoes.getProperty("bootstrap.versao", "desconhecida");
        } catch (IOException erro) {
            throw new IllegalStateException("Não foi possível ler versoes.properties", erro);
        }
    }

    private static void enviar(HttpExchange troca, Resposta resposta) throws IOException {
        troca.getResponseHeaders().set("Content-Type", resposta.tipo());
        troca.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        troca.getResponseHeaders().set("X-Frame-Options", "DENY");
        troca.getResponseHeaders().set("Content-Security-Policy", "default-src 'self'");
        troca.getResponseHeaders().set("Cache-Control", "no-store");
        if (resposta.nomeParaBaixar() != null) {
            troca.getResponseHeaders().set("Content-Disposition",
                    "attachment; filename=\"" + resposta.nomeParaBaixar() + "\"");
        }
        troca.sendResponseHeaders(resposta.status(), resposta.corpo().length);
        try (var saida = troca.getResponseBody()) {
            saida.write(resposta.corpo());
        }
    }
}
