package br.com.multaja.util.seguranca;

import br.com.multaja.api.enums.Perfil;
import br.com.multaja.util.excecao.AcessoNegadoException;

import java.util.List;

public record UsuarioAutenticado(Long id, Perfil perfil, List<Long> unidades) {

    public boolean admin() {
        return perfil == Perfil.ADMIN;
    }

    public boolean possuiUnidade(Long unidadeId) {
        return unidades.contains(unidadeId);
    }

    public void exigirPerfil(Perfil esperado) {
        if (perfil != esperado) {
            throw new AcessoNegadoException("Seu perfil não tem permissão para realizar esta operação.");
        }
    }
}
