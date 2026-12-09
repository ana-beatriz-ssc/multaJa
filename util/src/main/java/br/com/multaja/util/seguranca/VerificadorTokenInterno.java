package br.com.multaja.util.seguranca;

import br.com.multaja.api.CabecalhosInternos;
import br.com.multaja.util.excecao.AcessoNegadoException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class VerificadorTokenInterno implements HandlerInterceptor {

    private final byte[] tokenEsperado;

    public VerificadorTokenInterno(String tokenInterno) {
        if (tokenInterno == null || tokenInterno.isBlank()) {
            throw new IllegalStateException("O token interno (seguranca.token-interno) não foi configurado.");
        }
        this.tokenEsperado = tokenInterno.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public boolean preHandle(HttpServletRequest requisicao, HttpServletResponse resposta, Object handler) {
        if (handler instanceof HandlerMethod metodo && metodo.hasMethodAnnotation(UsoInterno.class)) {
            String recebido = requisicao.getHeader(CabecalhosInternos.TOKEN);
            // comparacao em tempo constante para nao revelar o token por diferenca de tempo
            if (recebido == null || !MessageDigest.isEqual(tokenEsperado, recebido.getBytes(StandardCharsets.UTF_8))) {
                throw new AcessoNegadoException("Acesso permitido apenas entre os serviços do sistema.");
            }
        }
        return true;
    }
}
