package ma.mundiapolis.analytics.model;

import java.math.BigDecimal;

/** Indicateurs calculés : nombre d'opérations et montants cumulés. */
public record Totals(long count, BigDecimal debits, BigDecimal credits) {

    public static final Totals ZERO = new Totals(0, BigDecimal.ZERO, BigDecimal.ZERO);

    public Totals plus(OperationEvent e) {
        return isDebit(e)
                ? new Totals(count + 1, debits.add(e.amount()), credits)
                : new Totals(count + 1, debits, credits.add(e.amount()));
    }

    public Totals minus(OperationEvent e) {
        return isDebit(e)
                ? new Totals(count - 1, debits.subtract(e.amount()), credits)
                : new Totals(count - 1, debits, credits.subtract(e.amount()));
    }

    public Totals plus(Totals o) {
        return new Totals(count + o.count, debits.add(o.debits), credits.add(o.credits));
    }

    private static boolean isDebit(OperationEvent e) {
        return "DEBIT".equals(e.type());
    }
}
