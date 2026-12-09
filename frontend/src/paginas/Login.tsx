import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { mensagemDeErro } from '../api';
import { rotaInicial, useSessao } from '../sessao';
import { IconeBalao, IconeCheck, IconeLista, IconeSeta } from '../icones';
import { BotaoTema } from '../tema';

export default function Login() {
  const { entrar } = useSessao();
  const navegar = useNavigate();
  const [email, setEmail] = useState('');
  const [senha, setSenha] = useState('');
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
      navegar(rotaInicial(usuario.perfil), { replace: true });
    } catch (e) {
      setErro(mensagemDeErro(e));
      setEnviando(false);
    }
  }

  return (
    <div className="login">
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
        <span className="marca login-marca-movel">
          <span className="marca-simbolo">M</span>
          MultaJá
        </span>
        <h1 className="login-titulo">Bem-vindo de volta</h1>
        <p className="login-subtitulo">Entre com seu e-mail e senha para continuar.</p>
        <form onSubmit={enviar} noValidate className="formulario">
          <label className="campo">
            <span className="campo-rotulo">E-mail</span>
            <input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="nome@exemplo.com" />
          </label>
          <label className="campo">
            <span className="campo-rotulo">Senha</span>
            <input type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} placeholder="Sua senha" />
          </label>
          {erro && (
            <div className="alerta alerta-erro" role="alert">
              <p>{erro}</p>
            </div>
          )}
          <button type="submit" className="botao botao-primario botao-largo" disabled={enviando}>
            {enviando ? 'Entrando…' : 'Entrar'}
            {!enviando && <IconeSeta tamanho={18} />}
          </button>
        </form>
      </div>
    </div>
  );
}
