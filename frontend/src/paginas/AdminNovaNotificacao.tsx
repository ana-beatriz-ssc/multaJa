import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { api, mensagemDeErro } from '../api';
import { Campo, Carregando, Erro, Layout, LinkVoltar } from '../componentes';
import { hojeIso, rotuloTipo } from '../formatos';
import type { TipoInfracao, Unidade } from '../tipos';

const TIPOS: TipoInfracao[] = ['BARULHO', 'ANIMAIS', 'LIXO', 'OUTRO'];

interface Erros {
  unidadeId?: string;
  tipoInfracao?: string;
  descricao?: string;
  dataOcorrencia?: string;
}

export default function AdminNovaNotificacao() {
  const navegar = useNavigate();
  const [unidades, setUnidades] = useState<Unidade[]>([]);
  const [carregando, setCarregando] = useState(true);
  const [erroCarga, setErroCarga] = useState('');
  const [unidadeId, setUnidadeId] = useState('');
  const [tipoInfracao, setTipoInfracao] = useState<TipoInfracao | ''>('');
  const [descricao, setDescricao] = useState('');
  const [dataOcorrencia, setDataOcorrencia] = useState('');
  const [erros, setErros] = useState<Erros>({});
  const [erroEnvio, setErroEnvio] = useState('');
  const [enviando, setEnviando] = useState(false);

  useEffect(() => {
    api
      .listarUnidades()
      .then(setUnidades)
      .catch((e) => setErroCarga(mensagemDeErro(e)))
      .finally(() => setCarregando(false));
  }, []);

  function validar(): Erros {
    const resultado: Erros = {};
    if (!unidadeId) resultado.unidadeId = 'Selecione a unidade.';
    if (!tipoInfracao) resultado.tipoInfracao = 'Selecione o tipo de infração.';
    if (!descricao.trim()) resultado.descricao = 'Descreva a infração.';
    else if (descricao.trim().length > 2000) resultado.descricao = 'A descrição deve ter no máximo 2000 caracteres.';
    if (!dataOcorrencia) resultado.dataOcorrencia = 'Informe a data da ocorrência.';
    else if (dataOcorrencia > hojeIso()) resultado.dataOcorrencia = 'A data da ocorrência não pode estar no futuro.';
    return resultado;
  }

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setErroEnvio('');
    const encontrados = validar();
    setErros(encontrados);
    if (Object.keys(encontrados).length > 0 || !tipoInfracao) return;
    setEnviando(true);
    try {
      const criada = await api.registrarNotificacao({
        unidadeId: Number(unidadeId),
        tipoInfracao,
        descricao: descricao.trim(),
        dataOcorrencia,
      });
      navegar(`/admin/notificacoes/${criada.id}`, { replace: true });
    } catch (e) {
      setErroEnvio(mensagemDeErro(e));
      setEnviando(false);
    }
  }

  return (
    <Layout>
      <LinkVoltar para="/admin/notificacoes" rotulo="Voltar às notificações" />
      <div className="pagina-topo">
        <div>
          <p className="sobretitulo">Administração</p>
          <h1>Nova notificação</h1>
          <p className="descricao-pagina">A notificação será registrada como Pendente e vinculada ao proprietário da unidade.</p>
        </div>
      </div>

      {carregando ? (
        <Carregando mensagem="Carregando unidades…" />
      ) : erroCarga ? (
        <Erro mensagem={erroCarga} />
      ) : (
        <form className="painel formulario" onSubmit={enviar} noValidate>
          <div className="grade-campos">
            <Campo rotulo="Unidade" erro={erros.unidadeId}>
              <select value={unidadeId} onChange={(e) => setUnidadeId(e.target.value)} aria-invalid={!!erros.unidadeId}>
                <option value="">Selecione</option>
                {unidades.map((unidade) => (
                  <option key={unidade.id} value={unidade.id}>
                    {unidade.identificacao}
                    {unidade.proprietarioNome ? ` · ${unidade.proprietarioNome}` : ''}
                  </option>
                ))}
              </select>
            </Campo>
            <Campo rotulo="Tipo de infração" erro={erros.tipoInfracao}>
              <select
                value={tipoInfracao}
                onChange={(e) => setTipoInfracao(e.target.value as TipoInfracao | '')}
                aria-invalid={!!erros.tipoInfracao}
              >
                <option value="">Selecione</option>
                {TIPOS.map((tipo) => (
                  <option key={tipo} value={tipo}>
                    {rotuloTipo[tipo]}
                  </option>
                ))}
              </select>
            </Campo>
            <Campo rotulo="Data da ocorrência" erro={erros.dataOcorrencia}>
              <input
                type="date"
                max={hojeIso()}
                value={dataOcorrencia}
                onChange={(e) => setDataOcorrencia(e.target.value)}
                aria-invalid={!!erros.dataOcorrencia}
              />
            </Campo>
          </div>
          <Campo rotulo="Descrição detalhada" erro={erros.descricao}>
            <textarea
              rows={6}
              maxLength={2000}
              value={descricao}
              onChange={(e) => setDescricao(e.target.value)}
              aria-invalid={!!erros.descricao}
              placeholder="Descreva o que aconteceu, onde e em que horário."
            />
          </Campo>
          {erroEnvio && <Erro mensagem={erroEnvio} />}
          <div className="acoes-formulario">
            <button type="button" className="botao botao-discreto" onClick={() => navegar('/admin/notificacoes')}>
              Cancelar
            </button>
            <button type="submit" className="botao botao-primario" disabled={enviando}>
              {enviando ? 'Registrando…' : 'Registrar notificação'}
            </button>
          </div>
        </form>
      )}
    </Layout>
  );
}
