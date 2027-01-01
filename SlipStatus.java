package coop.dhenugiri.pricing;

/** What happened to a slip. Only ACCEPTED and CAPPED slips are paid. This class is complete. */
public enum SlipStatus {
    ACCEPTED,
    CAPPED,
    REJECTED_BAD_DATA,
    REJECTED_COB,
    REJECTED_QUANTITY,
    REJECTED_LOW_FAT,
    REJECTED_LOW_SNF,
    DUPLICATE;

    public boolean isPaid() {
        return this == ACCEPTED || this == CAPPED;
    }

    public boolean isRejected() {
        return name().startsWith("REJECTED_");
    }
}
