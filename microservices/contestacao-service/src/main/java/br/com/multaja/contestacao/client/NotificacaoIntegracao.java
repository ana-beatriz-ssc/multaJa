package br.com.multaja.contestacao.client;

import br.com.multaja.api.dto.AlteracaoStatusDTO;
import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.util.feign.TradutorFalhaRemota;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

@Component
public class NotificacaoIntegracao {

    private static final String SERVICO = "notificacao-service";

    private final NotificacaoClient notificacaoClient;

    public NotificacaoIntegracao(NotificacaoClient notificacaoClient) {
        this.notificacaoClient = notificacaoClient;
    }

    @CircuitBreaker(name = SERVICO, fallbackMethod = "falhaAoBuscar")
    public NotificacaoDTO buscar(Long id) {
        return notificacaoClient.buscar(id);
    }

    @CircuitBreaker(name = SERVICO, fallbackMethod = "falhaAoAlterarStatus")
    public NotificacaoDTO alterarStatus(Long id, StatusNotificacao status) {
        return notificacaoClient.alterarStatus(id, new AlteracaoStatusDTO(status));
    }

    public NotificacaoDTO falhaAoBuscar(Long id, Throwable erro) {
        throw TradutorFalhaRemota.traduzir(SERVICO, erro);
    }

    public NotificacaoDTO falhaAoAlterarStatus(Long id, StatusNotificacao status, Throwable erro) {
        throw TradutorFalhaRemota.traduzir(SERVICO, erro);
    }
}
