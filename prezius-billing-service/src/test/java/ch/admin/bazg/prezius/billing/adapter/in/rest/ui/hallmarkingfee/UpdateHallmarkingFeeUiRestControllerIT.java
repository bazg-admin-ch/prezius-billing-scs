package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.hallmarkingfee;

import ch.admin.bazg.prezius.billing.adapter.in.rest.ui.TestFileUtils;
import ch.admin.bazg.prezius.billing.application.ports.out.external.GetHallmarkingOrderPort;
import ch.admin.bazg.prezius.billing.common.ITBase;
import ch.admin.bazg.prezius.billing.domain.HallmarkingFee;
import ch.admin.bazg.prezius.billing.domain.valueobjects.HallmarkingOrder;
import ch.admin.bit.jeap.security.resource.semanticAuthentication.SemanticApplicationRole;
import ch.admin.bit.jeap.security.resource.token.JeapAuthenticationToken;
import ch.admin.bit.jeap.security.test.resource.JeapAuthenticationTestTokenBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class UpdateHallmarkingFeeUiRestControllerIT extends ITBase {

    private static final String API_PATH = "/api/ui/hallmarking-orders/%s/fees";
    private static final SemanticApplicationRole PREZIUS_BILLING_UPDATE_ROLE = SemanticApplicationRole.builder()
                                                                                               .system("prezius")
                                                                                               .tenant(null)
                                                                                               .resource("billing")
                                                                                               .operation("update")
                                                                                               .build();
    private static final SemanticApplicationRole PREZIUS_BILLING_UPDATE_ROLE_TENANT_BAZG = SemanticApplicationRole.builder()
                                                                                                           .system("prezius")
                                                                                                           .tenant("BAZG")
                                                                                                           .resource("billing")
                                                                                                           .operation("update")
                                                                                                           .build();
    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private GetHallmarkingOrderPort getHallmarkingOrderPort;

    @Test
    void updateHallmarkingFee_whenRightRole_thenReturn200() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withBusinessPartnerRoles("123", PREZIUS_BILLING_UPDATE_ROLE)
                .build();
        final HallmarkingOrder order = hallmarkingOrderGenerator.generate(o -> o.businessPartnerId("123"));
        final UUID orderId = order.orderId();
        storageHelper.store(feeGenerator.generateForHallmarking(hf -> hf.orderId(orderId)));
        final String mockRequestBody = TestFileUtils.readRequestJson("update-hallmarking-fees.json");
        final var url = API_PATH.formatted(orderId);

        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(put(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(mockRequestBody))

                        .andExpect(status().isOk());
            final Optional<HallmarkingFee> updatedHallmarkingFeeOptional = hallmarkingFeeRepository.findByOrderId(orderId);
            assertThat(updatedHallmarkingFeeOptional).isPresent();
            final HallmarkingFee updatedHallmarkingFee = updatedHallmarkingFeeOptional.get();
            assertThat(updatedHallmarkingFee.getAdditionalContractFee()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.isTransferFeePackageActivated()).isTrue();
            assertThat(updatedHallmarkingFee.getPackingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.getOnSiteTransferFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.getOnSiteControlHallmarkingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
        });
    }


    @Test
    void updateHallmarkingFee_whenMatchingTenantRole_thenReturn200() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder.create().withUserRoles(PREZIUS_BILLING_UPDATE_ROLE_TENANT_BAZG).build();

        final HallmarkingOrder order = hallmarkingOrderGenerator.generate(o -> o.businessPartnerId("123"));
        final UUID orderId = order.orderId();
        storageHelper.store(feeGenerator.generateForHallmarking(hf -> hf.orderId(orderId)));
        final String mockRequestBody = TestFileUtils.readRequestJson("update-hallmarking-fees.json");
        final var url = API_PATH.formatted(orderId);

        when(getHallmarkingOrderPort.getById(orderId)).thenReturn(order);

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(put(url)
                                         .with(authentication(jeapAuthenticationToken))
                                         .contentType(MediaType.APPLICATION_JSON)
                                         .content(mockRequestBody))

                        .andExpect(status().isOk());
            final Optional<HallmarkingFee> updatedHallmarkingFeeOptional = hallmarkingFeeRepository.findByOrderId(orderId);
            assertThat(updatedHallmarkingFeeOptional).isPresent();
            final HallmarkingFee updatedHallmarkingFee = updatedHallmarkingFeeOptional.get();
            assertThat(updatedHallmarkingFee.getAdditionalContractFee()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.isTransferFeePackageActivated()).isTrue();
            assertThat(updatedHallmarkingFee.getPackingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.getOnSiteTransferFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
            assertThat(updatedHallmarkingFee.getOnSiteControlHallmarkingFeeHours()).usingComparator(BigDecimal::compareTo).isEqualTo(BigDecimal.ONE);
        });
    }

    @Test
    void updateHallmarkingFee_whenUserHasNoRole_thenReturn403() {
        final JeapAuthenticationToken jeapAuthenticationToken = JeapAuthenticationTestTokenBuilder
                .create()
                .withUserRoles(SemanticApplicationRole.builder()
                                                      .system("prezius")
                                                      .resource("billing")
                                                      .operation("test")
                                                      .build())
                .build();
        final String mockRequestBody = TestFileUtils.readRequestJson("update-hallmarking-fees.json");
        final var url = API_PATH.formatted(UUID.randomUUID());

        assertDoesNotThrow(() -> {
            this.mockMvc.perform(put(url).with(authentication(jeapAuthenticationToken)).contentType(MediaType.APPLICATION_JSON)
                        .content(mockRequestBody))
                        .andExpect(status().isForbidden());

            verify(getHallmarkingOrderPort, never()).getById(any());
        });
    }

}
