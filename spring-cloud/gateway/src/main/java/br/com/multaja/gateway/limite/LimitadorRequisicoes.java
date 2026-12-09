package br.com.multaja.gateway.limite;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * Balde de fichas por chave (o IP do cliente): cada chave comeca com {@code capacidade} fichas,
 * cada requisicao gasta uma e as fichas voltam aos poucos, ate encher de novo em {@code janela}.
 * Fica em memoria: basta para uma unica instancia do gateway.
 */
public class LimitadorRequisicoes {

    private static final int MAXIMO_CHAVES = 10_000;

    private final double capacidade;
    private final double fichasPorNano;
    private final LongSupplier relogioNanos;
    private final Map<String, Balde> baldes = new ConcurrentHashMap<>();

    public LimitadorRequisicoes(int capacidade, Duration janela) {
        this(capacidade, janela, System::nanoTime);
    }

    LimitadorRequisicoes(int capacidade, Duration janela, LongSupplier relogioNanos) {
        if (capacidade < 1 || janela.isZero() || janela.isNegative()) {
            throw new IllegalArgumentException("Capacidade e janela do limitador devem ser positivas.");
        }
        this.capacidade = capacidade;
        this.fichasPorNano = capacidade / (double) janela.toNanos();
        this.relogioNanos = relogioNanos;
    }

    /** Gasta uma ficha se houver; devolve false quando a chave esgotou o limite. */
    public boolean tentarConsumir(String chave) {
        return balde(chave).tentarConsumir(relogioNanos.getAsLong());
    }

    /** Gasta uma ficha mesmo que o balde fique vazio (usado para contar falhas de login). */
    public void registrar(String chave) {
        balde(chave).registrar(relogioNanos.getAsLong());
    }

    public boolean esgotado(String chave) {
        Balde balde = baldes.get(chave);
        return balde != null && balde.fichas(relogioNanos.getAsLong()) < 1;
    }

    /** Segundos ate a proxima ficha voltar; usado no cabecalho Retry-After. */
    public long segundosAteLiberar(String chave) {
        Balde balde = baldes.get(chave);
        if (balde == null) {
            return 0;
        }
        double faltam = 1 - balde.fichas(relogioNanos.getAsLong());
        return faltam <= 0 ? 0 : (long) Math.ceil(faltam / fichasPorNano / 1_000_000_000d);
    }

    private Balde balde(String chave) {
        if (baldes.size() > MAXIMO_CHAVES) {
            descartarBaldesCheios();
        }
        return baldes.computeIfAbsent(chave, k -> new Balde(capacidade, relogioNanos.getAsLong()));
    }

    // balde cheio equivale a balde inexistente: remove-los evita que a memoria cresca sem limite
    private void descartarBaldesCheios() {
        long agora = relogioNanos.getAsLong();
        baldes.values().removeIf(balde -> balde.fichas(agora) >= capacidade);
    }

    private final class Balde {

        private double fichas;
        private long ultimaAtualizacao;

        Balde(double fichas, long agora) {
            this.fichas = fichas;
            this.ultimaAtualizacao = agora;
        }

        synchronized boolean tentarConsumir(long agora) {
            reabastecer(agora);
            if (fichas < 1) {
                return false;
            }
            fichas -= 1;
            return true;
        }

        synchronized void registrar(long agora) {
            reabastecer(agora);
            fichas = Math.max(fichas - 1, -capacidade);
        }

        synchronized double fichas(long agora) {
            reabastecer(agora);
            return fichas;
        }

        private void reabastecer(long agora) {
            long decorrido = agora - ultimaAtualizacao;
            if (decorrido > 0) {
                fichas = Math.min(capacidade, fichas + decorrido * fichasPorNano);
                ultimaAtualizacao = agora;
            }
        }
    }
}
