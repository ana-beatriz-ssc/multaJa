import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeNotificacao, Carregando, Erro, Layout, Vazio } from '../componentes';
import { formatarData, rotuloStatusNotificacao, rotuloTipo } from '../formatos';
import type { Notificacao, StatusNotificacao, Unidade } from '../tipos';

const STATUS: StatusNotificacao[] = ['PENDENTE', 'CONTESTADA', 'ENCERRADA'];

export default function AdminNotificacoes() {
  const navegar = useNavigate();
  const [unidades, setUnidades] = useState<Unidade[]>([]);
  const [unidadeId, setUnidadeId] = useState('');
  const [status, setStatus] = useState<StatusNotificacao | ''>('');
  const [notificacoes, setNotificacoes] = useState<Notificacao[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  useEffect(() => {
    api.listarUnidades().then(setUnidades).catch(() => setUnidades([]));
  }, []);

  const carregar = useCallback(async () => {
    setCarregando(true);
    setErro('');
    try {
      setNotificacoes(await api.listarNotificacoes({ unidadeId, status }));
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setCarregando(false);
    }
  }, [unidadeId, status]);

  useEffect(() => {
    carregar();
  }, [carregar]);

  const filtrando = unidadeId !== '' || status !== '';

  function limparFiltros() {
    setUnidadeId('');
    setStatus('');
  }

  return (
    <Layout>
      <div className="pagina-topo">
        <div>
          <p className="sobretitulo">Administração</p>
          <h1>Notificações</h1>
          <p className="descricao-pagina">Histórico completo de notificações registradas no condomínio.</p>
        </div>
        <Link to="/admin/notificacoes/nova" className="botao botao-primario">
          Nova notificação
        </Link>
      </div>

      <div className="filtros">
        <label className="campo">
          <span className="campo-rotulo">Unidade</span>
          <select value={unidadeId} onChange={(e) => setUnidadeId(e.target.value)}>
            <option value="">Todas as unidades</option>
            {unidades.map((unidade) => (
              <option key={unidade.id} value={unidade.id}>
                {unidade.identificacao}
              </option>
            ))}
          </select>
        </label>
        <label className="campo">
          <span className="campo-rotulo">Status</span>
          <select value={status} onChange={(e) => setStatus(e.target.value as StatusNotificacao | '')}>
            <option value="">Todos os status</option>
            {STATUS.map((item) => (
              <option key={item} value={item}>
                {rotuloStatusNotificacao[item]}
              </option>
            ))}
          </select>
        </label>
        {filtrando && (
          <button type="button" className="botao botao-discreto" onClick={limparFiltros}>
            Limpar filtros
          </button>
        )}
      </div>

      {carregando ? (
        <Carregando mensagem="Carregando notificações…" />
      ) : erro ? (
        <Erro mensagem={erro} aoTentarNovamente={carregar} />
      ) : notificacoes.length === 0 ? (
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
              {notificacoes.map((n) => (
                <tr key={n.id} className="linha-clicavel" onClick={() => navegar(`/admin/notificacoes/${n.id}`)}>
                  <td data-rotulo="Unidade">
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
