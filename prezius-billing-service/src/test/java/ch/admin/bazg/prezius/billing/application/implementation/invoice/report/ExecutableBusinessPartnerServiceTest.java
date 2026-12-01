package ch.admin.bazg.prezius.billing.application.implementation.invoice.report;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExecutableBusinessPartnerServiceTest {

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();
    private final ExecutableBusinessPartnerService serviceUnderTest = new ExecutableBusinessPartnerService();

    @Test
    void whenIntermediaryBusinessPartnerIsNull_thenReturnNonAggregatedBusinessPartnerInfo() {
        final BusinessPartner businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("BP_1")
                        .name("Partner One"));

        final var result = serviceUnderTest.createExecutableBusinessPartnerInfo(businessPartner, null);

        assertThat(result.executingBusinessPartner()).isEqualTo(businessPartner);
        assertThat(result.encodedAggregatedId()).isEqualTo(businessPartner.getId());
        assertThat(result.aggregatedName()).isEqualTo(businessPartner.getName());
    }

    @Test
    void whenIntermediaryBusinessPartnerIsPresent_thenReturnAggregatedBusinessPartnerInfo() {
        final BusinessPartner businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("1000131418")
                        .name("Partner One"));
        final BusinessPartner intermediaryBusinessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("1000096367")
                        .name("Intermediary Two"));

        final var result = serviceUnderTest.createExecutableBusinessPartnerInfo(businessPartner, intermediaryBusinessPartner);

        assertThat(result.executingBusinessPartner()).isEqualTo(intermediaryBusinessPartner);
        assertThat(result.encodedAggregatedId()).isEqualTo("0GJFJAN0GJGACA");
        assertThat(result.aggregatedName()).isEqualTo("Intermediary Two / Partner One");
    }

    @Test
    void whenIntermediaryBPIsPresentANdIdsInBase36MinimumOrMaximumNumberOfDigits_thenEncodedIdsStillPaddedWithZerosToFourteenCharacters() {
        final BusinessPartner businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("0000000001")
                        .name("Company One"));
        final BusinessPartner intermediaryBusinessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("9999999999")
                        .name("Intermediary"));

        final var result = serviceUnderTest.createExecutableBusinessPartnerInfo(businessPartner, intermediaryBusinessPartner);

        assertThat(result.executingBusinessPartner()).isEqualTo(intermediaryBusinessPartner);
        assertThat(result.encodedAggregatedId()).isEqualTo("4LDQPDR0000001");
        assertThat(result.aggregatedName()).isEqualTo("Intermediary / Company One");
    }

}