package br.com.multaja.notificacao.config;

import br.com.multaja.api.PrazoContestacao;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.api.enums.TipoInfracao;
import br.com.multaja.notificacao.entity.Notificacao;
import br.com.multaja.notificacao.repository.NotificacaoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Component
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final NotificacaoRepository notificacaoRepository;

    public CargaInicial(NotificacaoRepository notificacaoRepository) {
        this.notificacaoRepository = notificacaoRepository;
    }

    @Override
    public void run(String... args) {
        if (notificacaoRepository.count() > 0) {
            log.info("Notificações de demonstração já existentes. Carga ignorada.");
            return;
        }
        OffsetDateTime agora = OffsetDateTime.now(PrazoContestacao.FUSO);

        // ids de unidades e proprietarios seguem a carga inicial do auth-service
        notificacaoRepository.saveAll(List.of(
                new Notificacao(1L, "Bloco A — Apto 101", 2L, TipoInfracao.BARULHO,
                        "Som alto após as 22h em dia útil, com reclamação dos vizinhos do andar inferior.",
                        agora.minusDays(1).toLocalDate(), agora.minusHours(20), StatusNotificacao.PENDENTE),
                new Notificacao(2L, "Bloco A — Apto 102", 2L, TipoInfracao.ANIMAIS,
                        "Cão latindo continuamente durante a madrugada na varanda da unidade.",
                        agora.minusDays(11).toLocalDate(), agora.minusDays(10), StatusNotificacao.PENDENTE),
                new Notificacao(3L, "Bloco B — Apto 201", 3L, TipoInfracao.LIXO,
                        "Sacos de lixo deixados no corredor fora do horário de coleta.",
                        agora.minusDays(2).toLocalDate(), agora.minusDays(2), StatusNotificacao.PENDENTE),
                new Notificacao(4L, "Bloco C — Apto 301", 4L, TipoInfracao.OUTRO,
                        "Bicicleta estacionada na área de circulação da garagem.",
                        agora.minusDays(3).toLocalDate(), agora.minusDays(3), StatusNotificacao.PENDENTE)));

        log.info("Carga inicial concluída: 4 notificações de demonstração criadas.");
    }
}
