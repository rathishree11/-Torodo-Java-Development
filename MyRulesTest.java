package coop.dhenugiri.pricing;

import static org.junit.jupiter.api.Assertions.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MyRulesTest {
    static SlipPricer pricer;
    @BeforeAll static void setup() throws IOException {
        pricer = new SlipPricer(RateChart.load(Path.of("data/rate_chart_cow.csv")), RateChart.load(Path.of("data/rate_chart_buffalo.csv")));
    }
    private RawSlip slip(String type, String litres, String fat, String snf, String cob) {
        return new RawSlip("X-1", "K00", "2026-11-18", "M", "F-1234", type, litres, fat, snf, cob);
    }
    @Test void r1_acceptsShortMilkTypeSpelling() {
        assertEquals(SlipStatus.ACCEPTED, pricer.price(slip("c", "5", "4.1", "8.6", "PASS")).status());
    }
    @Test void r3_roundsLitresHalfUp() {
        // 2.25 -> 2.3 litres; 2.3 x ₹35.60 = ₹81.88.
        PricedSlip p=pricer.price(slip("COW", "2.25", "4.1", "8.6", "PASS"));
        assertEquals(new BigDecimal("2.3"), p.litres());
        assertEquals(new BigDecimal("81.88"), p.amount());
    }
    @Test void r5_acceptsReadingsExactlyAtLowerLimits() {
        // Cow chart lower corner FAT 3.0, SNF 7.5 is ₹31.20; 1.0 litre pays ₹31.20.
        PricedSlip p=pricer.price(slip("COW", "1", "3.0", "7.5", "PASS"));
        assertEquals(SlipStatus.ACCEPTED, p.status());
        assertEquals(new BigDecimal("31.20"), p.amount());
    }
    @Test void r6_capsFatAndSnfTogether() {
        // FAT 5.9 and SNF 9.9 cap to the cow chart's 5.0 x 9.0 top corner.
        PricedSlip p=pricer.price(slip("COW", "1", "5.9", "9.9", "PASS"));
        assertEquals(SlipStatus.CAPPED, p.status());
        assertEquals(new BigDecimal("5.0"), p.fatUsed());
        assertEquals(new BigDecimal("9.0"), p.snfUsed());
    }
    @Test void r7_roundsMixedMilkDeductionBeforeSubtracting() {
        // ₹35.60 x 4% = ₹1.424 -> ₹1.42; final rate ₹34.18; 5 x ₹34.18 = ₹170.90.
        PricedSlip p=pricer.price(slip("MIX", "5", "4.1", "8.6", "PASS"));
        assertEquals(new BigDecimal("34.18"), p.rate());
        assertEquals(new BigDecimal("170.90"), p.amount());
    }
    @Test void r9_thirdCopyOfSlipIsAlsoDuplicate() {
        // Only the first occurrence is priced; occurrences two and three are both duplicates.
        DaySheet sheet=DaySheet.build("K00", "2026-11-18", List.of(
                slip("COW","1","4.1","8.6","PASS"), slip("COW","1","4.1","8.6","PASS"), slip("COW","1","4.1","8.6","PASS")), pricer);
        assertEquals(List.of(SlipStatus.ACCEPTED, SlipStatus.DUPLICATE, SlipStatus.DUPLICATE), sheet.lines().stream().map(PricedSlip::status).toList());
    }
}
