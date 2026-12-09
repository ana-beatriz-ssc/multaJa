package br.com.multaja.notificacao.dto;

import br.com.multaja.api.enums.TipoInfracao;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record NovaNotificacaoDTO(
        @NotNull(message = "A unidade é obrigatória.")
        Long unidadeId,
        @NotNull(message = "O tipo de infração é obrigatório.")
        TipoInfracao tipoInfracao,
        @NotBlank(message = "A descrição é obrigatória.")
        @Size(max = 2000, message = "A descrição deve ter no máximo 2000 caracteres.")
        String descricao,
        @NotNull(message = "A data da ocorrência é obrigatória.")
        @PastOrPresent(message = "A data da ocorrência não pode estar no futuro.")
        LocalDate dataOcorrencia) {
}
