import { useEffect, useState, type FormEvent } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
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

// serve tanto para registrar (/nova) quanto para editar (/:id/editar) uma notificacao
export default function AdminNovaNotificacao() {
  const navegar = useNavigate();
  const { id } = useParams();
  const editando = id !== undefined;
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
    Promise.all([api.listarUnidades(), id !== undefined ? api.buscarNotificacao(id) : Promise.resolve(null)])
      .then(([dadosUnidades, notificacao]) => {
        setUnidades(dadosUnidades);
        if (!notificacao) return;
        if (notificacao.status !== 'PENDENTE') {
          setErroCarga('Só notificações com status Pendente podem ser editadas.');
          return;
        }
        setUnidadeId(String(notificacao.unidadeId));
        setTipoInfracao(notificacao.tipoInfracao);
        setDescricao(notificacao.descricao);
        setDataOcorrencia(notificacao.dataOcorrencia);
      })
      .catch((e) => setErroCarga(mensagemDeErro(e)))
      .finally(() => setCarregando(false));
  }, [id]);

  const destinoCancelar = editando ? `/admin/notificacoes/${id}` : '/admin/notificacoes';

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
      const dados = { unidadeId: Number(unidadeId), tipoInfracao, descricao: descricao.trim(), dataOcorrencia };
      if (id !== undefined) {
        await api.editarNotificacao(id, dados);
        navegar(`/admin/notificacoes/${id}`, { replace: true, state: { aviso: 'Notificação atualizada.' } });
      } else {
        const criada = await api.registrarNotificacao(dados);
        navegar(`/admin/notificacoes/${criada.id}`, { replace: true });
      }
    } catch (e) {
      setErroEnvio(mensagemDeErro(e));
      setEnviando(false);
    }
  }

  return (
    <Layout>
      <LinkVoltar
        para={destinoCancelar}
        rotulo={editando ? 'Voltar à notificação' : 'Voltar às notificações'}
      />
      <div className="pagina-topo">
        <div>
          <p className="sobretitulo">{editando ? `Notificação nº ${id}` : 'Administração'}</p>
          <h1>{editando ? 'Editar notificação' : 'Nova notificação'}</h1>
          <p className="descricao-pagina">
            {editando
              ? 'Só é possível editar enquanto a notificação está Pendente. O prazo de contestação continua contando da data de registro.'
              : 'A notificação será registrada como Pendente e vinculada ao proprietário da unidade.'}
          </p>
        </div>
      </div>

      {carregando ? (
        <Carregando mensagem={editando ? 'Carregando notificação…' : 'Carregando unidades…'} />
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
            <button type="button" className="botao botao-discreto" onClick={() => navegar(destinoCancelar)}>
              Cancelar
            </button>
            <button type="submit" className="botao botao-primario" disabled={enviando}>
              {enviando
                ? editando ? 'Salvando…' : 'Registrando…'
                : editando ? 'Salvar alterações' : 'Registrar notificação'}
            </button>
          </div>
        </form>
      )}
    </Layout>
  );
}
