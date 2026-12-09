package br.com.multaja.auth.repository;

import br.com.multaja.auth.entity.Unidade;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnidadeRepository extends JpaRepository<Unidade, Long> {

    List<Unidade> findByProprietarioIdOrderByIdAsc(Long proprietarioId);

    List<Unidade> findAllByOrderByIdentificacaoAsc();
}
