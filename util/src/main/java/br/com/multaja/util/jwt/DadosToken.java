package br.com.multaja.util.jwt;

import br.com.multaja.api.enums.Perfil;

import java.util.List;

public record DadosToken(Long id, String nome, Perfil perfil, List<Long> unidades) {
}
