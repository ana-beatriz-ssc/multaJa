import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { Navigate, useNavigate } from 'react-router-dom';
import { api, definirAoExpirarSessao, lerSessao, salvarSessao } from './api';
import type { Perfil, Usuario } from './tipos';

interface ContextoSessao {
  usuario: Usuario | null;
  entrar: (email: string, senha: string) => Promise<Usuario>;
  sair: () => void;
}

const Contexto = createContext<ContextoSessao | null>(null);

export function rotaInicial(perfil: Perfil): string {
  return perfil === 'ADMIN' ? '/admin/notificacoes' : '/minhas-notificacoes';
}

export function ProvedorSessao({ children }: { children: ReactNode }) {
  const [usuario, setUsuario] = useState<Usuario | null>(() => lerSessao()?.usuario ?? null);
  const navegar = useNavigate();

  const sair = useCallback(() => {
    salvarSessao(null);
    setUsuario(null);
    navegar('/login', { replace: true });
  }, [navegar]);

  useEffect(() => {
    definirAoExpirarSessao(sair);
  }, [sair]);

  const entrar = useCallback(async (email: string, senha: string) => {
    const sessao = await api.entrar(email, senha);
    salvarSessao(sessao);
    setUsuario(sessao.usuario);
    return sessao.usuario;
  }, []);

  const valor = useMemo(() => ({ usuario, entrar, sair }), [usuario, entrar, sair]);
  return <Contexto.Provider value={valor}>{children}</Contexto.Provider>;
}

export function useSessao(): ContextoSessao {
  const contexto = useContext(Contexto);
  if (!contexto) throw new Error('useSessao deve ser usado dentro de ProvedorSessao');
  return contexto;
}

export function RotaProtegida({ perfil, children }: { perfil: Perfil; children: ReactNode }) {
  const { usuario } = useSessao();
  if (!usuario) return <Navigate to="/login" replace />;
  if (usuario.perfil !== perfil) return <Navigate to={rotaInicial(usuario.perfil)} replace />;
  return <>{children}</>;
}
