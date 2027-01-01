package coop.dhenugiri.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Locale;
import java.util.regex.Pattern;

public final class SlipPricer {
    private static final Pattern DECIMAL = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final RateChart cowChart;
    private final RateChart buffaloChart;

    public SlipPricer(RateChart cowChart, RateChart buffaloChart) {
        this.cowChart = cowChart; this.buffaloChart = buffaloChart;
    }

    public PricedSlip price(RawSlip raw) {
        String farmer = clean(raw.farmerId()).toUpperCase(Locale.ROOT);
        MilkType type = MilkType.parse(raw.milkType()).orElse(null);
        try {
            if (!farmer.matches("F-\\d{4}") || type == null || !clean(raw.shift()).matches("(?i)[ME]")
                    || !validDate(clean(raw.date())) || !decimal(raw.litres()) || !decimal(raw.fat())
                    || !decimal(raw.snf()) || !clean(raw.cob()).matches("(?i)(PASS|FAIL)"))
                return PricedSlip.notPaid(raw, SlipStatus.REJECTED_BAD_DATA, farmer.matches("F-\\d{4}") ? farmer : null, type, null, null, null);

            BigDecimal litres = new BigDecimal(clean(raw.litres())).setScale(1, RoundingMode.HALF_UP);
            BigDecimal fat = new BigDecimal(clean(raw.fat())).setScale(1, RoundingMode.DOWN);
            BigDecimal snf = new BigDecimal(clean(raw.snf())).setScale(1, RoundingMode.DOWN);
            if (clean(raw.cob()).equalsIgnoreCase("FAIL")) return PricedSlip.notPaid(raw, SlipStatus.REJECTED_COB, farmer, type, litres, fat, snf);
            if (litres.compareTo(new BigDecimal("0.5")) < 0) return PricedSlip.notPaid(raw, SlipStatus.REJECTED_QUANTITY, farmer, type, litres, fat, snf);

            RateChart chart = type == MilkType.BUFFALO ? buffaloChart : cowChart;
            if (fat.compareTo(chart.minFat()) < 0) return PricedSlip.notPaid(raw, SlipStatus.REJECTED_LOW_FAT, farmer, type, litres, fat, snf);
            if (snf.compareTo(chart.minSnf()) < 0) return PricedSlip.notPaid(raw, SlipStatus.REJECTED_LOW_SNF, farmer, type, litres, fat, snf);
            boolean capped = fat.compareTo(chart.maxFat()) > 0 || snf.compareTo(chart.maxSnf()) > 0;
            fat = fat.min(chart.maxFat()); snf = snf.min(chart.maxSnf());
            BigDecimal rate = chart.rateFor(fat, snf);
            if (type == MilkType.MIXED) {
                BigDecimal deduction = rate.multiply(new BigDecimal("0.04")).setScale(2, RoundingMode.HALF_UP);
                rate = rate.subtract(deduction);
            }
            LocalDate date = LocalDate.parse(clean(raw.date()));
            if (!date.isBefore(LocalDate.of(date.getYear(), 3, 1)) && !date.isAfter(LocalDate.of(date.getYear(), 6, 30)))
                rate = rate.add(type == MilkType.BUFFALO ? new BigDecimal("1.20") : new BigDecimal("0.80"));
            rate = rate.setScale(2, RoundingMode.HALF_UP);
            BigDecimal amount = litres.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            return new PricedSlip(raw, capped ? SlipStatus.CAPPED : SlipStatus.ACCEPTED, farmer, type, litres, fat, snf, rate, amount);
        } catch (RuntimeException ex) {
            return PricedSlip.notPaid(raw, SlipStatus.REJECTED_BAD_DATA, null, null, null, null, null);
        }
    }
    private static String clean(String s) { return s == null ? "" : s.trim(); }
    private static boolean decimal(String s) { return DECIMAL.matcher(clean(s)).matches(); }
    private static boolean validDate(String s) {
        try { return LocalDate.parse(s, DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT)) != null; }
        catch (RuntimeException e) { return false; }
    }
}
