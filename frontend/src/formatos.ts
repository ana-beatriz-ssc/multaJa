import type { Perfil, StatusContestacao, StatusNotificacao, TipoInfracao } from './tipos';

const FUSO = 'America/Sao_Paulo';

export const rotuloTipo: Record<TipoInfracao, string> = {
  BARULHO: 'Barulho',
  ANIMAIS: 'Animais',
  LIXO: 'Lixo',
  OUTRO: 'Outro',
};

export const rotuloStatusNotificacao: Record<StatusNotificacao, string> = {
  PENDENTE: 'Pendente',
  CONTESTADA: 'Contestada',
  ENCERRADA: 'Encerrada',
};

export const rotuloStatusContestacao: Record<StatusContestacao, string> = {
  AGUARDANDO_ANALISE: 'Aguardando análise',
  ACEITA: 'Aceita',
  REJEITADA: 'Rejeitada',
};

export const rotuloPerfil: Record<Perfil, string> = {
  ADMIN: 'Administrador',
  PROPRIETARIO: 'Proprietário',
};

// datas sem horario chegam como aaaa-mm-dd e nao devem sofrer conversao de fuso
export function formatarData(valor: string): string {
  if (/^\d{4}-\d{2}-\d{2}$/.test(valor)) {
    const [ano, mes, dia] = valor.split('-');
    return `${dia}/${mes}/${ano}`;
  }
  return new Intl.DateTimeFormat('pt-BR', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    timeZone: FUSO,
  }).format(new Date(valor));
}

export function formatarDataHora(valor: string): string {
  const data = new Date(valor);
  const hora = new Intl.DateTimeFormat('pt-BR', {
    hour: '2-digit',
    minute: '2-digit',
    timeZone: FUSO,
  }).format(data);
  return `${formatarData(valor)} às ${hora}`;
}

export function hojeIso(): string {
  const partes = new Intl.DateTimeFormat('en-CA', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    timeZone: FUSO,
  }).format(new Date());
  return partes;
}
