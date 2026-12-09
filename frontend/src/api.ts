import type { Contestacao, Decisao, Notificacao, NovaNotificacao, Sessao, StatusNotificacao, Unidade } from './tipos';

const CHAVE_SESSAO = 'multaja.sessao';

export class ErroApi extends Error {
  status: number;

  constructor(status: number, mensagem: string) {
    super(mensagem);
    this.status = status;
  }
}

let aoExpirarSessao: () => void = () => undefined;

export function definirAoExpirarSessao(funcao: () => void) {
  aoExpirarSessao = funcao;
}

export function lerSessao(): Sessao | null {
  const bruto = localStorage.getItem(CHAVE_SESSAO);
  if (!bruto) return null;
  try {
    return JSON.parse(bruto) as Sessao;
  } catch {
    localStorage.removeItem(CHAVE_SESSAO);
    return null;
  }
}

export function salvarSessao(sessao: Sessao | null) {
  if (sessao) localStorage.setItem(CHAVE_SESSAO, JSON.stringify(sessao));
  else localStorage.removeItem(CHAVE_SESSAO);
}

function mensagemPadrao(status: number): string {
  if (status === 403) return 'Você não tem permissão para realizar esta ação.';
  if (status === 404) return 'O recurso solicitado não foi encontrado.';
  if (status === 429) return 'Muitas tentativas em pouco tempo. Aguarde um instante e tente novamente.';
  if (status === 503) return 'Serviço temporariamente indisponível. Tente novamente em instantes.';
  if (status >= 500) return 'Ocorreu um erro no servidor. Tente novamente mais tarde.';
  return 'Não foi possível concluir a operação.';
}

async function requisicao<T>(caminho: string, metodo = 'GET', corpo?: unknown): Promise<T> {
  const sessao = lerSessao();
  const cabecalhos: Record<string, string> = { 'Content-Type': 'application/json' };
  if (sessao) cabecalhos.Authorization = `Bearer ${sessao.token}`;

  let resposta: Response;
  try {
    resposta = await fetch(`/api${caminho}`, {
      method: metodo,
      headers: cabecalhos,
      body: corpo === undefined ? undefined : JSON.stringify(corpo),
    });
  } catch {
    throw new ErroApi(0, 'Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.');
  }

  const texto = await resposta.text();
  let dados: unknown = null;
  if (texto) {
    try {
      dados = JSON.parse(texto);
    } catch {
      dados = null;
    }
  }

  if (!resposta.ok) {
    const mensagem =
      dados && typeof dados === 'object' && 'mensagem' in dados && typeof dados.mensagem === 'string'
        ? dados.mensagem
        : mensagemPadrao(resposta.status);
    if (resposta.status === 401 && caminho !== '/auth/login') {
      aoExpirarSessao();
    }
    throw new ErroApi(resposta.status, mensagem);
  }
  return dados as T;
}

export const api = {
  entrar: (email: string, senha: string) => requisicao<Sessao>('/auth/login', 'POST', { email, senha }),

  listarUnidades: () => requisicao<Unidade[]>('/unidades'),

  listarNotificacoes: (filtros: { unidadeId?: string; status?: StatusNotificacao | '' } = {}) => {
    const parametros = new URLSearchParams();
    if (filtros.unidadeId) parametros.set('unidadeId', filtros.unidadeId);
    if (filtros.status) parametros.set('status', filtros.status);
    const consulta = parametros.toString();
    return requisicao<Notificacao[]>(`/notificacoes${consulta ? `?${consulta}` : ''}`);
  },

  buscarNotificacao: (id: string) => requisicao<Notificacao>(`/notificacoes/${encodeURIComponent(id)}`),

  registrarNotificacao: (dados: NovaNotificacao) => requisicao<Notificacao>('/notificacoes', 'POST', dados),

  editarNotificacao: (id: string, dados: NovaNotificacao) =>
    requisicao<Notificacao>(`/notificacoes/${encodeURIComponent(id)}`, 'PUT', dados),

  excluirNotificacao: (id: number) => requisicao<void>(`/notificacoes/${id}`, 'DELETE'),

  buscarContestacao: async (notificacaoId: string): Promise<Contestacao | null> => {
    try {
      return await requisicao<Contestacao>(`/contestacoes/notificacao/${encodeURIComponent(notificacaoId)}`);
    } catch (erro) {
      if (erro instanceof ErroApi && erro.status === 404) return null;
      throw erro;
    }
  },

  contestar: (notificacaoId: number, texto: string) =>
    requisicao<Contestacao>('/contestacoes', 'POST', { notificacaoId, texto }),

  responderContestacao: (id: number, decisao: Decisao, justificativa?: string) =>
    requisicao<Contestacao>(`/contestacoes/${id}/resposta`, 'PUT', { decisao, justificativa }),
};

export function mensagemDeErro(erro: unknown): string {
  if (erro instanceof ErroApi) return erro.message;
  return 'Ocorreu um erro inesperado. Tente novamente.';
}
