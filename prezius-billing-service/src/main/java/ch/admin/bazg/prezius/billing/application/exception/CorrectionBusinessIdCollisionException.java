package ch.admin.bazg.prezius.billing.application.exception;

public class CorrectionBusinessIdCollisionException extends RuntimeException {

    public CorrectionBusinessIdCollisionException(final Throwable cause) {
        super("Correction business ID already exists", cause);
    }
}
