package br.com.multaja.contestacao.client;

import br.com.multaja.api.dto.AlteracaoStatusDTO;
import br.com.multaja.api.dto.NotificacaoDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "notificacao-service")
public interface NotificacaoClient {

    @GetMapping("/notificacoes/{id}")
    NotificacaoDTO buscar(@PathVariable("id") Long id);

    @PatchMapping("/notificacoes/{id}/status")
    NotificacaoDTO alterarStatus(@PathVariable("id") Long id, @RequestBody AlteracaoStatusDTO dados);
}
