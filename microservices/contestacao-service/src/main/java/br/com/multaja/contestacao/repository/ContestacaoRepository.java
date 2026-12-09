package br.com.multaja.contestacao.repository;

import br.com.multaja.contestacao.entity.Contestacao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ContestacaoRepository extends JpaRepository<Contestacao, Long> {

    boolean existsByNotificacaoId(Long notificacaoId);

    Optional<Contestacao> findByNotificacaoId(Long notificacaoId);
}
