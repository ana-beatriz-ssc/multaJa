import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';
import { IconeLua, IconeSol } from './icones';

type Tema = 'claro' | 'escuro';

const CHAVE_TEMA = 'multaja.tema';

const Contexto = createContext<{ tema: Tema; alternar: () => void } | null>(null);

function temaInicial(): Tema {
  const salvo = localStorage.getItem(CHAVE_TEMA);
  if (salvo === 'claro' || salvo === 'escuro') return salvo;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'escuro' : 'claro';
}

export function ProvedorTema({ children }: { children: ReactNode }) {
  const [tema, setTema] = useState<Tema>(temaInicial);

  useEffect(() => {
    document.documentElement.dataset.tema = tema;
  }, [tema]);

  const alternar = () => {
    setTema((atual) => {
      const novo = atual === 'claro' ? 'escuro' : 'claro';
      localStorage.setItem(CHAVE_TEMA, novo);
      return novo;
    });
  };

  return <Contexto.Provider value={{ tema, alternar }}>{children}</Contexto.Provider>;
}

export function useTema() {
  const contexto = useContext(Contexto);
  if (!contexto) throw new Error('useTema deve ser usado dentro de ProvedorTema');
  return contexto;
}

export function BotaoTema({ className = 'botao-icone' }: { className?: string }) {
  const { tema, alternar } = useTema();
  const rotulo = tema === 'claro' ? 'Ativar tema noturno' : 'Ativar tema claro';
  return (
    <button type="button" className={className} onClick={alternar} aria-label={rotulo} title={rotulo}>
      {tema === 'claro' ? <IconeLua /> : <IconeSol />}
      <span className="rotulo-navegacao">{tema === 'claro' ? 'Noturno' : 'Claro'}</span>
    </button>
  );
}
