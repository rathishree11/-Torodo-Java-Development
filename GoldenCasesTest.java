package coop.dhenugiri.pricing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

/**
 * Provided tests. One test per row of data/golden_cases.csv: 36 slips the accounts team priced by
 * hand and signed off. Do not edit the CSV to make a test pass.
 */
class GoldenCasesTest {

    @TestFactory
    Stream<DynamicTest> everyGoldenCaseMatchesTheSignedOffAnswer() throws IOException {
        SlipPricer pricer = new SlipPricer(
                RateChart.load(Path.of("data/rate_chart_cow.csv")),
                RateChart.load(Path.of("data/rate_chart_buffalo.csv")));
        List<String> lines = Files.readAllLines(Path.of("data/golden_cases.csv"), StandardCharsets.UTF_8);

        return lines.stream().skip(1).filter(line -> !line.isBlank()).map(line -> {
            // case_id,date,milk_type,litres,fat,snf,cob,expected_status,expected_rate,expected_amount,why
            String[] c = line.split(",", -1);
            RawSlip raw = new RawSlip(c[0], "K00", c[1], "M", "F-0001", c[2], c[3], c[4], c[5], c[6]);
            return DynamicTest.dynamicTest(c[0] + " - " + c[10], () -> {
                PricedSlip priced = pricer.price(raw);
                assertEquals(SlipStatus.valueOf(c[7]), priced.status(), c[0] + " status");
                assertEquals(0, new BigDecimal(c[8]).compareTo(priced.rate()),
                        () -> c[0] + " rate: expected " + c[8] + " but was " + priced.rate());
                assertEquals(0, new BigDecimal(c[9]).compareTo(priced.amount()),
                        () -> c[0] + " amount: expected " + c[9] + " but was " + priced.amount());
            });
        });
    }
}
