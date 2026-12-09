package br.com.multaja.api;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

public final class PrazoContestacao {

    public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
    public static final int DIAS_CORRIDOS = 5;

    private PrazoContestacao() {
    }

    // primeiro instante em que a contestacao deixa de ser aceita: inicio do sexto dia apos o registro
    public static OffsetDateTime limite(OffsetDateTime dataRegistro) {
        LocalDate diaRegistro = dataRegistro.atZoneSameInstant(FUSO).toLocalDate();
        return diaRegistro.plusDays(DIAS_CORRIDOS + 1L).atStartOfDay(FUSO).toOffsetDateTime();
    }

    public static OffsetDateTime prazoFinal(OffsetDateTime dataRegistro) {
        return limite(dataRegistro).minusSeconds(1);
    }

    public static boolean expirado(OffsetDateTime dataRegistro, OffsetDateTime agora) {
        return !agora.isBefore(limite(dataRegistro));
    }
}
