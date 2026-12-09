package br.com.multaja.contestacao.repository;

import br.com.multaja.contestacao.entity.Contestacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ContestacaoRepository extends JpaRepository<Contestacao, Long> {

    boolean existsByNotificacaoId(Long notificacaoId);

    Optional<Contestacao> findByNotificacaoId(Long notificacaoId);

    // bloqueia a linha ate o fim da transacao: duas respostas simultaneas nao podem decidir a mesma contestacao
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Contestacao c where c.id = :id")
    Optional<Contestacao> findByIdParaAtualizacao(@Param("id") Long id);
}
