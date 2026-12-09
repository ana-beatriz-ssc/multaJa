import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import '@fontsource/cormorant-garamond/500.css';
import '@fontsource/cormorant-garamond/600.css';
import '@fontsource/inter/400.css';
import '@fontsource/inter/500.css';
import '@fontsource/inter/600.css';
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
