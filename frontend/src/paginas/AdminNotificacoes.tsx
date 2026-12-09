import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeNotificacao, Carregando, Destaque, Erro, Layout, Resumo, Saudacao, Vazio } from '../componentes';
import { formatarData, rotuloStatusNotificacao, rotuloTipo } from '../formatos';
import { IconeBalao, IconeBusca, IconeCheck, IconeMais, IconeRelogio, IconeTipo } from '../icones';
import type { Notificacao, StatusNotificacao, Unidade } from '../tipos';

const STATUS: StatusNotificacao[] = ['PENDENTE', 'CONTESTADA', 'ENCERRADA'];

function corresponde(n: Notificacao, busca: string): boolean {
  const termo = busca.trim().toLowerCase();
  if (!termo) return true;
  return [n.unidadeIdentificacao, n.descricao, rotuloTipo[n.tipoInfracao], `${n.id}`].some((campo) =>
    campo.toLowerCase().includes(termo),
  );
}

export default function AdminNotificacoes() {
  const navegar = useNavigate();
  const localizacao = useLocation();
  const [aviso] = useState((localizacao.state as { aviso?: string } | null)?.aviso ?? '');
  const [unidades, setUnidades] = useState<Unidade[]>([]);
  const [unidadeId, setUnidadeId] = useState('');
  const [status, setStatus] = useState<StatusNotificacao | ''>('');
  const [busca, setBusca] = useState('');
  const [notificacoes, setNotificacoes] = useState<Notificacao[]>([]);
  const [todas, setTodas] = useState<Notificacao[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  // o aviso (ex.: notificacao excluida) aparece uma vez; limpar o state evita repeti-lo ao recarregar
  useEffect(() => {
    if (aviso) navegar(localizacao.pathname, { replace: true, state: null });
  }, [aviso, localizacao.pathname, navegar]);

  useEffect(() => {
    api.listarUnidades().then(setUnidades).catch(() => setUnidades([]));
  }, []);

  const carregar = useCallback(async () => {
    setCarregando(true);
    setErro('');
    try {
      // os filtros sao aplicados no servidor; a lista completa alimenta apenas o resumo
      const semFiltro = unidadeId === '' && status === '';
      const [filtradas, completas] = await Promise.all([
        api.listarNotificacoes({ unidadeId, status }),
        semFiltro ? Promise.resolve(null) : api.listarNotificacoes(),
      ]);
      setNotificacoes(filtradas);
      setTodas(completas ?? filtradas);
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setCarregando(false);
    }
  }, [unidadeId, status]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const contagem = useMemo(() => {
    const total = { PENDENTE: 0, CONTESTADA: 0, ENCERRADA: 0 } as Record<StatusNotificacao, number>;
    todas.forEach((n) => total[n.status]++);
    return total;
  }, [todas]);

  const visiveis = useMemo(() => notificacoes.filter((n) => corresponde(n, busca)), [notificacoes, busca]);
  const filtrando = unidadeId !== '' || status !== '' || busca.trim() !== '';

  function limparFiltros() {
    setUnidadeId('');
    setStatus('');
    setBusca('');
  }

  const abertas = contagem.CONTESTADA;

  return (
    <Layout>
      <Saudacao
        titulo="Notificações do condomínio"
        descricao="Registre infrações, acompanhe o histórico e analise as contestações dos proprietários."
        acao={
          <Link to="/admin/notificacoes/nova" className="botao botao-primario botao-topo">
            <IconeMais tamanho={18} />
            Nova notificação
          </Link>
        }
      />

      {aviso && (
        <div className="alerta alerta-sucesso" role="status">
          <p>{aviso}</p>
        </div>
      )}

      {!carregando && !erro && (
        <>
          <Destaque icone={<IconeBalao />} aoClicar={abertas > 0 ? () => setStatus('CONTESTADA') : undefined}>
            {abertas === 0
              ? 'Nenhuma contestação aguardando análise.'
              : abertas === 1
                ? 'Você tem 1 contestação aguardando análise'
                : `Você tem ${abertas} contestações aguardando análise`}
          </Destaque>
          <Resumo
            itens={[
              { rotulo: 'Pendentes', valor: contagem.PENDENTE, classe: 'resumo-pendente', icone: <IconeRelogio /> },
              { rotulo: 'Contestadas', valor: contagem.CONTESTADA, classe: 'resumo-contestada', icone: <IconeBalao /> },
              { rotulo: 'Encerradas', valor: contagem.ENCERRADA, classe: 'resumo-encerrada', icone: <IconeCheck /> },
            ]}
          />
        </>
      )}

      <div className="filtros">
        <label className="busca">
          <IconeBusca tamanho={18} />
          <input
            type="search"
            value={busca}
            onChange={(e) => setBusca(e.target.value)}
            placeholder="Buscar por unidade, tipo ou descrição"
            aria-label="Buscar notificações"
          />
        </label>
        <select className="seletor" value={unidadeId} onChange={(e) => setUnidadeId(e.target.value)} aria-label="Filtrar por unidade">
          <option value="">Todas as unidades</option>
          {unidades.map((unidade) => (
            <option key={unidade.id} value={unidade.id}>
              {unidade.identificacao}
            </option>
          ))}
        </select>
      </div>

      <div className="chips" role="group" aria-label="Filtrar por status">
        <button type="button" className={`chip ${status === '' ? 'chip-ativo' : ''}`} aria-pressed={status === ''} onClick={() => setStatus('')}>
          Todos
        </button>
        {STATUS.map((item) => (
          <button
            key={item}
            type="button"
            className={`chip chip-${item.toLowerCase()} ${status === item ? 'chip-ativo' : ''}`}
            aria-pressed={status === item}
            onClick={() => setStatus(item)}
          >
            <span className="ponto" aria-hidden="true" />
            {rotuloStatusNotificacao[item]}
          </button>
        ))}
        {filtrando && (
          <button type="button" className="chip chip-limpar" onClick={limparFiltros}>
            Limpar filtros
          </button>
        )}
      </div>

      {carregando ? (
        <Carregando mensagem="Carregando notificações…" />
      ) : erro ? (
        <Erro mensagem={erro} aoTentarNovamente={carregar} />
      ) : visiveis.length === 0 ? (
        <Vazio
          titulo="Nenhuma notificação encontrada"
          mensagem={filtrando ? 'Ajuste os filtros para ver outros resultados.' : 'As notificações registradas aparecerão aqui.'}
        />
      ) : (
        <div className="tabela-envoltorio">
          <table className="tabela">
            <thead>
              <tr>
                <th>Unidade</th>
                <th>Tipo</th>
                <th>Data da ocorrência</th>
                <th>Status</th>
                <th>Contestação</th>
              </tr>
            </thead>
            <tbody>
              {visiveis.map((n) => (
                <tr key={n.id} className="linha-clicavel" onClick={() => navegar(`/admin/notificacoes/${n.id}`)}>
                  <td data-rotulo="Unidade" className="celula-unidade">
                    <span className={`icone-tipo icone-tipo-${n.tipoInfracao.toLowerCase()}`}>
                      <IconeTipo tipo={n.tipoInfracao} tamanho={18} />
                    </span>
                    <Link to={`/admin/notificacoes/${n.id}`} onClick={(e) => e.stopPropagation()} className="link-forte">
                      {n.unidadeIdentificacao}
                    </Link>
                  </td>
                  <td data-rotulo="Tipo">{rotuloTipo[n.tipoInfracao]}</td>
                  <td data-rotulo="Data da ocorrência">{formatarData(n.dataOcorrencia)}</td>
                  <td data-rotulo="Status">
                    <BadgeNotificacao status={n.status} />
                  </td>
                  <td data-rotulo="Contestação">
                    {n.contestacaoAberta ? (
                      <span className="indicador-aberta">
                        <span className="ponto" aria-hidden="true" />
                        Contestação aberta
                      </span>
                    ) : (
                      <span className="texto-suave">—</span>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </Layout>
  );
}
