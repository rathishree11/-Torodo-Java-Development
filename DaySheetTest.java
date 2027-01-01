package coop.dhenugiri.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.SortedMap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Provided tests for the reader and the day sheet (rules R9 and R10). */
class DaySheetTest {

    private static SlipPricer pricer;

    @BeforeAll
    static void loadCharts() throws IOException {
        pricer = new SlipPricer(
                RateChart.load(Path.of("data/rate_chart_cow.csv")),
                RateChart.load(Path.of("data/rate_chart_buffalo.csv")));
    }

    private static RawSlip slip(String no, String farmer, String cob) {
        return new RawSlip(no, "K99", "2026-11-18", "M", farmer, "COW", "5.0", "4.1", "8.6", cob);
    }

    @Test
    void readerKeepsEveryNonBlankLineIncludingDamagedOnes() throws IOException {
        List<RawSlip> slips = SlipCsvReader.read(Path.of("data/slips_K04_2026-11-18.csv"));
        assertEquals(133, slips.size());
    }

    @Test
    void secondCopyOfASlipNumberIsListedAsDuplicateAndNotPaid() {
        DaySheet sheet = DaySheet.build("K99", "2026-11-18",
                List.of(slip("K99-0001", "F-0001", "PASS"), slip("K99-0001", "F-0001", "PASS")), pricer);
        assertEquals(2, sheet.lines().size());
        assertEquals(SlipStatus.ACCEPTED, sheet.lines().get(0).status());
        assertEquals(SlipStatus.DUPLICATE, sheet.lines().get(1).status());
        assertEquals(0, BigDecimal.ZERO.compareTo(sheet.lines().get(1).amount()));
    }

    @Test
    void summaryLineHasTheExactAgreedFormat() {
        DaySheet sheet = DaySheet.build("K99", "2026-11-18", List.of(
                slip("K99-0001", "F-0001", "PASS"),
                slip("K99-0001", "F-0001", "PASS"),
                slip("K99-0002", "F-0002", "FAIL")), pricer);
        assertEquals("centre=K99 date=2026-11-18 slips=3 paid=1 rejected=1 duplicates=1 litres=5.0 amount=178.00",
                sheet.summaryLine());
    }

    @Test
    void farmerTotalsAreSortedAndIncludeFarmersWithNothingPaid() {
        DaySheet sheet = DaySheet.build("K99", "2026-11-18", List.of(
                slip("K99-0002", "F-0002", "FAIL"),
                slip("K99-0001", " f-0001 ", "PASS")), pricer);
        SortedMap<String, DaySheet.FarmerTotal> totals = sheet.farmerTotals();
        assertEquals(List.of("F-0001", "F-0002"), List.copyOf(totals.keySet()));
        assertEquals(0, new BigDecimal("178.00").compareTo(totals.get("F-0001").amount()));
        assertEquals(0, new BigDecimal("5.0").compareTo(totals.get("F-0001").paidLitres()));
        assertEquals(0, BigDecimal.ZERO.compareTo(totals.get("F-0002").amount()));
    }

    @Test
    void wholeK04FileMatchesTheCentreLedger() throws IOException {
        DaySheet sheet = DaySheet.build("K04", "2026-11-18",
                SlipCsvReader.read(Path.of("data/slips_K04_2026-11-18.csv")), pricer);
        assertEquals("centre=K04 date=2026-11-18 slips=133 paid=119 rejected=12 duplicates=2 litres=785.7 amount=30809.35",
                sheet.summaryLine());
    }
}
