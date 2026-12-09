package br.com.multaja.api.dto;

import br.com.multaja.api.enums.StatusNotificacao;
import jakarta.validation.constraints.NotNull;

public record AlteracaoStatusDTO(@NotNull(message = "O status é obrigatório.") StatusNotificacao status) {
}
