package br.com.multaja.util.excecao;

import org.springframework.http.HttpStatus;

public class NaoAutenticadoException extends ApiException {

    public NaoAutenticadoException(String mensagem) {
        super(HttpStatus.UNAUTHORIZED, mensagem);
    }
}
