package br.com.multaja.util.feign;

import br.com.multaja.api.CabecalhosInternos;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.stereotype.Component;

// so e registrado nos servicos que usam openfeign (notificacao e contestacao)
@Component
@ConditionalOnClass(name = "feign.RequestInterceptor")
public class EnvioTokenInternoInterceptor implements RequestInterceptor {

    private final String tokenInterno;

    public EnvioTokenInternoInterceptor(@Value("${seguranca.token-interno}") String tokenInterno) {
        this.tokenInterno = tokenInterno;
    }

    @Override
    public void apply(RequestTemplate template) {
        template.header(CabecalhosInternos.TOKEN, tokenInterno);
    }
}
