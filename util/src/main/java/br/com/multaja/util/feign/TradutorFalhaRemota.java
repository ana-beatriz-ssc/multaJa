package br.com.multaja.util.feign;

import br.com.multaja.util.excecao.ApiException;
import br.com.multaja.util.excecao.ServicoIndisponivelException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;

public final class TradutorFalhaRemota {

    public static final String MENSAGEM_INDISPONIVEL =
            "Serviço temporariamente indisponível. Tente novamente em instantes.";

    private static final Logger log = LoggerFactory.getLogger(TradutorFalhaRemota.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private TradutorFalhaRemota() {
    }

    // erros 4xx do servico remoto sao regras de negocio e devem chegar ao cliente com o mesmo status
    public static RuntimeException traduzir(String servico, Throwable erro) {
        if (erro instanceof ApiException apiException) {
            return apiException;
        }
        if (erro instanceof FeignException feign && feign.status() >= 400 && feign.status() < 500) {
            HttpStatus status = HttpStatus.resolve(feign.status());
            return new ApiException(status != null ? status : HttpStatus.BAD_REQUEST, extrairMensagem(feign));
        }
        log.warn("Falha na comunicação com o serviço {}: {}", servico, erro.toString());
        return new ServicoIndisponivelException(MENSAGEM_INDISPONIVEL);
    }

    private static String extrairMensagem(FeignException erro) {
        try {
            JsonNode corpo = MAPPER.readTree(erro.contentUTF8());
            if (corpo != null && corpo.hasNonNull("mensagem")) {
                return corpo.get("mensagem").asText();
            }
        } catch (Exception ignorada) {
            // corpo sem json valido: usa a mensagem padrao
        }
        return "Não foi possível concluir a operação.";
    }
}
