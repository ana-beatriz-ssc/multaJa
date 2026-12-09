package br.com.multaja.api;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class PrazoContestacaoTest {

    private static final ZoneOffset BRASILIA = ZoneOffset.ofHours(-3);
    private static final OffsetDateTime REGISTRO = OffsetDateTime.of(2026, 12, 1, 10, 0, 0, 0, BRASILIA);

    @Test
    void prazoTerminaNoFimDoQuintoDiaCorridoAposORegistro() {
        assertThat(PrazoContestacao.prazoFinal(REGISTRO))
                .isEqualTo(OffsetDateTime.of(2026, 12, 6, 23, 59, 59, 0, BRASILIA));
    }

    @Test
    void ultimoSegundoDoQuintoDiaAindaEstaDentroDoPrazo() {
        OffsetDateTime agora = OffsetDateTime.of(2026, 12, 6, 23, 59, 59, 0, BRASILIA);

        assertThat(PrazoContestacao.expirado(REGISTRO, agora)).isFalse();
    }

    @Test
    void inicioDoSextoDiaJaEstaForaDoPrazo() {
        OffsetDateTime agora = OffsetDateTime.of(2026, 12, 7, 0, 0, 0, 0, BRASILIA);

        assertThat(PrazoContestacao.expirado(REGISTRO, agora)).isTrue();
    }

    @Test
    void diaDoRegistroUsaOFusoDeBrasiliaMesmoComDataEmUtc() {
        // 01h30 UTC do dia 2 ainda e dia 1 em Brasilia (22h30)
        OffsetDateTime registroUtc = LocalDateTime.of(2026, 12, 2, 1, 30).atOffset(ZoneOffset.UTC);

        assertThat(PrazoContestacao.prazoFinal(registroUtc))
                .isEqualTo(OffsetDateTime.of(2026, 12, 6, 23, 59, 59, 0, BRASILIA));
    }
}
