package ch.admin.bazg.prezius.billing.adapter.out.jpa;

import ch.admin.bazg.prezius.common.domain.register.AgreementType;
import ch.admin.bazg.prezius.common.domain.register.LicenceType;
import ch.admin.bazg.prezius.common.domain.register.MarkType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistrationDetailTypeConverterTest {
    private final RegistrationDetailTypeConverter converter = new RegistrationDetailTypeConverter();

    @Test
    void convertToEntityAttribute_whenStringRESPONSIBILITY_MARK_thenConvertToMarkType() {
        final var detailsType = converter.convertToEntityAttribute("MarkType#RESPONSIBILITY_MARK");

        assertThat(detailsType).isEqualTo(MarkType.RESPONSIBILITY_MARK);
    }

    @Test
    void convertToEntityAttribute_whenStringASSAYER_LICENCE_thenConvertToLicenceType() {
        final var detailsType = converter.convertToEntityAttribute("LicenceType#ASSAYER_LICENCE");

        assertThat(detailsType).isEqualTo(LicenceType.ASSAYER_LICENCE);
    }

    @Test
    void convertToEntityAttribute_whenStringAgreement_thenConvertToAgreementType() {
        final var detailsType = converter.convertToEntityAttribute("AgreementType#AGREEMENT_TYPE_ONE");

        assertThat(detailsType).isEqualTo(AgreementType.AGREEMENT_TYPE_ONE);
    }

    @Test
    void convertToEntityAttribute_whenNullOrEmpty_thenReturnNull() {
        assertThat(converter.convertToEntityAttribute(null)).isNull();
        assertThat(converter.convertToEntityAttribute("")).isNull();
    }

    @Test
    void convertToEntityAttribute_whenInvalidFormat_thenThrowException() {
        assertThatThrownBy(() -> converter.convertToEntityAttribute("#NAME"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> converter.convertToEntityAttribute("java.lang.String#"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void convertToEntityAttribute_whenSimpleNameExistsButIsNotEnum_thenThrowException() {
        // java.lang.String exists but is not an enum
        assertThatThrownBy(() -> converter.convertToEntityAttribute("String#CASE"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void convertToEntityAttribute_whenSimpleNameIsEnumButNotRegistrationDetailType_thenThrowException() {
        // java.time.Month is an enum but does not implement RegistrationDetailType
        assertThatThrownBy(() -> converter.convertToEntityAttribute("Month#JANUARY"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void convertToEntityAttribute_whenEnumNameDoesNotExist_thenThrowException() {
        // Valid alias, but invalid enum constant -> Enum.valueOf throws IllegalArgumentException
        assertThatThrownBy(() -> converter.convertToEntityAttribute("MarkType#NOT_A_REAL_CONSTANT"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void convertToDatabaseColumn_whenValidEnum_thenReturnAliasedString() {
        assertThat(converter.convertToDatabaseColumn(MarkType.RESPONSIBILITY_MARK)).isEqualTo("MarkType#RESPONSIBILITY_MARK");
        assertThat(converter.convertToDatabaseColumn(LicenceType.ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING)).isEqualTo("LicenceType#ADDITIONAL_LICENCE_FOR_TRADING_IN_BANKING");
        assertThat(converter.convertToDatabaseColumn(AgreementType.AGREEMENT_TYPE_ONE)).isEqualTo("AgreementType#AGREEMENT_TYPE_ONE");
    }

    @Test
    void convertToDatabaseColumn_whenNull_thenReturnNull() {
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
    }
}