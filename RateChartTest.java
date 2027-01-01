package coop.dhenugiri.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Provided tests. Do not change the expected values: they come from the board's published charts. */
class RateChartTest {

    private static RateChart cow;
    private static RateChart buffalo;

    @BeforeAll
    static void loadCharts() throws IOException {
        cow = RateChart.load(Path.of("data/rate_chart_cow.csv"));
        buffalo = RateChart.load(Path.of("data/rate_chart_buffalo.csv"));
    }

    private static void assertRate(String expected, RateChart chart, String fat, String snf) {
        BigDecimal actual = chart.rateFor(new BigDecimal(fat), new BigDecimal(snf));
        assertNotNull(actual, () -> "no rate found for FAT " + fat + " SNF " + snf + " in " + chart);
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "FAT " + fat + " SNF " + snf + ": expected " + expected + " but was " + actual);
    }

    private static void assertSame(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual), () -> "expected " + expected + " but was " + actual);
    }

    @Test
    void cowChartLimits() {
        assertSame("3.0", cow.minFat());
        assertSame("5.0", cow.maxFat());
        assertSame("7.5", cow.minSnf());
        assertSame("9.0", cow.maxSnf());
    }

    @Test
    void buffaloChartLimitsEvenThoughRowsAreListedHighestFirst() {
        assertSame("5.0", buffalo.minFat());
        assertSame("9.0", buffalo.maxFat());
        assertSame("8.0", buffalo.minSnf());
        assertSame("9.5", buffalo.maxSnf());
    }

    @Test
    void cowCellOnAnOrdinaryRow() {
        assertRate("35.60", cow, "4.1", "8.6");
    }

    @Test
    void cowCellThatIsPaddedWithSpacesOnAWholeNumberRow() {
        assertRate("31.86", cow, "3.0", "7.9");
    }

    @Test
    void buffaloWholeNumberRow() {
        assertRate("46.95", buffalo, "6.0", "9.0");
    }

    @Test
    void buffaloWholeNumberRowAndColumn() {
        assertRate("51.35", buffalo, "8.0", "8.0");
    }

    @Test
    void buffaloTopCell() {
        assertRate("56.71", buffalo, "9.0", "9.5");
    }
}
