package br.com.multaja.auth.config;

import br.com.multaja.api.enums.Perfil;
import br.com.multaja.auth.entity.Unidade;
import br.com.multaja.auth.entity.Usuario;
import br.com.multaja.auth.repository.UnidadeRepository;
import br.com.multaja.auth.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CargaInicial implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicial.class);

    private final UsuarioRepository usuarioRepository;
    private final UnidadeRepository unidadeRepository;
    private final PasswordEncoder codificadorSenha;

    public CargaInicial(UsuarioRepository usuarioRepository, UnidadeRepository unidadeRepository,
                        PasswordEncoder codificadorSenha) {
        this.usuarioRepository = usuarioRepository;
        this.unidadeRepository = unidadeRepository;
        this.codificadorSenha = codificadorSenha;
    }

    @Override
    public void run(String... args) {
        if (usuarioRepository.count() > 0) {
            log.info("Dados iniciais já existentes. Carga ignorada.");
            return;
        }
        String senhaAdmin = codificadorSenha.encode("Admin@123");
        String senhaProprietario = codificadorSenha.encode("Prop@123");

        // a ordem de insercao define os ids usados pela carga inicial do notificacao-service
        usuarioRepository.save(new Usuario("Administrador", "admin@multaja.com", senhaAdmin, Perfil.ADMIN));
        Usuario anaBeatriz = usuarioRepository.save(new Usuario("Ana Beatriz", "anabeatriz@multaja.com", senhaProprietario, Perfil.PROPRIETARIO));
        Usuario diegoBruno = usuarioRepository.save(new Usuario("Diego Bruno", "diego@multaja.com", senhaProprietario, Perfil.PROPRIETARIO));
        Usuario joseNelson = usuarioRepository.save(new Usuario("José Nelson", "jose@multaja.com", senhaProprietario, Perfil.PROPRIETARIO));

        unidadeRepository.saveAll(List.of(
                new Unidade("Bloco A — Apto 101", anaBeatriz.getId()),
                new Unidade("Bloco A — Apto 102", anaBeatriz.getId()),
                new Unidade("Bloco B — Apto 201", diegoBruno.getId()),
                new Unidade("Bloco C — Apto 301", joseNelson.getId())));

        log.info("Carga inicial concluída: 4 usuários e 4 unidades criados.");
    }
}
