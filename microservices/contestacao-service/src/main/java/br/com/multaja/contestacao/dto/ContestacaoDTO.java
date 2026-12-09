package br.com.multaja.contestacao.dto;

import br.com.multaja.api.enums.StatusContestacao;

import java.time.OffsetDateTime;

public record ContestacaoDTO(
        Long id,
        Long notificacaoId,
        Long proprietarioId,
        String texto,
        OffsetDateTime dataEnvio,
        StatusContestacao status,
        String justificativa,
        OffsetDateTime dataResposta) {
}
