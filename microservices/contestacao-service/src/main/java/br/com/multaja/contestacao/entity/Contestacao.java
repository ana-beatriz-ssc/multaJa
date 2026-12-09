package br.com.multaja.contestacao.entity;

import br.com.multaja.api.enums.StatusContestacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "contestacao")
public class Contestacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "notificacao_id", nullable = false, unique = true)
    private Long notificacaoId;

    @Column(name = "proprietario_id", nullable = false)
    private Long proprietarioId;

    @Column(nullable = false, length = 4000)
    private String texto;

    @Column(name = "data_envio", nullable = false)
    private OffsetDateTime dataEnvio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatusContestacao status;

    @Column(length = 2000)
    private String justificativa;

    @Column(name = "data_resposta")
    private OffsetDateTime dataResposta;

    protected Contestacao() {
    }

    public Contestacao(Long notificacaoId, Long proprietarioId, String texto, OffsetDateTime dataEnvio,
                       StatusContestacao status) {
        this.notificacaoId = notificacaoId;
        this.proprietarioId = proprietarioId;
        this.texto = texto;
        this.dataEnvio = dataEnvio;
        this.status = status;
    }

    public void responder(StatusContestacao novoStatus, String justificativa, OffsetDateTime dataResposta) {
        this.status = novoStatus;
        this.justificativa = justificativa;
        this.dataResposta = dataResposta;
    }

    public Long getId() {
        return id;
    }

    public Long getNotificacaoId() {
        return notificacaoId;
    }

    public Long getProprietarioId() {
        return proprietarioId;
    }

    public String getTexto() {
        return texto;
    }

    public OffsetDateTime getDataEnvio() {
        return dataEnvio;
    }

    public StatusContestacao getStatus() {
        return status;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public OffsetDateTime getDataResposta() {
        return dataResposta;
    }
}
