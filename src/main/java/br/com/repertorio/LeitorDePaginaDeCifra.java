package br.com.repertorio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lê o texto de uma página de cifra copiada inteira (Cmd+A, Cmd+C) e separa
 * título, artista, tom e acordes. Também aceita só a cifra, sem cabeçalho.
 */
public final class LeitorDePaginaDeCifra {

    /** O que deu para tirar do texto colado. Título e artista vêm vazios quando não aparecem. */
    public record Pagina(String titulo, String artista, Optional<Tom> tom, List<Acorde> acordes) {
    }

    private static final Pattern LINHA_DO_TOM =
            Pattern.compile("(?mi)^\\s*Tom:\\s*([A-G][#b]?m?)(?![A-Za-z])(.*)$");
    private static final Pattern FORMA_DOS_ACORDES =
            Pattern.compile("(?i)forma dos acordes no tom de\\s*([A-G][#b]?m?)");
    private static final Pattern LINK =
            Pattern.compile("cifraclub\\.com(?:\\.br)?/([a-z0-9-]+)/([a-z0-9-]+)");
    private static final List<String> LINHAS_QUE_NAO_SAO_NOME =
            List.of("cifra", "afinação", "afinacao", "capotraste", "composição", "composicao", "selo");

    private LeitorDePaginaDeCifra() {
    }

    public static Pagina ler(String textoColado) {
        String texto = LeitorDeCifra.normalizarEspacos(textoColado);
        Matcher linhaDoTom = LINHA_DO_TOM.matcher(texto);
        if (!linhaDoTom.find()) {
            String[] nomes = nomesDoLink(texto).orElse(new String[] {"", ""});
            return new Pagina(nomes[0], nomes[1], Optional.empty(), LeitorDeCifra.extrairAcordes(texto));
        }
        Optional<Tom> tom = Tom.ler(linhaDoTom.group(1));
        List<Acorde> acordes = LeitorDeCifra.extrairAcordes(texto.substring(linhaDoTom.end()));
        Optional<Tom> forma = formaDosAcordes(linhaDoTom.group(2));
        if (tom.isPresent() && forma.isPresent()) {
            acordes = transpor(acordes, tom.get().tonica() - forma.get().tonica());
        }
        String[] nomes = nomesDoLink(texto)
                .orElseGet(() -> nomesDoCabecalho(texto.substring(0, linhaDoTom.start())));
        return new Pagina(nomes[0], nomes[1], tom, acordes);
    }

    /** Com capotraste, a página escreve os acordes na forma de outro tom. */
    private static Optional<Tom> formaDosAcordes(String restoDaLinha) {
        Matcher forma = FORMA_DOS_ACORDES.matcher(restoDaLinha);
        return forma.find() ? Tom.ler(forma.group(1)) : Optional.empty();
    }

    private static List<Acorde> transpor(List<Acorde> acordes, int semitons) {
        return acordes.stream()
                .map(acorde -> new Acorde(
                        Math.floorMod(acorde.fundamental() + semitons, Acorde.NOTAS_NA_OITAVA), acorde.menor()))
                .toList();
    }

    /** Endereço como cifraclub.com.br/nome-do-artista/nome-da-musica/ vira {título, artista}. */
    private static Optional<String[]> nomesDoLink(String texto) {
        Matcher link = LINK.matcher(texto);
        if (!link.find()) {
            return Optional.empty();
        }
        return Optional.of(new String[] {emMaiusculas(link.group(2)), emMaiusculas(link.group(1))});
    }

    /** Na página, o título e o artista são as duas últimas linhas de texto antes da linha do tom. */
    private static String[] nomesDoCabecalho(String cabecalho) {
        List<String> linhas = new ArrayList<>();
        for (String linha : cabecalho.split("\\R")) {
            String limpa = linha.strip();
            if (!limpa.isEmpty() && !ehLinhaDeDetalhe(limpa)) {
                linhas.add(limpa);
            }
        }
        if (linhas.size() < 2) {
            return new String[] {"", ""};
        }
        return new String[] {linhas.get(linhas.size() - 2), linhas.get(linhas.size() - 1)};
    }

    private static boolean ehLinhaDeDetalhe(String linha) {
        String minuscula = linha.toLowerCase();
        return LINHAS_QUE_NAO_SAO_NOME.stream().anyMatch(minuscula::startsWith);
    }

    private static String emMaiusculas(String comHifens) {
        return Arrays.stream(comHifens.split("-"))
                .filter(palavra -> !palavra.isEmpty())
                .map(palavra -> Character.toUpperCase(palavra.charAt(0)) + palavra.substring(1))
                .collect(Collectors.joining(" "));
    }
}
