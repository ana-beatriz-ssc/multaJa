import { BadgeNotificacao, Dado } from '../componentes';
import { formatarData, formatarDataHora, rotuloTipo } from '../formatos';
import type { Notificacao } from '../tipos';

export default function DadosNotificacao({ notificacao }: { notificacao: Notificacao }) {
  return (
    <section className="painel">
      <div className="painel-topo">
        <h2>Dados da notificação</h2>
        <BadgeNotificacao status={notificacao.status} />
      </div>
      <dl className="dados">
        <Dado rotulo="Unidade">{notificacao.unidadeIdentificacao}</Dado>
        <Dado rotulo="Tipo de infração">{rotuloTipo[notificacao.tipoInfracao]}</Dado>
        <Dado rotulo="Data da ocorrência">{formatarData(notificacao.dataOcorrencia)}</Dado>
        <Dado rotulo="Data de registro">{formatarDataHora(notificacao.dataRegistro)}</Dado>
        <Dado rotulo="Prazo final para contestação">{formatarDataHora(notificacao.prazoContestacao)}</Dado>
      </dl>
      <div className="bloco-texto">
        <p className="campo-rotulo">Descrição</p>
        <p className="texto-longo">{notificacao.descricao}</p>
      </div>
    </section>
  );
}
