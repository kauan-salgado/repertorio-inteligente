package br.com.repertorio;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lê as músicas dos scripts de banco/*.sql (os mesmos usados no MySQL) para a versão de demonstração.
 * Entende só o que esses scripts usam: INSERT INTO musicas (colunas) VALUES (...), (...);
 */
public final class CargaDeMusicas {

    private static final Pattern INSERT =
            Pattern.compile("(?i)INSERT\\s+INTO\\s+musicas\\s*\\(([^)]*)\\)\\s*VALUES");
    private static final char ASPA = '\'';

    private CargaDeMusicas() {
    }

    /** Lê um script que vem junto com o programa, por exemplo "/banco/exemplos.sql". */
    public static List<Musica> doRecurso(String caminho) {
        try (InputStream entrada = CargaDeMusicas.class.getResourceAsStream(caminho)) {
            if (entrada == null) {
                throw new IllegalStateException("Script de músicas não encontrado: " + caminho);
            }
            return ler(new String(entrada.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException erro) {
            throw new IllegalStateException("Não foi possível ler " + caminho, erro);
        }
    }

    static List<Musica> ler(String script) {
        String semComentarios = script.lines()
                .filter(linha -> !linha.strip().startsWith("--"))
                .collect(Collectors.joining("\n"));
        List<Musica> musicas = new ArrayList<>();
        Matcher cabecalho = INSERT.matcher(semComentarios);
        int posicao = 0;
        while (cabecalho.find(posicao)) {
            List<String> colunas = Arrays.stream(cabecalho.group(1).split(","))
                    .map(coluna -> coluna.strip().toLowerCase())
                    .toList();
            Leitor leitor = new Leitor(semComentarios, cabecalho.end());
            for (List<String> valores : leitor.lerLinhas()) {
                musicas.add(montar(colunas, valores));
            }
            posicao = leitor.posicao;
        }
        return List.copyOf(musicas);
    }

    private static Musica montar(List<String> colunas, List<String> valores) {
        if (colunas.size() != valores.size()) {
            throw new IllegalArgumentException("Linha com " + valores.size() + " valores para "
                    + colunas.size() + " colunas: " + valores);
        }
        Map<String, String> campos = new HashMap<>();
        for (int i = 0; i < colunas.size(); i++) {
            campos.put(colunas.get(i), valores.get(i));
        }
        String textoDoTom = campos.getOrDefault("tom", "");
        Tom tom = Tom.ler(textoDoTom)
                .orElseThrow(() -> new IllegalArgumentException("Tom inválido no script: " + textoDoTom));
        return new Musica(0, campos.get("titulo"), campos.get("artista"), tom, campos.get("ritmo"),
                Integer.parseInt(campos.getOrDefault("bpm", "0")),
                LeitorDeCifra.extrairAcordes(campos.getOrDefault("progressao", "")));
    }

    /** Percorre o texto depois de VALUES, uma linha "(...)" de cada vez, até o ponto e vírgula. */
    private static final class Leitor {

        private final String texto;
        private int posicao;

        Leitor(String texto, int inicio) {
            this.texto = texto;
            this.posicao = inicio;
        }

        List<List<String>> lerLinhas() {
            List<List<String>> linhas = new ArrayList<>();
            while (true) {
                exigir('(');
                linhas.add(lerValores());
                char depois = proximoSinal();
                posicao++;
                if (depois == ';') {
                    return linhas;
                }
                if (depois != ',') {
                    throw erro("esperava vírgula ou ponto e vírgula");
                }
            }
        }

        private List<String> lerValores() {
            List<String> valores = new ArrayList<>();
            while (true) {
                pularEspacos();
                valores.add(texto.charAt(posicao) == ASPA ? lerTexto() : lerNumero());
                char depois = proximoSinal();
                posicao++;
                if (depois == ')') {
                    return valores;
                }
                if (depois != ',') {
                    throw erro("esperava vírgula ou fecha parêntese");
                }
            }
        }

        /** Texto entre aspas simples; duas aspas seguidas ('') valem uma aspa. */
        private String lerTexto() {
            StringBuilder valor = new StringBuilder();
            posicao++;
            while (posicao < texto.length()) {
                char letra = texto.charAt(posicao++);
                if (letra != ASPA) {
                    valor.append(letra);
                } else if (posicao < texto.length() && texto.charAt(posicao) == ASPA) {
                    valor.append(ASPA);
                    posicao++;
                } else {
                    return valor.toString();
                }
            }
            throw erro("texto sem aspa de fechamento");
        }

        private String lerNumero() {
            int inicio = posicao;
            while (posicao < texto.length() && ",)".indexOf(texto.charAt(posicao)) < 0) {
                posicao++;
            }
            return texto.substring(inicio, posicao).strip();
        }

        private void exigir(char esperado) {
            if (proximoSinal() != esperado) {
                throw erro("esperava " + esperado);
            }
            posicao++;
        }

        private char proximoSinal() {
            pularEspacos();
            if (posicao >= texto.length()) {
                throw erro("o script terminou antes da hora");
            }
            return texto.charAt(posicao);
        }

        private void pularEspacos() {
            while (posicao < texto.length() && Character.isWhitespace(texto.charAt(posicao))) {
                posicao++;
            }
        }

        private IllegalArgumentException erro(String problema) {
            return new IllegalArgumentException("Script de músicas inválido perto da posição " + posicao
                    + ": " + problema + ".");
        }
    }
}
