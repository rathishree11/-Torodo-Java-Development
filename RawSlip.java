package coop.dhenugiri.pricing;

/**
 * One slip exactly as the centre computer exported it: every field is still text.
 * Nothing is trimmed, checked or converted here. This class is complete.
 */
public record RawSlip(
        String slipNo,
        String centreId,
        String date,
        String shift,
        String farmerId,
        String milkType,
        String litres,
        String fat,
        String snf,
        String cob) {

    /** Number of columns in a slip line. */
    public static final int FIELD_COUNT = 10;
}
