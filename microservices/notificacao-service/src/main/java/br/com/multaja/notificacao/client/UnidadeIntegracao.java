package br.com.multaja.notificacao.client;

import br.com.multaja.api.dto.UnidadeDTO;
import br.com.multaja.util.feign.TradutorFalhaRemota;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

@Component
public class UnidadeIntegracao {

    private static final String SERVICO = "auth-service";

    private final AuthClient authClient;

    public UnidadeIntegracao(AuthClient authClient) {
        this.authClient = authClient;
    }

    @CircuitBreaker(name = SERVICO, fallbackMethod = "falhaAoBuscarUnidade")
    public UnidadeDTO buscarUnidade(Long id) {
        return authClient.buscarUnidade(id);
    }

    public UnidadeDTO falhaAoBuscarUnidade(Long id, Throwable erro) {
        throw TradutorFalhaRemota.traduzir(SERVICO, erro);
    }
}
