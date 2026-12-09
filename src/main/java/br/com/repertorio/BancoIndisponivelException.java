package br.com.repertorio;

/** O banco de dados não respondeu ou recusou a operação. */
public class BancoIndisponivelException extends RuntimeException {

    public BancoIndisponivelException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
