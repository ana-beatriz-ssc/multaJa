import type { ReactNode } from 'react';
import type { TipoInfracao } from './tipos';

function Icone({ children, tamanho = 20 }: { children: ReactNode; tamanho?: number }) {
  return (
    <svg
      viewBox="0 0 24 24"
      width={tamanho}
      height={tamanho}
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {children}
    </svg>
  );
}

type Props = { tamanho?: number };

export const IconeLista = (p: Props) => (
  <Icone {...p}>
    <rect x="4" y="3.5" width="16" height="17" rx="3" />
    <path d="M8.5 8.5h7M8.5 12h7M8.5 15.5h4" />
  </Icone>
);

export const IconeMais = (p: Props) => (
  <Icone {...p}>
    <path d="M12 5v14M5 12h14" />
  </Icone>
);

export const IconeSair = (p: Props) => (
  <Icone {...p}>
    <path d="M14 4h3.5A2.5 2.5 0 0 1 20 6.5v11a2.5 2.5 0 0 1-2.5 2.5H14" />
    <path d="M10 8l-4 4 4 4M6 12h10" />
  </Icone>
);

export const IconeLua = (p: Props) => (
  <Icone {...p}>
    <path d="M20 14.5A8 8 0 0 1 9.5 4a8 8 0 1 0 10.5 10.5Z" />
  </Icone>
);

export const IconeSol = (p: Props) => (
  <Icone {...p}>
    <circle cx="12" cy="12" r="4" />
    <path d="M12 2.5v2M12 19.5v2M2.5 12h2M19.5 12h2M5.3 5.3l1.4 1.4M17.3 17.3l1.4 1.4M5.3 18.7l1.4-1.4M17.3 6.7l1.4-1.4" />
  </Icone>
);

export const IconeSeta = (p: Props) => (
  <Icone {...p}>
    <path d="M5 12h14M13 6l6 6-6 6" />
  </Icone>
);

export const IconeVoltar = (p: Props) => (
  <Icone {...p}>
    <path d="M15 6l-6 6 6 6" />
  </Icone>
);

export const IconeBusca = (p: Props) => (
  <Icone {...p}>
    <circle cx="11" cy="11" r="6.5" />
    <path d="M20 20l-4.2-4.2" />
  </Icone>
);

export const IconeCalendario = (p: Props) => (
  <Icone {...p}>
    <rect x="3.5" y="5" width="17" height="15.5" rx="3" />
    <path d="M3.5 10h17M8 3v4M16 3v4" />
  </Icone>
);

export const IconeRelogio = (p: Props) => (
  <Icone {...p}>
    <circle cx="12" cy="12" r="8.5" />
    <path d="M12 7.5V12l3 2" />
  </Icone>
);

export const IconePredio = (p: Props) => (
  <Icone {...p}>
    <path d="M5 21V5.5A1.5 1.5 0 0 1 6.5 4h7A1.5 1.5 0 0 1 15 5.5V21M15 10h3.5a1.5 1.5 0 0 1 1.5 1.5V21M3 21h18" />
    <path d="M8.5 8h3M8.5 11.5h3M8.5 15h3" />
  </Icone>
);

export const IconeBalao = (p: Props) => (
  <Icone {...p}>
    <path d="M20 12a7.5 7.5 0 0 1-10.8 6.7L4 20l1.4-4.5A7.5 7.5 0 1 1 20 12Z" />
    <path d="M9 11h.01M12 11h.01M15 11h.01" />
  </Icone>
);

export const IconeCheck = (p: Props) => (
  <Icone {...p}>
    <circle cx="12" cy="12" r="8.5" />
    <path d="M8.5 12.2l2.4 2.3 4.6-4.8" />
  </Icone>
);

export const IconeAlerta = (p: Props) => (
  <Icone {...p}>
    <path d="M12 4l9 15.5H3L12 4Z" />
    <path d="M12 10v4M12 17h.01" />
  </Icone>
);

export const IconeEmail = (p: Props) => (
  <Icone {...p}>
    <rect x="3.5" y="5.5" width="17" height="13" rx="3" />
    <path d="M4.5 7.5l7.5 5.5 7.5-5.5" />
  </Icone>
);

export const IconeCadeado = (p: Props) => (
  <Icone {...p}>
    <rect x="4.5" y="10.5" width="15" height="10" rx="3" />
    <path d="M8 10.5V8a4 4 0 0 1 8 0v2.5M12 14.5v2" />
  </Icone>
);

export const IconeOlho = (p: Props) => (
  <Icone {...p}>
    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
    <circle cx="12" cy="12" r="3" />
  </Icone>
);

export const IconeOlhoFechado = (p: Props) => (
  <Icone {...p}>
    <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" />
    <circle cx="12" cy="12" r="3" />
    <path d="M4 4l16 16" />
  </Icone>
);

const IconeBarulho = (p: Props) => (
  <Icone {...p}>
    <path d="M4 9.5v5h3.5L12 18.5v-13L7.5 9.5H4Z" />
    <path d="M15.5 9a4 4 0 0 1 0 6M18 6.5a7.5 7.5 0 0 1 0 11" />
  </Icone>
);

const IconeAnimais = (p: Props) => (
  <Icone {...p}>
    <circle cx="6.5" cy="10" r="1.8" />
    <circle cx="10" cy="6.5" r="1.8" />
    <circle cx="14" cy="6.5" r="1.8" />
    <circle cx="17.5" cy="10" r="1.8" />
    <path d="M12 12c-2.8 0-5 2.8-5 5 0 1.7 1.4 2.5 2.8 2.5.9 0 1.4-.5 2.2-.5s1.3.5 2.2.5c1.4 0 2.8-.8 2.8-2.5 0-2.2-2.2-5-5-5Z" />
  </Icone>
);

const IconeLixo = (p: Props) => (
  <Icone {...p}>
    <path d="M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 13h9l1-13" />
    <path d="M10.5 11v5.5M13.5 11v5.5" />
  </Icone>
);

const IconeOutro = (p: Props) => (
  <Icone {...p}>
    <circle cx="12" cy="12" r="8.5" />
    <path d="M8 12h.01M12 12h.01M16 12h.01" />
  </Icone>
);

export function IconeTipo({ tipo, tamanho }: { tipo: TipoInfracao; tamanho?: number }) {
  switch (tipo) {
    case 'BARULHO':
      return <IconeBarulho tamanho={tamanho} />;
    case 'ANIMAIS':
      return <IconeAnimais tamanho={tamanho} />;
    case 'LIXO':
      return <IconeLixo tamanho={tamanho} />;
    default:
      return <IconeOutro tamanho={tamanho} />;
  }
}
