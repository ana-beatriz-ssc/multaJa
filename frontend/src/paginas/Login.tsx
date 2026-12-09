import { useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { mensagemDeErro } from '../api';
import { rotaInicial, useSessao } from '../sessao';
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
      <div className="login-cartao">
        <p className="sobretitulo">Gestão condominial</p>
        <h1 className="login-marca">MultaJá</h1>
        <p className="login-subtitulo">Notificações de infração, contestações e decisões em um só lugar.</p>
        <form onSubmit={enviar} noValidate className="formulario">
          <label className="campo">
            <span className="campo-rotulo">E-mail</span>
            <input type="email" autoComplete="username" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="nome@exemplo.com" />
          </label>
          <label className="campo">
            <span className="campo-rotulo">Senha</span>
            <input type="password" autoComplete="current-password" value={senha} onChange={(e) => setSenha(e.target.value)} />
          </label>
          {erro && (
            <div className="alerta alerta-erro" role="alert">
              <p>{erro}</p>
            </div>
          )}
          <button type="submit" className="botao botao-primario botao-largo" disabled={enviando}>
            {enviando ? 'Entrando…' : 'Entrar'}
          </button>
        </form>
      </div>
    </div>
  );
}
