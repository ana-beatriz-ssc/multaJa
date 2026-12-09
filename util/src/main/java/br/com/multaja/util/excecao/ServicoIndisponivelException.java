package br.com.multaja.util.excecao;

import org.springframework.http.HttpStatus;

public class ServicoIndisponivelException extends ApiException {

    public ServicoIndisponivelException(String mensagem) {
        super(HttpStatus.SERVICE_UNAVAILABLE, mensagem);
    }
}
