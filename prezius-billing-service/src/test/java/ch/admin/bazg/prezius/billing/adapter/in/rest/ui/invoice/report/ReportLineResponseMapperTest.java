package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.invoice.report;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.GenerateInvoiceReportUseCase;
import ch.admin.bazg.prezius.billing.domain.ExternalInvoiceRecipient;
import ch.admin.bazg.prezius.billing.domain.persisted.BusinessPartnerGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ReportLineResponseMapperTest {

    private final ReportLineResponseMapper mapper = new ReportLineResponseMapper();

    private final BusinessPartnerGenerator businessPartnerGenerator = new BusinessPartnerGenerator();

    @Test
    void whenHallmarkingLineItemPassedWithNonNullValues_thenMapToReportLineStringWithLineArticleCode6ndVatCode0() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, expectedDate,
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                BigDecimal.valueOf(467)
        );

        final var resultLine = mapper.toResponseLineString(lineItem);

        assertThat(resultLine).isEqualTo("20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;3;;;1;467;;;467;;;3200;0;0;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;");

    }


    @Test
    void whenLineItemIsPackaging_thenMapToReportLineStringWithLineArticleCode3ndVatCode0() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, expectedDate,
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.PACKING,
                BigDecimal.valueOf(467)
        );

        final var resultLine = mapper.toResponseLineString(lineItem);

        assertThat(resultLine).isEqualTo("20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;4;;;1;467;;;467;;;3200;0;0;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;");

    }

    @Test
    void whenLineItemIsShipping_thenMapToReportLineStringWithLineArticleCode4AndVatCode1() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, expectedDate,
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.SHIPPING,
                BigDecimal.valueOf(467)
        );

        final var resultLine = mapper.toResponseLineString(lineItem);

        assertThat(resultLine).isEqualTo("20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;6;;;1;467;;;467;;;3200;8.1;1;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;");

    }

    @Test
    void whenLineItemIsAnalysis_thenMapToReportLineStringWithLineArticleCode11AndVatCode2() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber("0791234567")
                        .email("intercompany@mail.ch")
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, expectedDate,
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.ANALYSIS,
                BigDecimal.valueOf(467)
        );

        final var resultLine = mapper.toResponseLineString(lineItem);

        assertThat(resultLine).isEqualTo("20240284;20;20240416;;invoiceBusinessId;561.3;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;0791234567;;;;intercompany@mail.ch;;;;;;;;;;;;;1;11;;;1;467;;;467;;;3300;8.1;2;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;");

    }

    @ParameterizedTest
    @CsvSource(value = {"de,D", "fr,F", "it,I", "en,E", "EN,E", "es,F", "null,F"}, nullValues = "null")
    void whenCorrespondenceLanguageOfExecutingBusinessPartner_thenMapToCsvLanguageColumns(final String correspondenceLanguage, final String expectedCsvLanguage) {
        final var businessPartner = businessPartnerGenerator.generate(bp -> bp.correspondenceLanguage(correspondenceLanguage));
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(businessPartner, "abc", "companyName");
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, LocalDate.of(2024, 4, 16),
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                BigDecimal.valueOf(467)
        );

        final String[] columns = mapper.toResponseLineString(lineItem).split(";", -1);

        assertThat(columns[12]).isEqualTo(expectedCsvLanguage);
        assertThat(columns[30]).isEqualTo(expectedCsvLanguage);
    }

    @Test
    void whenExternalRecipientWithoutBusinessPartnerId_thenMapRecipientDataAndLeaveBusinessPartnerIdEmpty() {
        final var externalRecipient = ExternalInvoiceRecipient.builder()
                .name("Max Muster")
                .addressStreet("Bahnhofstrasse")
                .addressNumber("12a")
                .addressCity("Bern")
                .addressZipCode("3003")
                .addressCountry("CH")
                .correspondenceLanguage("de")
                .build();
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(externalRecipient, null, "Max Muster");
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, LocalDate.of(2024, 4, 16),
                "invoiceBusinessId", BigDecimal.valueOf(561.30),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.HALLMARKING,
                BigDecimal.valueOf(467)
        );

        final String[] columns = mapper.toResponseLineString(lineItem).split(";", -1);

        assertThat(columns[12]).isEqualTo("D");
        assertThat(columns[19]).isEmpty();
        assertThat(columns[21]).isEqualTo("Max Muster");
        assertThat(columns[24]).isEqualTo("Bahnhofstrasse 12a");
        assertThat(columns[26]).isEqualTo("3003");
        assertThat(columns[27]).isEqualTo("Bern");
        assertThat(columns[29]).isEqualTo("CH");
        assertThat(columns[30]).isEqualTo("D");
        assertThat(columns[31]).isEmpty();
        assertThat(columns[35]).isEmpty();
    }

    @Test
    void whenPhoneNumberAndEmailIsNull_thenSetToEmptyString() {
        final LocalDate expectedDate = LocalDate.of(2024, 4, 16);
        final var businessPartner = businessPartnerGenerator.generate(
                bp -> bp
                        .id("abc")
                        .name("otherName")
                        .addressStreet("interStreet")
                        .addressNumber("112")
                        .addressZipCode("4001")
                        .addressCity("basel")
                        .addressCountry("switzerland")
                        .phoneNumber(null)
                        .email(null)
                                                                     );
        final var bpInfo = new GenerateInvoiceReportUseCase.BusinessPartnerInfo(
                businessPartner, "1000131418", "companyName"
        );
        final var lineItem = new GenerateInvoiceReportUseCase.InvoiceLineItemOutput(
                20240284, expectedDate,
                "invoiceBusinessId", BigDecimal.valueOf(561),
                bpInfo, GenerateInvoiceReportUseCase.LineArticle.ANALYSIS,
                BigDecimal.valueOf(467)
        );

        final var resultLine = mapper.toResponseLineString(lineItem);

        assertThat(resultLine).isEqualTo("20240284;20;20240416;;invoiceBusinessId;561;;;;;1100;;E;1;;;;;;1000131418;;companyName;;;interStreet 112;;4001;basel;;switzerland;E;;;;;;;;;;;;;;;;;;1;11;;;1;467;;;467;;;3300;8.1;2;;;;;;;;;;;;0;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;;");

    }

}