package ch.admin.bazg.prezius.billing.domain.exception;

import ch.admin.bazg.prezius.common.exceptions.PreziusBusinessLogicException;

public class InvalidAddressCountryForVatCalculationException extends PreziusBusinessLogicException {

    private static final String TEMPLATE_MESSAGE = "Passed invalid country %s. The address country (Ex. CH, LI or IT) needs to be specified to calculate the VAT.";

    public InvalidAddressCountryForVatCalculationException(final String invalidAddressCountry) {
        super(TEMPLATE_MESSAGE.formatted(invalidAddressCountry));
    }
}
