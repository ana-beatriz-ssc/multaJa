import { useEffect, useRef, type ReactNode } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { rotuloPerfil, rotuloStatusContestacao, rotuloStatusNotificacao } from './formatos';
import { IconeLista, IconeMais, IconeSair, IconeSeta, IconeVoltar } from './icones';
import { rotaInicial, useSessao } from './sessao';
import { BotaoTema } from './tema';
import type { Perfil, StatusContestacao, StatusNotificacao } from './tipos';

function iniciais(nome: string): string {
  const partes = nome.trim().split(/\s+/);
  const primeira = partes[0]?.[0] ?? '';
  const ultima = partes.length > 1 ? partes[partes.length - 1][0] : '';
  return (primeira + ultima).toUpperCase();
}

export function primeiroNome(nome: string): string {
  return nome.trim().split(/\s+/)[0] ?? nome;
}

export function Avatar({ nome }: { nome: string }) {
  return (
    <span className="avatar" aria-hidden="true">
      {iniciais(nome)}
    </span>
  );
}

interface ItemNavegacao {
  para: string;
  rotulo: string;
  icone: ReactNode;
  exato?: boolean;
}

function itensNavegacao(perfil: Perfil): ItemNavegacao[] {
  if (perfil === 'ADMIN') {
    return [
      { para: '/admin/notificacoes', rotulo: 'Notificações', icone: <IconeLista />, exato: true },
      { para: '/admin/notificacoes/nova', rotulo: 'Nova', icone: <IconeMais /> },
    ];
  }
  return [{ para: '/minhas-notificacoes', rotulo: 'Notificações', icone: <IconeLista /> }];
}

export function Layout({ children }: { children: ReactNode }) {
  const { usuario, sair } = useSessao();
  const { pathname } = useLocation();
  const itens = usuario ? itensNavegacao(usuario.perfil) : [];

  // em /admin/notificacoes/12 a aba ativa continua sendo a lista; so "nova" tem rota propria
  const ativo = (item: ItemNavegacao) =>
    item.exato ? pathname === item.para || /^\/admin\/notificacoes\/\d+$/.test(pathname) : pathname.startsWith(item.para);

  return (
    <div className="app">
      <header className="cabecalho">
        <div className="cabecalho-conteudo">
          <Link to={usuario ? rotaInicial(usuario.perfil) : '/login'} className="marca">
            <span className="marca-simbolo" aria-hidden="true">M</span>
            MultaJá
          </Link>
          <nav className="navegacao-topo" aria-label="Navegação principal">
            {itens.map((item) => (
              <Link key={item.para} to={item.para} className={`aba ${ativo(item) ? 'aba-ativa' : ''}`} aria-current={ativo(item) ? 'page' : undefined}>
                {item.icone}
                {item.rotulo}
              </Link>
            ))}
          </nav>
          <div className="cabecalho-acoes">
            <BotaoTema />
            {usuario && (
              <div className="usuario">
                <Avatar nome={usuario.nome} />
                <span className="usuario-textos">
                  <span className="usuario-nome">{usuario.nome}</span>
                  <span className="usuario-perfil">{rotuloPerfil[usuario.perfil]}</span>
                </span>
              </div>
            )}
            <button type="button" className="botao-icone" onClick={sair} aria-label="Sair" title="Sair">
              <IconeSair />
            </button>
          </div>
        </div>
      </header>
      <main className="conteudo">{children}</main>
      {usuario && (
        <nav className="navegacao-inferior" aria-label="Navegação">
          {itens.map((item) => (
            <Link key={item.para} to={item.para} className={`item-navegacao ${ativo(item) ? 'item-ativo' : ''}`} aria-current={ativo(item) ? 'page' : undefined}>
              {item.icone}
              <span className="rotulo-navegacao">{item.rotulo}</span>
            </Link>
          ))}
          <BotaoTema className="item-navegacao" />
          <button type="button" className="item-navegacao" onClick={sair}>
            <IconeSair />
            <span className="rotulo-navegacao">Sair</span>
          </button>
        </nav>
      )}
    </div>
  );
}

export function Saudacao({ titulo, descricao, acao }: { titulo: string; descricao?: string; acao?: ReactNode }) {
  const { usuario } = useSessao();
  return (
    <div className="saudacao">
      <div className="saudacao-textos">
        {usuario && <p className="saudacao-ola">Olá, {primeiroNome(usuario.nome)}</p>}
        <h1>{titulo}</h1>
        {descricao && <p className="descricao-pagina">{descricao}</p>}
      </div>
      {acao}
    </div>
  );
}

export function Destaque({ icone, children, aoClicar }: { icone: ReactNode; children: ReactNode; aoClicar?: () => void }) {
  const conteudo = (
    <>
      <span className="destaque-icone">{icone}</span>
      <span className="destaque-texto">{children}</span>
      {aoClicar && (
        <span className="destaque-seta">
          <IconeSeta />
        </span>
      )}
    </>
  );
  return aoClicar ? (
    <button type="button" className="destaque" onClick={aoClicar}>
      {conteudo}
    </button>
  ) : (
    <div className="destaque">{conteudo}</div>
  );
}

export function Resumo({ itens }: { itens: { rotulo: string; valor: number; classe: string; icone: ReactNode }[] }) {
  return (
    <ul className="resumo">
      {itens.map((item) => (
        <li key={item.rotulo} className={`resumo-item ${item.classe}`}>
          <span className="resumo-icone">{item.icone}</span>
          <span className="resumo-valor">{item.valor}</span>
          <span className="resumo-rotulo">{item.rotulo}</span>
        </li>
      ))}
    </ul>
  );
}

export function BadgeNotificacao({ status }: { status: StatusNotificacao }) {
  return (
    <span className={`badge badge-${status.toLowerCase()}`}>
      <span className="ponto" aria-hidden="true" />
      {rotuloStatusNotificacao[status]}
    </span>
  );
}

export function BadgeContestacao({ status }: { status: StatusContestacao }) {
  return (
    <span className={`badge badge-${status.toLowerCase()}`}>
      <span className="ponto" aria-hidden="true" />
      {rotuloStatusContestacao[status]}
    </span>
  );
}

export function Carregando({ mensagem = 'Carregando…' }: { mensagem?: string }) {
  return (
    <div className="estado" role="status">
      <span className="indicador" aria-hidden="true" />
      <p>{mensagem}</p>
    </div>
  );
}

export function Vazio({ titulo, mensagem }: { titulo: string; mensagem: string }) {
  return (
    <div className="estado">
      <span className="estado-icone" aria-hidden="true">
        <IconeLista tamanho={26} />
      </span>
      <p className="estado-titulo">{titulo}</p>
      <p>{mensagem}</p>
    </div>
  );
}

export function Erro({ mensagem, aoTentarNovamente }: { mensagem: string; aoTentarNovamente?: () => void }) {
  return (
    <div className="alerta alerta-erro" role="alert">
      <p>{mensagem}</p>
      {aoTentarNovamente && (
        <button type="button" className="botao botao-discreto" onClick={aoTentarNovamente}>
          Tentar novamente
        </button>
      )}
    </div>
  );
}

interface PropsConfirmacao {
  titulo: string;
  mensagem: string;
  rotuloConfirmar: string;
  perigo?: boolean;
  processando?: boolean;
  aoConfirmar: () => void;
  aoCancelar: () => void;
}

export function DialogoConfirmacao(props: PropsConfirmacao) {
  const referencia = useRef<HTMLDialogElement>(null);
  const { aoCancelar } = props;

  useEffect(() => {
    const dialogo = referencia.current;
    if (dialogo && !dialogo.open) dialogo.showModal();
    const aoFechar = (evento: Event) => {
      evento.preventDefault();
      aoCancelar();
    };
    dialogo?.addEventListener('cancel', aoFechar);
    return () => dialogo?.removeEventListener('cancel', aoFechar);
  }, [aoCancelar]);

  return (
    <dialog ref={referencia} className="dialogo" aria-labelledby="dialogo-titulo">
      <h2 id="dialogo-titulo">{props.titulo}</h2>
      <p>{props.mensagem}</p>
      <div className="dialogo-acoes">
        <button type="button" className="botao botao-discreto" onClick={props.aoCancelar} disabled={props.processando}>
          Cancelar
        </button>
        <button
          type="button"
          className={`botao ${props.perigo ? 'botao-perigo' : 'botao-primario'}`}
          onClick={props.aoConfirmar}
          disabled={props.processando}
        >
          {props.processando ? 'Enviando…' : props.rotuloConfirmar}
        </button>
      </div>
    </dialog>
  );
}

export function Campo({ rotulo, children, erro }: { rotulo: string; children: ReactNode; erro?: string }) {
  return (
    <label className="campo">
      <span className="campo-rotulo">{rotulo}</span>
      {children}
      {erro && <span className="campo-erro">{erro}</span>}
    </label>
  );
}

export function Dado({ rotulo, children }: { rotulo: string; children: ReactNode }) {
  return (
    <div className="dado">
      <dt>{rotulo}</dt>
      <dd>{children}</dd>
    </div>
  );
}

export function LinkVoltar({ para, rotulo }: { para: string; rotulo: string }) {
  return (
    <Link to={para} className="voltar">
      <span className="voltar-icone">
        <IconeVoltar tamanho={18} />
      </span>
      {rotulo}
    </Link>
  );
}
