package br.com.multaja.auth.service;

import br.com.multaja.api.dto.UnidadeDTO;
import br.com.multaja.api.enums.Perfil;
import br.com.multaja.auth.entity.Unidade;
import br.com.multaja.auth.entity.Usuario;
import br.com.multaja.auth.repository.UnidadeRepository;
import br.com.multaja.auth.repository.UsuarioRepository;
import br.com.multaja.util.excecao.RecursoNaoEncontradoException;
import br.com.multaja.util.seguranca.UsuarioAutenticado;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UnidadeService {

    private final UnidadeRepository unidadeRepository;
    private final UsuarioRepository usuarioRepository;

    public UnidadeService(UnidadeRepository unidadeRepository, UsuarioRepository usuarioRepository) {
        this.unidadeRepository = unidadeRepository;
        this.usuarioRepository = usuarioRepository;
    }

    public List<UnidadeDTO> listar(UsuarioAutenticado usuario) {
        usuario.exigirPerfil(Perfil.ADMIN);
        Map<Long, String> nomes = usuarioRepository.findAll().stream()
                .collect(Collectors.toMap(Usuario::getId, Usuario::getNome));
        return unidadeRepository.findAllByOrderByIdentificacaoAsc().stream()
                .map(unidade -> paraDTO(unidade, nomes.get(unidade.getProprietarioId())))
                .toList();
    }

    public UnidadeDTO buscar(Long id) {
        Unidade unidade = unidadeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Unidade não encontrada."));
        String nome = usuarioRepository.findById(unidade.getProprietarioId()).map(Usuario::getNome).orElse(null);
        return paraDTO(unidade, nome);
    }

    private UnidadeDTO paraDTO(Unidade unidade, String nomeProprietario) {
        return new UnidadeDTO(unidade.getId(), unidade.getIdentificacao(), unidade.getProprietarioId(), nomeProprietario);
    }
}
