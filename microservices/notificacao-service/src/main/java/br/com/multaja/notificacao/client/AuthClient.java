package br.com.multaja.notificacao.client;

import br.com.multaja.api.dto.UnidadeDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "auth-service")
public interface AuthClient {

    @GetMapping("/unidades/{id}")
    UnidadeDTO buscarUnidade(@PathVariable("id") Long id);
}
