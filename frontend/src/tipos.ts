export type Perfil = 'ADMIN' | 'PROPRIETARIO';
export type StatusNotificacao = 'PENDENTE' | 'CONTESTADA' | 'ENCERRADA';
export type StatusContestacao = 'AGUARDANDO_ANALISE' | 'ACEITA' | 'REJEITADA';
export type TipoInfracao = 'BARULHO' | 'ANIMAIS' | 'LIXO' | 'OUTRO';
export type Decisao = 'ACEITAR' | 'REJEITAR';

export interface Usuario {
  id: number;
  nome: string;
  email: string;
  perfil: Perfil;
}

export interface Sessao {
  token: string;
  usuario: Usuario;
}

export interface Unidade {
  id: number;
  identificacao: string;
  proprietarioId: number;
  proprietarioNome: string | null;
}

export interface Notificacao {
  id: number;
  unidadeId: number;
  unidadeIdentificacao: string;
  proprietarioId: number;
  tipoInfracao: TipoInfracao;
  descricao: string;
  dataOcorrencia: string;
  dataRegistro: string;
  status: StatusNotificacao;
  contestacaoAberta: boolean;
  prazoContestacao: string;
}

export interface Contestacao {
  id: number;
  notificacaoId: number;
  proprietarioId: number;
  texto: string;
  dataEnvio: string;
  status: StatusContestacao;
  justificativa: string | null;
  dataResposta: string | null;
}

export interface NovaNotificacao {
  unidadeId: number;
  tipoInfracao: TipoInfracao;
  descricao: string;
  dataOcorrencia: string;
}
