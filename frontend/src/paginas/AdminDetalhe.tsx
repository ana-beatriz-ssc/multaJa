import { useCallback, useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeContestacao, Campo, Carregando, Dado, DialogoConfirmacao, Erro, Layout, LinkVoltar } from '../componentes';
import { formatarDataHora } from '../formatos';
import type { Contestacao, Decisao, Notificacao } from '../tipos';
import DadosNotificacao from './DadosNotificacao';

export default function AdminDetalhe() {
  const { id = '' } = useParams();
  const navegar = useNavigate();
  const localizacao = useLocation();
  const avisoRecebido = (localizacao.state as { aviso?: string } | null)?.aviso ?? '';
  const [notificacao, setNotificacao] = useState<Notificacao | null>(null);
  const [contestacao, setContestacao] = useState<Contestacao | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [justificativa, setJustificativa] = useState('');
  const [erroJustificativa, setErroJustificativa] = useState('');
  const [decisao, setDecisao] = useState<Decisao | null>(null);
  const [processando, setProcessando] = useState(false);
  const [erroAcao, setErroAcao] = useState('');
  const [sucesso, setSucesso] = useState(avisoRecebido);
  const [confirmandoExclusao, setConfirmandoExclusao] = useState(false);
  const [erroExclusao, setErroExclusao] = useState('');

  // o aviso vindo da edicao aparece uma vez; limpar o state evita repeti-lo ao recarregar a pagina
  useEffect(() => {
    if (avisoRecebido) navegar(localizacao.pathname, { replace: true, state: null });
  }, [avisoRecebido, localizacao.pathname, navegar]);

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
  const cancelarExclusao = useCallback(() => setConfirmandoExclusao(false), []);

  async function excluir() {
    if (!notificacao) return;
    setProcessando(true);
    try {
      await api.excluirNotificacao(notificacao.id);
      navegar('/admin/notificacoes', {
        replace: true,
        state: { aviso: `Notificação nº ${notificacao.id} excluída.` },
      });
    } catch (e) {
      setErroExclusao(mensagemDeErro(e));
      setConfirmandoExclusao(false);
      setProcessando(false);
    }
  }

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
            {notificacao.status === 'PENDENTE' && (
              <div className="acoes-formulario">
                <button
                  type="button"
                  className="botao botao-perigo-contorno"
                  onClick={() => {
                    setErroExclusao('');
                    setSucesso('');
                    setConfirmandoExclusao(true);
                  }}
                >
                  Excluir
                </button>
                <Link to={`/admin/notificacoes/${notificacao.id}/editar`} className="botao botao-discreto">
                  Editar
                </Link>
              </div>
            )}
          </div>
          {erroExclusao && <Erro mensagem={erroExclusao} />}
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
          {confirmandoExclusao && (
            <DialogoConfirmacao
              titulo="Excluir notificação?"
              mensagem={`A notificação nº ${notificacao.id} será removida e o proprietário deixará de vê-la. Esta ação não pode ser desfeita.`}
              rotuloConfirmar="Excluir"
              perigo
              processando={processando}
              aoConfirmar={excluir}
              aoCancelar={cancelarExclusao}
            />
          )}
        </>
      )}
    </Layout>
  );
}
