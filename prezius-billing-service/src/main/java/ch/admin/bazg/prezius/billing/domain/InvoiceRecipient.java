package ch.admin.bazg.prezius.billing.domain;

public interface InvoiceRecipient {

    String getId();

    String getName();

    String getAddressStreet();

    String getAddressNumber();

    String getAddressZipCode();

    String getAddressCity();

    String getAddressCountry();

    String getCorrespondenceLanguage();

    default String getPhoneNumber() {
        return null;
    }

    default String getEmail() {
        return null;
    }
}
