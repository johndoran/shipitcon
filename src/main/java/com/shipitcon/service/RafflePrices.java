package com.shipitcon.service;

import com.shipitcon.entity.RafflePrice;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The raffle's prices, for the desk: what someone pays for so many lines, buying the cheapest mix of the prices on
 * offer ("5 lines: 3 for €20 + 2 × €10 = €40"). Exact line counts only, never more lines than asked for. Pure.
 */
public final class RafflePrices {

    public record Quote(int lines, BigDecimal total, String how) {
    }

    private RafflePrices() {
    }

    /** The cheapest way to buy exactly {@code lines}, or null when the prices on offer can't make that number. */
    public static Quote cheapest(Collection<RafflePrice> prices, int lines) {
        List<RafflePrice> offers = prices.stream()
                .filter(p -> p.getLines() != null && p.getLines() > 0 && p.getPrice() != null)
                .sorted(Comparator.comparing(RafflePrice::getLines).reversed())
                .toList();
        if (lines <= 0 || offers.isEmpty()) {
            return null;
        }
        BigDecimal[] best = new BigDecimal[lines + 1];
        RafflePrice[] last = new RafflePrice[lines + 1];
        best[0] = BigDecimal.ZERO;
        for (int n = 1; n <= lines; n++) {
            for (RafflePrice p : offers) {
                int rest = n - p.getLines();
                if (rest >= 0 && best[rest] != null) {
                    BigDecimal total = best[rest].add(p.getPrice());
                    if (best[n] == null || total.compareTo(best[n]) < 0) {
                        best[n] = total;
                        last[n] = p;
                    }
                }
            }
        }
        if (best[lines] == null) {
            return null;
        }
        List<RafflePrice> used = new ArrayList<>();
        for (int n = lines; n > 0; n -= last[n].getLines()) {
            used.add(last[n]);
        }
        return new Quote(lines, best[lines], describe(used));
    }

    /** One quote per line count, 1 to {@code upTo}, skipping counts the prices can't make. */
    public static List<Quote> table(Collection<RafflePrice> prices, int upTo) {
        List<Quote> quotes = new ArrayList<>();
        for (int n = 1; n <= upTo; n++) {
            Quote q = cheapest(prices, n);
            if (q != null) {
                quotes.add(q);
            }
        }
        return quotes;
    }

    /** "3 for €20 + 2 × €10", biggest bundle first. */
    private static String describe(List<RafflePrice> used) {
        List<String> parts = new ArrayList<>();
        int i = 0;
        while (i < used.size()) {
            RafflePrice p = used.get(i);
            int count = 0;
            while (i < used.size() && used.get(i) == p) {
                count++;
                i++;
            }
            String one = p.getLines() == 1 ? "€" + plain(p.getPrice()) : p.getLines() + " for €" + plain(p.getPrice());
            parts.add(count == 1 ? one : count + " × " + one);
        }
        return String.join(" + ", parts);
    }

    private static String plain(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
