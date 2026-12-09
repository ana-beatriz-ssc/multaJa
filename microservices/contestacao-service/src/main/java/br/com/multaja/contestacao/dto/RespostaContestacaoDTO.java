package br.com.multaja.contestacao.dto;

import br.com.multaja.api.enums.DecisaoContestacao;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RespostaContestacaoDTO(
        @NotNull(message = "A decisão é obrigatória.")
        DecisaoContestacao decisao,
        @Size(max = 2000, message = "A justificativa deve ter no máximo 2000 caracteres.")
        String justificativa) {
}
