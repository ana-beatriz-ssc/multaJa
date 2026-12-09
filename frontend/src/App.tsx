import { Navigate, Route, Routes } from 'react-router-dom';
import AdminDetalhe from './paginas/AdminDetalhe';
import AdminNotificacoes from './paginas/AdminNotificacoes';
import AdminNovaNotificacao from './paginas/AdminNovaNotificacao';
import Login from './paginas/Login';
import ProprietarioDetalhe from './paginas/ProprietarioDetalhe';
import ProprietarioNotificacoes from './paginas/ProprietarioNotificacoes';
import { RotaProtegida, rotaInicial, useSessao } from './sessao';

export default function App() {
  const { usuario } = useSessao();
  return (
    <Routes>
      <Route path="/login" element={usuario ? <Navigate to={rotaInicial(usuario.perfil)} replace /> : <Login />} />
      <Route path="/admin/notificacoes" element={<RotaProtegida perfil="ADMIN"><AdminNotificacoes /></RotaProtegida>} />
      <Route path="/admin/notificacoes/nova" element={<RotaProtegida perfil="ADMIN"><AdminNovaNotificacao /></RotaProtegida>} />
      <Route path="/admin/notificacoes/:id/editar" element={<RotaProtegida perfil="ADMIN"><AdminNovaNotificacao /></RotaProtegida>} />
      <Route path="/admin/notificacoes/:id" element={<RotaProtegida perfil="ADMIN"><AdminDetalhe /></RotaProtegida>} />
      <Route path="/minhas-notificacoes" element={<RotaProtegida perfil="PROPRIETARIO"><ProprietarioNotificacoes /></RotaProtegida>} />
      <Route path="/minhas-notificacoes/:id" element={<RotaProtegida perfil="PROPRIETARIO"><ProprietarioDetalhe /></RotaProtegida>} />
      <Route path="*" element={<Navigate to={usuario ? rotaInicial(usuario.perfil) : '/login'} replace />} />
    </Routes>
  );
}
