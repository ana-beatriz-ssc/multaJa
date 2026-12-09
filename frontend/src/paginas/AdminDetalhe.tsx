import { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeContestacao, Campo, Carregando, Dado, DialogoConfirmacao, Erro, Layout, LinkVoltar } from '../componentes';
import { formatarDataHora } from '../formatos';
import type { Contestacao, Decisao, Notificacao } from '../tipos';
import DadosNotificacao from './DadosNotificacao';

export default function AdminDetalhe() {
  const { id = '' } = useParams();
  const [notificacao, setNotificacao] = useState<Notificacao | null>(null);
  const [contestacao, setContestacao] = useState<Contestacao | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [justificativa, setJustificativa] = useState('');
  const [erroJustificativa, setErroJustificativa] = useState('');
  const [decisao, setDecisao] = useState<Decisao | null>(null);
  const [processando, setProcessando] = useState(false);
  const [erroAcao, setErroAcao] = useState('');
  const [sucesso, setSucesso] = useState('');

  const carregar = useCallback(async () => {
    setCarregando(true);
    setErro('');
    try {
      const [dadosNotificacao, dadosContestacao] = await Promise.all([api.buscarNotificacao(id), api.buscarContestacao(id)]);
      setNotificacao(dadosNotificacao);
      setContestacao(dadosContestacao);
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setCarregando(false);
    }
  }, [id]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const cancelar = useCallback(() => setDecisao(null), []);

  function solicitar(escolha: Decisao) {
    setErroAcao('');
    setSucesso('');
    if (escolha === 'REJEITAR' && !justificativa.trim()) {
      setErroJustificativa('Informe a justificativa para rejeitar a contestação.');
      return;
    }
    setErroJustificativa('');
    setDecisao(escolha);
  }

  async function confirmar() {
    if (!contestacao || !decisao) return;
    setProcessando(true);
    try {
      await api.responderContestacao(contestacao.id, decisao, justificativa.trim() || undefined);
      setSucesso(
        decisao === 'ACEITAR'
          ? 'Contestação aceita. A notificação foi encerrada.'
          : 'Contestação rejeitada. A notificação foi encerrada.',
      );
      setJustificativa('');
      setDecisao(null);
      await carregar();
    } catch (e) {
      setErroAcao(mensagemDeErro(e));
      setDecisao(null);
    } finally {
      setProcessando(false);
    }
  }

  return (
    <Layout>
      <LinkVoltar para="/admin/notificacoes" rotulo="Voltar às notificações" />
      {carregando ? (
        <Carregando mensagem="Carregando notificação…" />
      ) : erro || !notificacao ? (
        <Erro mensagem={erro || 'Notificação não encontrada.'} aoTentarNovamente={carregar} />
      ) : (
        <>
          <div className="pagina-topo">
            <div>
              <p className="sobretitulo">Notificação nº {notificacao.id}</p>
              <h1>{notificacao.unidadeIdentificacao}</h1>
            </div>
          </div>
          {sucesso && (
            <div className="alerta alerta-sucesso" role="status">
              <p>{sucesso}</p>
            </div>
          )}
          <div className="detalhe-grade">
            <DadosNotificacao notificacao={notificacao} />
            <section className="painel">
              <div className="painel-topo">
                <h2>Contestação</h2>
                {contestacao && <BadgeContestacao status={contestacao.status} />}
              </div>
              {!contestacao ? (
                <p className="texto-suave">Nenhuma contestação foi enviada para esta notificação.</p>
              ) : (
                <>
                  <dl className="dados">
                    <Dado rotulo="Data de envio">{formatarDataHora(contestacao.dataEnvio)}</Dado>
                    {contestacao.dataResposta && (
                      <Dado rotulo="Data da análise">{formatarDataHora(contestacao.dataResposta)}</Dado>
                    )}
                  </dl>
                  <div className="bloco-texto">
                    <p className="campo-rotulo">Texto do proprietário</p>
                    <p className="texto-longo citacao">{contestacao.texto}</p>
                  </div>
                  {contestacao.justificativa && (
                    <div className="bloco-texto">
                      <p className="campo-rotulo">Justificativa da administração</p>
                      <p className="texto-longo">{contestacao.justificativa}</p>
                    </div>
                  )}
                  {contestacao.status === 'AGUARDANDO_ANALISE' && (
                    <div className="analise">
                      <Campo rotulo="Justificativa (obrigatória para rejeitar)" erro={erroJustificativa}>
                        <textarea
                          rows={4}
                          maxLength={2000}
                          value={justificativa}
                          onChange={(e) => setJustificativa(e.target.value)}
                          aria-invalid={!!erroJustificativa}
                          placeholder="Explique o motivo da decisão."
                        />
                      </Campo>
                      {erroAcao && <Erro mensagem={erroAcao} />}
                      <div className="acoes-formulario">
                        <button type="button" className="botao botao-perigo-contorno" onClick={() => solicitar('REJEITAR')}>
                          Rejeitar contestação
                        </button>
                        <button type="button" className="botao botao-primario" onClick={() => solicitar('ACEITAR')}>
                          Aceitar contestação
                        </button>
                      </div>
                    </div>
                  )}
                </>
              )}
            </section>
          </div>
          {decisao && (
            <DialogoConfirmacao
              titulo={decisao === 'ACEITAR' ? 'Aceitar contestação?' : 'Rejeitar contestação?'}
              mensagem={
                decisao === 'ACEITAR'
                  ? 'A contestação será marcada como Aceita e a notificação será encerrada. Esta ação não pode ser desfeita.'
                  : 'A contestação será marcada como Rejeitada com a justificativa informada e a notificação será encerrada. Esta ação não pode ser desfeita.'
              }
              rotuloConfirmar={decisao === 'ACEITAR' ? 'Aceitar' : 'Rejeitar'}
              perigo={decisao === 'REJEITAR'}
              processando={processando}
              aoConfirmar={confirmar}
              aoCancelar={cancelar}
            />
          )}
        </>
      )}
    </Layout>
  );
}
