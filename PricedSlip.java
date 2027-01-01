package coop.dhenugiri.pricing;

import java.math.BigDecimal;

/**
 * The result of pricing one slip. This class is complete.
 *
 * @param raw       the slip as it was read
 * @param status    what happened to it
 * @param farmerId  the cleaned farmer ID (for example "F-0412"), or null if the ID was not valid
 * @param milkType  the cleaned milk type, or null if it could not be read
 * @param litres    litres after rounding to one decimal place, or null if not known
 * @param fatUsed   the FAT value used for the chart lookup (after truncating and capping), or null
 * @param snfUsed   the SNF value used for the chart lookup (after truncating and capping), or null
 * @param rate      final rupees per litre; 0.00 when the slip is not paid
 * @param amount    rupees paid for this slip, two decimal places; 0.00 when the slip is not paid
 */
public record PricedSlip(
        RawSlip raw,
        SlipStatus status,
        String farmerId,
        MilkType milkType,
        BigDecimal litres,
        BigDecimal fatUsed,
        BigDecimal snfUsed,
        BigDecimal rate,
        BigDecimal amount) {

    public static final BigDecimal ZERO_RUPEES = new BigDecimal("0.00");

    /** A slip that is listed on the day sheet but not paid. */
    public static PricedSlip notPaid(RawSlip raw, SlipStatus status, String farmerId, MilkType milkType,
                                     BigDecimal litres, BigDecimal fatUsed, BigDecimal snfUsed) {
        if (status.isPaid()) {
            throw new IllegalArgumentException("notPaid() cannot be used with " + status);
        }
        return new PricedSlip(raw, status, farmerId, milkType, litres, fatUsed, snfUsed, ZERO_RUPEES, ZERO_RUPEES);
    }

    /** A slip whose slip number was already seen earlier in the same file (rule R9). */
    public static PricedSlip duplicate(RawSlip raw) {
        return notPaid(raw, SlipStatus.DUPLICATE, null, null, null, null, null);
    }
}
