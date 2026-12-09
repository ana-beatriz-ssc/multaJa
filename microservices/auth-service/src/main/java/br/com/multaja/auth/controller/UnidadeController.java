package br.com.multaja.auth.controller;

import br.com.multaja.api.dto.UnidadeDTO;
import br.com.multaja.auth.service.UnidadeService;
import br.com.multaja.util.seguranca.UsoInterno;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/unidades")
public class UnidadeController {

    private final UnidadeService unidadeService;

    public UnidadeController(UnidadeService unidadeService) {
        this.unidadeService = unidadeService;
    }

    @GetMapping
    public List<UnidadeDTO> listar(UsuarioAutenticado usuario) {
        return unidadeService.listar(usuario);
    }

    // uso interno: consultado pelos outros servicos via feign; exige o token interno e e bloqueado no gateway
    @UsoInterno
    @GetMapping("/{id}")
    public UnidadeDTO buscar(@PathVariable Long id) {
        return unidadeService.buscar(id);
    }
}
