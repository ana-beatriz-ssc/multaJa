package br.com.multaja.auth.dto;

import br.com.multaja.api.enums.Perfil;

public record UsuarioDTO(Long id, String nome, String email, Perfil perfil) {
}
