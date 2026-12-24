package cmd.scdproject.app.estimation;

/** Estimates the time needed to change from one bus to another. */
public class TransferTimeCalculator {

    private static final int MINUTES_PER_TRANSFER = 3;

    private TransferTimeCalculator() {
    }

    public static int estimateTransferMinutes(int transferCount) {

        if (transferCount <= 0) {
            return 0;
        }

        return transferCount * MINUTES_PER_TRANSFER;
    }
}