package br.com.repertorio;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** Monta textos JSON simples, sem biblioteca externa. */
final class Json {

    private static final int PRIMEIRO_CARACTERE_VISIVEL = 0x20;

    private Json() {
    }

    /** Texto entre aspas, com os caracteres especiais protegidos. */
    static String texto(String valor) {
        StringBuilder saida = new StringBuilder("\"");
        for (char caractere : valor.toCharArray()) {
            switch (caractere) {
                case '"' -> saida.append("\\\"");
                case '\\' -> saida.append("\\\\");
                case '\n' -> saida.append("\\n");
                case '\r' -> saida.append("\\r");
                case '\t' -> saida.append("\\t");
                default -> saida.append(caractere < PRIMEIRO_CARACTERE_VISIVEL
                        ? String.format("\\u%04x", (int) caractere)
                        : String.valueOf(caractere));
            }
        }
        return saida.append('"').toString();
    }

    /** Objeto a partir de campos cujos valores já estão em JSON. */
    static String objeto(Map<String, String> campos) {
        return campos.entrySet().stream()
                .map(campo -> texto(campo.getKey()) + ":" + campo.getValue())
                .collect(Collectors.joining(",", "{", "}"));
    }

    /** Lista a partir de itens que já estão em JSON. */
    static String lista(List<String> itens) {
        return itens.stream().collect(Collectors.joining(",", "[", "]"));
    }

    static String listaDeTextos(List<String> textos) {
        return lista(textos.stream().map(Json::texto).toList());
    }
}
