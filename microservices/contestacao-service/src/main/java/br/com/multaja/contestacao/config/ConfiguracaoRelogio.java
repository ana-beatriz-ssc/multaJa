package br.com.multaja.contestacao.config;

import br.com.multaja.api.PrazoContestacao;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class ConfiguracaoRelogio {

    @Bean
    public Clock relogio() {
        return Clock.system(PrazoContestacao.FUSO);
    }
}
