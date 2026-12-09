import { useCallback, useEffect, useState, type FormEvent } from 'react';
import { useParams } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeContestacao, Campo, Carregando, Dado, DialogoConfirmacao, Erro, Layout, LinkVoltar } from '../componentes';
import { formatarDataHora } from '../formatos';
import type { Contestacao, Notificacao } from '../tipos';
import DadosNotificacao from './DadosNotificacao';

function motivoBloqueio(notificacao: Notificacao): string | null {
  if (notificacao.status === 'CONTESTADA') return 'Esta notificação já foi contestada e aguarda a análise da administração.';
  if (notificacao.status === 'ENCERRADA') return 'Esta notificação está encerrada e não pode mais ser contestada.';
  if (Date.now() > new Date(notificacao.prazoContestacao).getTime()) {
    return `O prazo para contestação terminou em ${formatarDataHora(notificacao.prazoContestacao)}.`;
  }
  return null;
}

export default function ProprietarioDetalhe() {
  const { id = '' } = useParams();
  const [notificacao, setNotificacao] = useState<Notificacao | null>(null);
  const [contestacao, setContestacao] = useState<Contestacao | null>(null);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');
  const [texto, setTexto] = useState('');
  const [erroTexto, setErroTexto] = useState('');
  const [confirmando, setConfirmando] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const [erroEnvio, setErroEnvio] = useState('');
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

  const cancelar = useCallback(() => setConfirmando(false), []);

  function solicitarEnvio(evento: FormEvent) {
    evento.preventDefault();
    setErroEnvio('');
    if (!texto.trim()) {
      setErroTexto('Escreva o texto da contestação.');
      return;
    }
    setErroTexto('');
    setConfirmando(true);
  }

  async function confirmarEnvio() {
    if (!notificacao) return;
    setEnviando(true);
    try {
      await api.contestar(notificacao.id, texto.trim());
      setTexto('');
      setConfirmando(false);
      setSucesso('Contestação enviada. O resultado da análise aparecerá nesta página.');
      await carregar();
    } catch (e) {
      setErroEnvio(mensagemDeErro(e));
      setConfirmando(false);
    } finally {
      setEnviando(false);
    }
  }

  const bloqueio = notificacao ? motivoBloqueio(notificacao) : null;

  return (
    <Layout>
      <LinkVoltar para="/minhas-notificacoes" rotulo="Voltar às minhas notificações" />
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
              {contestacao ? (
                <>
                  <dl className="dados">
                    <Dado rotulo="Data de envio">{formatarDataHora(contestacao.dataEnvio)}</Dado>
                    {contestacao.dataResposta && (
                      <Dado rotulo="Data da análise">{formatarDataHora(contestacao.dataResposta)}</Dado>
                    )}
                  </dl>
                  <div className="bloco-texto">
                    <p className="campo-rotulo">Seu texto</p>
                    <p className="texto-longo citacao">{contestacao.texto}</p>
                  </div>
                  {contestacao.status === 'AGUARDANDO_ANALISE' ? (
                    <p className="nota">Sua contestação está aguardando a análise da administração.</p>
                  ) : (
                    <div className={`resultado resultado-${contestacao.status.toLowerCase()}`}>
                      <p className="resultado-titulo">
                        {contestacao.status === 'ACEITA' ? 'Contestação aceita' : 'Contestação rejeitada'}
                      </p>
                      {contestacao.justificativa ? (
                        <>
                          <p className="campo-rotulo">Justificativa da administração</p>
                          <p className="texto-longo">{contestacao.justificativa}</p>
                        </>
                      ) : (
                        <p className="texto-suave">A administração não registrou justificativa.</p>
                      )}
                    </div>
                  )}
                </>
              ) : bloqueio ? (
                <p className="nota">{bloqueio}</p>
              ) : (
                <form onSubmit={solicitarEnvio} noValidate className="formulario">
                  <p className="nota">
                    Você pode contestar esta notificação até <strong>{formatarDataHora(notificacao.prazoContestacao)}</strong>.
                    Cada notificação admite uma única contestação.
                  </p>
                  <Campo rotulo="Texto da contestação" erro={erroTexto}>
                    <textarea
                      rows={6}
                      maxLength={4000}
                      value={texto}
                      onChange={(e) => setTexto(e.target.value)}
                      aria-invalid={!!erroTexto}
                      placeholder="Explique por que a notificação deve ser revista."
                    />
                  </Campo>
                  {erroEnvio && <Erro mensagem={erroEnvio} />}
                  <div className="acoes-formulario">
                    <button type="submit" className="botao botao-primario">
                      Enviar contestação
                    </button>
                  </div>
                </form>
              )}
            </section>
          </div>
          {confirmando && (
            <DialogoConfirmacao
              titulo="Enviar contestação?"
              mensagem="Depois de enviada, a contestação não poderá ser alterada e a notificação passará para Contestada."
              rotuloConfirmar="Enviar"
              processando={enviando}
              aoConfirmar={confirmarEnvio}
              aoCancelar={cancelar}
            />
          )}
        </>
      )}
    </Layout>
  );
}
