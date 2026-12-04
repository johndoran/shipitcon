package com.shipitcon.service;

import com.shipitcon.entity.RafflePrice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RafflePricesTest {

    static RafflePrice price(int lines, String eur) {
        RafflePrice p = new RafflePrice();
        p.setLines(lines);
        p.setPrice(new BigDecimal(eur));
        return p;
    }

    /** 2026: €10 a line, 3 lines for €20. */
    static final List<RafflePrice> PRICES_2026 = List.of(price(1, "10"), price(3, "20"));

    @ParameterizedTest
    @CsvSource({
            "1, 10, €10",
            "2, 20, 2 × €10",
            "3, 20, 3 for €20",
            "4, 30, 3 for €20 + €10",
            "5, 40, 3 for €20 + 2 × €10",
            "6, 40, 2 × 3 for €20",
            "10, 70, 3 × 3 for €20 + €10"})
    void theDeskChargesTheCheapestMix(int lines, String total, String how) {
        RafflePrices.Quote q = RafflePrices.cheapest(PRICES_2026, lines);
        assertThat(q.total()).isEqualByComparingTo(total);
        assertThat(q.how()).isEqualTo(how);
    }

    @Test
    void aBundleIsOnlyUsedWhenItsCheaper() {
        List<RafflePrice> worse = List.of(price(1, "5"), price(3, "20"));
        assertThat(RafflePrices.cheapest(worse, 3).how()).isEqualTo("3 × €5");
    }

    @Test
    void aNumberThePricesCantMakeHasNoQuote() {
        List<RafflePrice> onlyBundles = List.of(price(3, "20"));
        assertThat(RafflePrices.cheapest(onlyBundles, 2)).isNull();
        assertThat(RafflePrices.table(onlyBundles, 6)).extracting(RafflePrices.Quote::lines).containsExactly(3, 6);
        assertThat(RafflePrices.cheapest(List.of(), 1)).isNull();
        assertThat(RafflePrices.cheapest(PRICES_2026, 0)).isNull();
    }
}
