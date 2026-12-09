import { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { BadgeNotificacao, Carregando, Destaque, Erro, Layout, Resumo, Saudacao, Vazio } from '../componentes';
import { formatarData, formatarDataHora, rotuloTipo } from '../formatos';
import { IconeAlerta, IconeBalao, IconeCalendario, IconeCheck, IconeRelogio, IconeSeta, IconeTipo } from '../icones';
import type { Notificacao } from '../tipos';

function podeContestar(n: Notificacao): boolean {
  return n.status === 'PENDENTE' && Date.now() <= new Date(n.prazoContestacao).getTime();
}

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

  const contestaveis = useMemo(() => notificacoes.filter(podeContestar).length, [notificacoes]);
  const contagem = useMemo(
    () => ({
      pendentes: notificacoes.filter((n) => n.status === 'PENDENTE').length,
      contestadas: notificacoes.filter((n) => n.status === 'CONTESTADA').length,
      encerradas: notificacoes.filter((n) => n.status === 'ENCERRADA').length,
    }),
    [notificacoes],
  );

  return (
    <Layout>
      <Saudacao titulo="Suas notificações" descricao="Acompanhe as notificações das suas unidades e conteste dentro do prazo." />
      {carregando ? (
        <Carregando mensagem="Carregando suas notificações…" />
      ) : erro ? (
        <Erro mensagem={erro} aoTentarNovamente={carregar} />
      ) : notificacoes.length === 0 ? (
        <Vazio titulo="Nenhuma notificação" mensagem="Não há notificações registradas para as suas unidades." />
      ) : (
        <>
          <Destaque icone={<IconeAlerta />}>
            {contestaveis === 0
              ? 'Nenhuma notificação aguardando contestação.'
              : contestaveis === 1
                ? 'Você tem 1 notificação que ainda pode ser contestada'
                : `Você tem ${contestaveis} notificações que ainda podem ser contestadas`}
          </Destaque>
          <Resumo
            itens={[
              { rotulo: 'Pendentes', valor: contagem.pendentes, classe: 'resumo-pendente', icone: <IconeRelogio /> },
              { rotulo: 'Contestadas', valor: contagem.contestadas, classe: 'resumo-contestada', icone: <IconeBalao /> },
              { rotulo: 'Encerradas', valor: contagem.encerradas, classe: 'resumo-encerrada', icone: <IconeCheck /> },
            ]}
          />
          <h2 className="secao-titulo">Notificações recebidas</h2>
          <ul className="lista-cartoes">
            {notificacoes.map((n) => (
              <li key={n.id}>
                <Link to={`/minhas-notificacoes/${n.id}`} className="cartao">
                  <div className={`cartao-capa capa-${n.tipoInfracao.toLowerCase()}`}>
                    <span className="cartao-capa-icone">
                      <IconeTipo tipo={n.tipoInfracao} tamanho={30} />
                    </span>
                    <BadgeNotificacao status={n.status} />
                  </div>
                  <div className="cartao-corpo">
                    <span className={`etiqueta icone-tipo-${n.tipoInfracao.toLowerCase()}`}>{rotuloTipo[n.tipoInfracao]}</span>
                    <span className="cartao-unidade">{n.unidadeIdentificacao}</span>
                    <p className="cartao-descricao">{n.descricao}</p>
                    <p className="cartao-meta">
                      <IconeCalendario tamanho={16} />
                      Ocorrência em {formatarData(n.dataOcorrencia)}
                    </p>
                    {podeContestar(n) && (
                      <p className="cartao-meta">
                        <IconeRelogio tamanho={16} />
                        Contestar até {formatarDataHora(n.prazoContestacao)}
                      </p>
                    )}
                    <span className="botao botao-primario cartao-acao">
                      Ver detalhes
                      <IconeSeta tamanho={18} />
                    </span>
                  </div>
                </Link>
              </li>
            ))}
          </ul>
        </>
      )}
    </Layout>
  );
}
