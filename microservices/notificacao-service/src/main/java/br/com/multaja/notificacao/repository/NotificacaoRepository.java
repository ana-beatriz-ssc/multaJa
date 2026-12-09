package br.com.multaja.notificacao.repository;

import br.com.multaja.notificacao.entity.Notificacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long>, JpaSpecificationExecutor<Notificacao> {

    // trava a linha ate o fim da transacao: edicao, exclusao e mudanca de status nao se atropelam
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from Notificacao n where n.id = :id")
    Optional<Notificacao> buscarParaAlteracao(@Param("id") Long id);
}
