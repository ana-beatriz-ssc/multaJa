package br.com.multaja.notificacao.entity;

import br.com.multaja.api.enums.StatusNotificacao;
import br.com.multaja.api.enums.TipoInfracao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "notificacao")
public class Notificacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "unidade_id", nullable = false)
    private Long unidadeId;

    @Column(name = "unidade_identificacao", nullable = false, length = 120)
    private String unidadeIdentificacao;

    @Column(name = "proprietario_id", nullable = false)
    private Long proprietarioId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_infracao", nullable = false, length = 20)
    private TipoInfracao tipoInfracao;

    @Column(nullable = false, length = 2000)
    private String descricao;

    @Column(name = "data_ocorrencia", nullable = false)
    private LocalDate dataOcorrencia;

    @Column(name = "data_registro", nullable = false)
    private OffsetDateTime dataRegistro;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusNotificacao status;

    protected Notificacao() {
    }

    public Notificacao(Long unidadeId, String unidadeIdentificacao, Long proprietarioId, TipoInfracao tipoInfracao,
                       String descricao, LocalDate dataOcorrencia, OffsetDateTime dataRegistro,
                       StatusNotificacao status) {
        this.unidadeId = unidadeId;
        this.unidadeIdentificacao = unidadeIdentificacao;
        this.proprietarioId = proprietarioId;
        this.tipoInfracao = tipoInfracao;
        this.descricao = descricao;
        this.dataOcorrencia = dataOcorrencia;
        this.dataRegistro = dataRegistro;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public Long getUnidadeId() {
        return unidadeId;
    }

    public String getUnidadeIdentificacao() {
        return unidadeIdentificacao;
    }

    public Long getProprietarioId() {
        return proprietarioId;
    }

    public TipoInfracao getTipoInfracao() {
        return tipoInfracao;
    }

    public String getDescricao() {
        return descricao;
    }

    public LocalDate getDataOcorrencia() {
        return dataOcorrencia;
    }

    public OffsetDateTime getDataRegistro() {
        return dataRegistro;
    }

    public StatusNotificacao getStatus() {
        return status;
    }

    public void setStatus(StatusNotificacao status) {
        this.status = status;
    }

    public void atualizarDados(Long unidadeId, String unidadeIdentificacao, Long proprietarioId,
                               TipoInfracao tipoInfracao, String descricao, LocalDate dataOcorrencia) {
        this.unidadeId = unidadeId;
        this.unidadeIdentificacao = unidadeIdentificacao;
        this.proprietarioId = proprietarioId;
        this.tipoInfracao = tipoInfracao;
        this.descricao = descricao;
        this.dataOcorrencia = dataOcorrencia;
    }
}
