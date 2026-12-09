package br.com.multaja.notificacao.controller;

import br.com.multaja.api.dto.AlteracaoStatusDTO;
import br.com.multaja.api.dto.NotificacaoDTO;
import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.notificacao.dto.NovaNotificacaoDTO;
import br.com.multaja.notificacao.service.NotificacaoService;
import br.com.multaja.util.seguranca.UsoInterno;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notificacoes")
public class NotificacaoController {

    private final NotificacaoService notificacaoService;

    public NotificacaoController(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificacaoDTO registrar(UsuarioAutenticado usuario, @Valid @RequestBody NovaNotificacaoDTO dados) {
        return notificacaoService.registrar(usuario, dados);
    }

    @GetMapping
    public List<NotificacaoDTO> listar(UsuarioAutenticado usuario,
                                       @RequestParam(required = false) Long unidadeId,
                                       @RequestParam(required = false) StatusNotificacao status) {
        return notificacaoService.listar(usuario, unidadeId, status);
    }

    @GetMapping("/{id}")
    public NotificacaoDTO buscar(UsuarioAutenticado usuario, @PathVariable Long id) {
        return notificacaoService.buscar(usuario, id);
    }

    @PutMapping("/{id}")
    public NotificacaoDTO editar(UsuarioAutenticado usuario, @PathVariable Long id,
                                 @Valid @RequestBody NovaNotificacaoDTO dados) {
        return notificacaoService.editar(usuario, id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(UsuarioAutenticado usuario, @PathVariable Long id) {
        notificacaoService.excluir(usuario, id);
    }

    // uso interno do contestacao-service: exige o token interno e tambem e bloqueado no gateway
    @UsoInterno
    @PatchMapping("/{id}/status")
    public NotificacaoDTO alterarStatus(@PathVariable Long id, @Valid @RequestBody AlteracaoStatusDTO dados) {
        return notificacaoService.alterarStatus(id, dados.status());
    }
}
