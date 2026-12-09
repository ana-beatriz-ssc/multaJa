import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeNotificacao, Carregando, Erro, Layout, Vazio } from '../componentes';
import { formatarData, rotuloTipo } from '../formatos';
import type { Notificacao } from '../tipos';

export default function ProprietarioNotificacoes() {
  const [notificacoes, setNotificacoes] = useState<Notificacao[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erro, setErro] = useState('');

  const carregar = useCallback(async () => {
    setCarregando(true);
    setErro('');
    try {
      setNotificacoes(await api.listarNotificacoes());
    } catch (e) {
      setErro(mensagemDeErro(e));
    } finally {
      setCarregando(false);
    }
  }, []);

  useEffect(() => {
    carregar();
  }, [carregar]);

  return (
    <Layout>
      <div className="pagina-topo">
        <div>
          <p className="sobretitulo">Área do proprietário</p>
          <h1>Minhas notificações</h1>
          <p className="descricao-pagina">Notificações registradas para as suas unidades.</p>
        </div>
      </div>
      {carregando ? (
        <Carregando mensagem="Carregando suas notificações…" />
      ) : erro ? (
        <Erro mensagem={erro} aoTentarNovamente={carregar} />
      ) : notificacoes.length === 0 ? (
        <Vazio titulo="Nenhuma notificação" mensagem="Não há notificações registradas para as suas unidades." />
      ) : (
        <ul className="lista-cartoes">
          {notificacoes.map((n) => (
            <li key={n.id}>
              <Link to={`/minhas-notificacoes/${n.id}`} className="cartao">
                <div className="cartao-topo">
                  <span className="cartao-unidade">{n.unidadeIdentificacao}</span>
                  <BadgeNotificacao status={n.status} />
                </div>
                <p className="cartao-meta">
                  {rotuloTipo[n.tipoInfracao]} <span aria-hidden="true">·</span> {formatarData(n.dataOcorrencia)}
                </p>
                <p className="cartao-descricao">{n.descricao}</p>
              </Link>
            </li>
          ))}
        </ul>
      )}
    </Layout>
  );
}
