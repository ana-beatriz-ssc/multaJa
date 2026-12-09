import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { mensagemDeErro } from '../api';
import { rotaInicial, useSessao } from '../sessao';
import { IconeBalao, IconeCadeado, IconeCheck, IconeEmail, IconeLista, IconeOlho, IconeOlhoFechado, IconeSeta } from '../icones';
import { BotaoTema } from '../tema';

const CHAVE_EMAIL_LEMBRADO = 'multaja.email-lembrado';

// emblema do MultaJa: notificacoes empilhadas, a da frente com o selo de conferido
function Emblema() {
  return (
    <svg viewBox="16 6 92 104" width="100%" height="100%" aria-hidden="true">
      <defs>
        <linearGradient id="emblema-fundo" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#ffffff" stopOpacity="0.95" />
          <stop offset="1" stopColor="#c9d8ff" stopOpacity="0.85" />
        </linearGradient>
        <linearGradient id="emblema-meio" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#8fb0ff" />
          <stop offset="1" stopColor="#4f7df8" />
        </linearGradient>
        <linearGradient id="emblema-frente" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#5b88ff" />
          <stop offset="0.6" stopColor="#3b6cf6" />
          <stop offset="1" stopColor="#2340b8" />
        </linearGradient>
        <linearGradient id="emblema-selo" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0" stopColor="#ffffff" />
          <stop offset="1" stopColor="#dce6ff" />
        </linearGradient>
      </defs>
      <rect x="44" y="14" width="50" height="64" rx="12" transform="rotate(14 69 46)" fill="url(#emblema-fundo)" />
      <rect x="34" y="22" width="50" height="64" rx="12" transform="rotate(5 59 54)" fill="url(#emblema-meio)" opacity="0.9" />
      <rect x="24" y="32" width="50" height="64" rx="12" fill="url(#emblema-frente)" />
      <rect x="33" y="46" width="26" height="5" rx="2.5" fill="#fff" opacity="0.9" />
      <rect x="33" y="57" width="32" height="4" rx="2" fill="#fff" opacity="0.55" />
      <rect x="33" y="66" width="22" height="4" rx="2" fill="#fff" opacity="0.55" />
      <circle cx="74" cy="88" r="17" fill="url(#emblema-selo)" />
      <path d="M66.5 88.5l5 4.8 9-9.6" fill="none" stroke="#3b6cf6" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
}

export default function Login() {
  const { entrar } = useSessao();
  const navegar = useNavigate();
  const emailLembrado = localStorage.getItem(CHAVE_EMAIL_LEMBRADO) ?? '';
  const [email, setEmail] = useState(emailLembrado);
  const [senha, setSenha] = useState('');
  const [lembrar, setLembrar] = useState(emailLembrado !== '');
  const [mostrarSenha, setMostrarSenha] = useState(false);
  const [erro, setErro] = useState('');
  const [enviando, setEnviando] = useState(false);

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setErro('');
    if (!email.trim() || !senha) {
      setErro('Informe o e-mail e a senha para entrar.');
      return;
    }
    setEnviando(true);
    try {
      const usuario = await entrar(email.trim(), senha);
      if (lembrar) localStorage.setItem(CHAVE_EMAIL_LEMBRADO, email.trim());
      else localStorage.removeItem(CHAVE_EMAIL_LEMBRADO);
      navegar(rotaInicial(usuario.perfil), { replace: true });
    } catch (e) {
      setErro(mensagemDeErro(e));
      setEnviando(false);
    }
  }

  return (
    <div className="login">
      <div className="login-bolhas" aria-hidden="true">
        <span className="login-bolha login-bolha-1" />
        <span className="login-bolha login-bolha-2" />
        <span className="login-bolha login-bolha-3" />
        <span className="login-bolha login-bolha-4" />
      </div>
      <div className="login-tema">
        <BotaoTema />
      </div>
      <section className="login-apresentacao" aria-hidden="true">
        <span className="marca marca-clara">
          <span className="marca-simbolo">M</span>
          MultaJá
        </span>
        <div>
          <h2 className="login-chamada">Notificações do condomínio, sem papelada.</h2>
          <ul className="login-recursos">
            <li>
              <span className="login-recurso-icone"><IconeLista /></span>
              Infrações registradas por unidade
            </li>
            <li>
              <span className="login-recurso-icone"><IconeBalao /></span>
              Contestação online em até 5 dias
            </li>
            <li>
              <span className="login-recurso-icone"><IconeCheck /></span>
              Decisão e justificativa em um só lugar
            </li>
          </ul>
        </div>
      </section>
      <div className="login-cartao">
        <div className="login-emblema">
          <Emblema />
        </div>
        <p className="login-nome">MultaJá</p>
        <h1 className="login-titulo">Bem-vindo de volta</h1>
        <p className="login-subtitulo">Entre para continuar</p>
        <form onSubmit={enviar} noValidate className="login-formulario">
          <label className="login-campo">
            <span className="visualmente-oculto">E-mail</span>
            <span className="login-campo-icone"><IconeEmail /></span>
            <input
              type="email"
              inputMode="email"
              autoComplete="username"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="E-mail"
            />
          </label>
          <div className="login-campo">
            <label htmlFor="login-senha" className="visualmente-oculto">Senha</label>
            <span className="login-campo-icone"><IconeCadeado /></span>
            <input
              id="login-senha"
              type={mostrarSenha ? 'text' : 'password'}
              autoComplete="current-password"
              value={senha}
              onChange={(e) => setSenha(e.target.value)}
              placeholder="Senha"
            />
            <button
              type="button"
              className="login-ver-senha"
              onClick={() => setMostrarSenha((atual) => !atual)}
              aria-label={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
              aria-pressed={mostrarSenha}
            >
              {mostrarSenha ? <IconeOlhoFechado /> : <IconeOlho />}
            </button>
          </div>
          <label className="login-lembrar">
            <input type="checkbox" checked={lembrar} onChange={(e) => setLembrar(e.target.checked)} />
            Lembrar meu e-mail
          </label>
          {erro && (
            <div className="alerta alerta-erro" role="alert">
              <p>{erro}</p>
            </div>
          )}
          <button type="submit" className="login-botao" disabled={enviando}>
            {enviando ? 'Entrando…' : 'Entrar'}
            <span className="login-botao-seta" aria-hidden="true"><IconeSeta tamanho={20} /></span>
          </button>
        </form>
        <div className="login-extras" aria-hidden="true">
          <p className="login-divisor">Tudo em um só lugar</p>
          <ul className="login-atalhos">
            <li>
              <span className="login-atalho-icone"><IconeLista tamanho={26} /></span>
              Infrações
            </li>
            <li>
              <span className="login-atalho-icone"><IconeBalao tamanho={26} /></span>
              Contestação
            </li>
            <li>
              <span className="login-atalho-icone"><IconeCheck tamanho={26} /></span>
              Decisão
            </li>
          </ul>
          <p className="login-lema">Registre <span>•</span> Conteste <span>•</span> Resolva</p>
        </div>
      </div>
    </div>
  );
}
