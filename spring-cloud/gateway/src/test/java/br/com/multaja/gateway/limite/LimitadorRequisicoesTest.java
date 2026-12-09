package br.com.multaja.gateway.limite;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class LimitadorRequisicoesTest {

    private final AtomicLong agora = new AtomicLong();
    private final LimitadorRequisicoes limitador = new LimitadorRequisicoes(3, Duration.ofMinutes(1), agora::get);

    @Test
    void permiteAteACapacidadeEDepoisRecusa() {
        assertThat(limitador.tentarConsumir("1.1.1.1")).isTrue();
        assertThat(limitador.tentarConsumir("1.1.1.1")).isTrue();
        assertThat(limitador.tentarConsumir("1.1.1.1")).isTrue();
        assertThat(limitador.tentarConsumir("1.1.1.1")).isFalse();
    }

    @Test
    void cadaIpTemSeuProprioLimite() {
        for (int i = 0; i < 3; i++) {
            limitador.tentarConsumir("1.1.1.1");
        }

        assertThat(limitador.tentarConsumir("1.1.1.1")).isFalse();
        assertThat(limitador.tentarConsumir("2.2.2.2")).isTrue();
    }

    @Test
    void fichasVoltamComOTempo() {
        for (int i = 0; i < 3; i++) {
            limitador.tentarConsumir("1.1.1.1");
        }
        assertThat(limitador.segundosAteLiberar("1.1.1.1")).isEqualTo(20);

        agora.addAndGet(Duration.ofSeconds(20).toNanos());

        assertThat(limitador.tentarConsumir("1.1.1.1")).isTrue();
        assertThat(limitador.tentarConsumir("1.1.1.1")).isFalse();
    }

    @Test
    void registrarContaFalhasAteEsgotar() {
        assertThat(limitador.esgotado("1.1.1.1")).isFalse();

        limitador.registrar("1.1.1.1");
        limitador.registrar("1.1.1.1");
        assertThat(limitador.esgotado("1.1.1.1")).isFalse();

        limitador.registrar("1.1.1.1");
        assertThat(limitador.esgotado("1.1.1.1")).isTrue();

        agora.addAndGet(Duration.ofMinutes(1).toNanos());
        assertThat(limitador.esgotado("1.1.1.1")).isFalse();
    }
}
