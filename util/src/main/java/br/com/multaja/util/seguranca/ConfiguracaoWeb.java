package br.com.multaja.util.seguranca;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
public class ConfiguracaoWeb implements WebMvcConfigurer {

    private final String tokenInterno;

    public ConfiguracaoWeb(@Value("${seguranca.token-interno}") String tokenInterno) {
        this.tokenInterno = tokenInterno;
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new UsuarioAutenticadoResolver());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registro) {
        registro.addInterceptor(new VerificadorTokenInterno(tokenInterno));
    }
}
