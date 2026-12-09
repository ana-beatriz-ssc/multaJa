import { useEffect, useRef, type ReactNode } from 'react';
import { Link } from 'react-router-dom';
import { rotuloPerfil, rotuloStatusContestacao, rotuloStatusNotificacao } from './formatos';
import { rotaInicial, useSessao } from './sessao';
import { BotaoTema } from './tema';
import type { StatusContestacao, StatusNotificacao } from './tipos';

export function Layout({ children }: { children: ReactNode }) {
  const { usuario, sair } = useSessao();
  return (
    <div className="app">
      <header className="cabecalho">
        <div className="cabecalho-conteudo">
          <Link to={usuario ? rotaInicial(usuario.perfil) : '/login'} className="marca">
            MultaJá
          </Link>
          <div className="cabecalho-acoes">
            {usuario && (
              <div className="usuario">
                <span className="usuario-nome">{usuario.nome}</span>
                <span className="usuario-perfil">{rotuloPerfil[usuario.perfil]}</span>
              </div>
            )}
            <BotaoTema />
            <button type="button" className="botao botao-discreto" onClick={sair}>
              Sair
            </button>
          </div>
        </div>
      </header>
      <main className="conteudo">{children}</main>
    </div>
  );
}

export function BadgeNotificacao({ status }: { status: StatusNotificacao }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{rotuloStatusNotificacao[status]}</span>;
}

export function BadgeContestacao({ status }: { status: StatusContestacao }) {
  return <span className={`badge badge-${status.toLowerCase()}`}>{rotuloStatusContestacao[status]}</span>;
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
      <svg viewBox="0 0 24 24" width="16" height="16" aria-hidden="true">
        <path d="M15 6l-6 6 6 6" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      {rotulo}
    </Link>
  );
}
