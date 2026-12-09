import { createContext, useContext, useEffect, useState, type ReactNode } from 'react';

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

export function BotaoTema() {
  const contexto = useContext(Contexto);
  if (!contexto) return null;
  const { tema, alternar } = contexto;
  const rotulo = tema === 'claro' ? 'Ativar tema noturno' : 'Ativar tema claro';
  return (
    <button type="button" className="botao-icone" onClick={alternar} aria-label={rotulo} title={rotulo}>
      {tema === 'claro' ? (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
          <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinejoin="round" />
        </svg>
      ) : (
        <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
          <circle cx="12" cy="12" r="4" fill="none" stroke="currentColor" strokeWidth="1.5" />
          <path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      )}
    </button>
  );
}
