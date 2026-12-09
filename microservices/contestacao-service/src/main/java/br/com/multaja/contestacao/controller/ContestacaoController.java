package br.com.multaja.contestacao.controller;

import br.com.multaja.contestacao.dto.ContestacaoDTO;
import br.com.multaja.contestacao.dto.NovaContestacaoDTO;
import br.com.multaja.contestacao.dto.RespostaContestacaoDTO;
import br.com.multaja.contestacao.service.ContestacaoService;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/contestacoes")
public class ContestacaoController {

    private final ContestacaoService contestacaoService;

    public ContestacaoController(ContestacaoService contestacaoService) {
        this.contestacaoService = contestacaoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContestacaoDTO criar(UsuarioAutenticado usuario, @Valid @RequestBody NovaContestacaoDTO dados) {
        return contestacaoService.criar(usuario, dados);
    }

    @GetMapping("/notificacao/{notificacaoId}")
    public ContestacaoDTO buscarPorNotificacao(UsuarioAutenticado usuario, @PathVariable Long notificacaoId) {
        return contestacaoService.buscarPorNotificacao(usuario, notificacaoId);
    }

    @PutMapping("/{id}/resposta")
    public ContestacaoDTO responder(UsuarioAutenticado usuario, @PathVariable Long id,
                                    @Valid @RequestBody RespostaContestacaoDTO resposta) {
        return contestacaoService.responder(usuario, id, resposta);
    }
}
