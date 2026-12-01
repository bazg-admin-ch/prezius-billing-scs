package ch.admin.bazg.prezius.billing.domain.domainservice;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public class BusinessIdGenerator {

    private static final String ENTITY_BUSINESS_SIGN_SINGLE = "IS";
    private static final String ENTITY_BUSINESS_SIGN_GROUP = "IG";
    private static final String ENTITY_CORRECTION_BUSINESS_SIGN = "IC";
    private static final SecureRandom random = new SecureRandom();

    public static String generateBusinessId(final boolean single, final String officeCode, final LocalDateTime dateTime) {
        return dateTime.format(DateTimeFormatter.ofPattern("yyMMdd")) +
                "-" +
                "PM" +
                (single ? ENTITY_BUSINESS_SIGN_SINGLE : ENTITY_BUSINESS_SIGN_GROUP) +
                "-" +
                officeCode +
                "-" +
                "%06d".formatted(random.nextInt(0, 999999));
    }

    public static String generateCorrectionBusinessId(final String officeCode, final LocalDateTime dateTime) {
        return dateTime.format(DateTimeFormatter.ofPattern("yyMMdd")) +
                "-" +
                "PM" +
                ENTITY_CORRECTION_BUSINESS_SIGN +
                "-" +
                officeCode +
                "-" +
                "%06d".formatted(random.nextInt(0, 999999));
    }
}
