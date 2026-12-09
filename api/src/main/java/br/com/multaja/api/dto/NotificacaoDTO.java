package br.com.multaja.api.dto;

import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.api.enums.TipoInfracao;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record NotificacaoDTO(
        Long id,
        Long unidadeId,
        String unidadeIdentificacao,
        Long proprietarioId,
        TipoInfracao tipoInfracao,
        String descricao,
        LocalDate dataOcorrencia,
        OffsetDateTime dataRegistro,
        StatusNotificacao status,
        boolean contestacaoAberta,
        OffsetDateTime prazoContestacao) {
}
