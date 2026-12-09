import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import '@fontsource/plus-jakarta-sans/400.css';
import '@fontsource/plus-jakarta-sans/500.css';
import '@fontsource/plus-jakarta-sans/600.css';
import '@fontsource/plus-jakarta-sans/700.css';
import './estilos.css';
import App from './App';
import { ProvedorSessao } from './sessao';
import { ProvedorTema } from './tema';

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <BrowserRouter>
      <ProvedorTema>
        <ProvedorSessao>
          <App />
        </ProvedorSessao>
      </ProvedorTema>
    </BrowserRouter>
  </StrictMode>,
);
