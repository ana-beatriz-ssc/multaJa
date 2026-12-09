package br.com.multaja.contestacao;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication(scanBasePackages = {"br.com.multaja.contestacao", "br.com.multaja.util"})
@EnableFeignClients
public class ContestacaoApplication {

    public static void main(String[] args) {
        SpringApplication.run(ContestacaoApplication.class, args);
    }
}
