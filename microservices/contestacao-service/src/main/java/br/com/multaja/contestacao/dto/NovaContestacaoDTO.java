package br.com.multaja.contestacao.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NovaContestacaoDTO(
        @NotNull(message = "A notificação é obrigatória.")
        Long notificacaoId,
        @NotBlank(message = "O texto da contestação é obrigatório.")
        @Size(max = 4000, message = "O texto da contestação deve ter no máximo 4000 caracteres.")
        String texto) {
}
