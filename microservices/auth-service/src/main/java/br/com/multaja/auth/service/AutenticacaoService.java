package br.com.multaja.auth.service;

import br.com.multaja.api.enums.Perfil;
import br.com.multaja.auth.dto.LoginRequisicao;
import br.com.multaja.auth.dto.LoginResposta;
import br.com.multaja.auth.dto.UsuarioDTO;
import br.com.multaja.auth.entity.Unidade;
import br.com.multaja.auth.entity.Usuario;
import br.com.multaja.auth.repository.UnidadeRepository;
import br.com.multaja.auth.repository.UsuarioRepository;
import br.com.multaja.util.excecao.NaoAutenticadoException;
import br.com.multaja.util.jwt.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AutenticacaoService {

    private static final Logger log = LoggerFactory.getLogger(AutenticacaoService.class);

    private final UsuarioRepository usuarioRepository;
    private final UnidadeRepository unidadeRepository;
    private final PasswordEncoder codificadorSenha;
    private final JwtUtil jwtUtil;

    public AutenticacaoService(UsuarioRepository usuarioRepository, UnidadeRepository unidadeRepository,
                               PasswordEncoder codificadorSenha, JwtUtil jwtUtil) {
        this.usuarioRepository = usuarioRepository;
        this.unidadeRepository = unidadeRepository;
        this.codificadorSenha = codificadorSenha;
        this.jwtUtil = jwtUtil;
    }

    public LoginResposta autenticar(LoginRequisicao requisicao) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(requisicao.email().trim())
                .filter(encontrado -> codificadorSenha.matches(requisicao.senha(), encontrado.getSenhaHash()))
                .orElseThrow(() -> new NaoAutenticadoException("E-mail ou senha inválidos."));

        List<Long> unidades = usuario.getPerfil() == Perfil.PROPRIETARIO
                ? unidadeRepository.findByProprietarioIdOrderByIdAsc(usuario.getId()).stream().map(Unidade::getId).toList()
                : List.of();

        String token = jwtUtil.gerar(usuario.getId(), usuario.getNome(), usuario.getPerfil(), unidades);
        log.info("Login realizado com sucesso pelo usuário {}.", usuario.getId());
        return new LoginResposta(token,
                new UsuarioDTO(usuario.getId(), usuario.getNome(), usuario.getEmail(), usuario.getPerfil()));
    }
}
