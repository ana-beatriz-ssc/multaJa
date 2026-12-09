package br.com.multaja.contestacao.client;

import br.com.multaja.api.CabecalhosUsuario;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

// repassa a identidade do usuario para que o notificacao-service aplique as mesmas regras de acesso
@Component
public class RepasseCabecalhosInterceptor implements RequestInterceptor {

    private static final List<String> CABECALHOS =
            List.of(CabecalhosUsuario.ID, CabecalhosUsuario.PERFIL, CabecalhosUsuario.UNIDADES);

    @Override
    public void apply(RequestTemplate template) {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos)) {
            return;
        }
        HttpServletRequest requisicao = atributos.getRequest();
        for (String nome : CABECALHOS) {
            String valor = requisicao.getHeader(nome);
            if (valor != null) {
                template.header(nome, valor);
            }
        }
    }
}
