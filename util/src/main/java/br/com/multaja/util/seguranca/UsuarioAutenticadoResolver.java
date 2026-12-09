package br.com.multaja.util.seguranca;

import br.com.multaja.api.CabecalhosUsuario;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.util.excecao.NaoAutenticadoException;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.Arrays;
import java.util.List;

public class UsuarioAutenticadoResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parametro) {
        return UsuarioAutenticado.class.equals(parametro.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parametro, ModelAndViewContainer mav,
                                  NativeWebRequest requisicao, WebDataBinderFactory binderFactory) {
        String id = requisicao.getHeader(CabecalhosUsuario.ID);
        String perfil = requisicao.getHeader(CabecalhosUsuario.PERFIL);
        if (id == null || id.isBlank() || perfil == null || perfil.isBlank()) {
            throw new NaoAutenticadoException("Usuário não autenticado.");
        }
        try {
            return new UsuarioAutenticado(Long.valueOf(id.trim()), Perfil.valueOf(perfil.trim()),
                    lerUnidades(requisicao.getHeader(CabecalhosUsuario.UNIDADES)));
        } catch (IllegalArgumentException e) {
            throw new NaoAutenticadoException("Credenciais de acesso inválidas.");
        }
    }

    private List<Long> lerUnidades(String valor) {
        if (valor == null || valor.isBlank()) {
            return List.of();
        }
        return Arrays.stream(valor.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .map(Long::valueOf)
                .toList();
    }
}
