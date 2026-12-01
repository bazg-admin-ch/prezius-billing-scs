package ch.admin.bazg.prezius.billing.application.service;

import ch.admin.bazg.prezius.billing.common.generators.AnalysisOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.HallmarkingOrderGenerator;
import ch.admin.bazg.prezius.billing.common.generators.InvoiceItemGenerator;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;

@ExtendWith(MockitoExtension.class)
class AccessibilityServiceTest {

    @InjectMocks
    private AccessibilityService serviceUnderTest;

    private final HallmarkingOrderGenerator hallmarkingOrderGenerator = new HallmarkingOrderGenerator();
    private final AnalysisOrderGenerator analysisOrderGenerator = new AnalysisOrderGenerator();

    @ParameterizedTest(name = "When authorizationInfo.isAllowedToAccess returns {0} then throw exception: {1}")
    @MethodSource("provideArguments")
    void validateAccessibility_whenPassedAnOrder(final boolean hasAccessReturn, final boolean expectedHasAccess) {
        final var hallmarkingOrder = hallmarkingOrderGenerator.generate();
        final AuthorizationInfo mockAuthorizationInfo = Mockito.mock();
        doReturn(hasAccessReturn).when(mockAuthorizationInfo)
                                 .isAllowedToAccess(any(), anyString(), any());

        if (expectedHasAccess) {
            assertDoesNotThrow(() -> serviceUnderTest.validateAccessibility(hallmarkingOrder, mockAuthorizationInfo));
        } else {
            assertThrows(AccessDeniedException.class, () -> serviceUnderTest.validateAccessibility(hallmarkingOrder, mockAuthorizationInfo));
        }
    }

    @ParameterizedTest(name = "When authorizationInfo.isAllowedToAccess returns {0} then throw exception: {1}")
    @MethodSource("provideArguments")
    void validateAccessibility_whenPassedAnAnalysisOrder(final boolean hasAccessReturn, final boolean expectedHasAccess) {
        final var analysisOrder = analysisOrderGenerator.generate();
        final AuthorizationInfo mockAuthorizationInfo = Mockito.mock();
        doReturn(hasAccessReturn).when(mockAuthorizationInfo)
                                 .isAllowedToAccess(any(), anyString(), any());

        if (expectedHasAccess) {
            assertDoesNotThrow(() -> serviceUnderTest.validateAccessibility(analysisOrder, mockAuthorizationInfo));
        } else {
            assertThrows(AccessDeniedException.class, () -> serviceUnderTest.validateAccessibility(analysisOrder, mockAuthorizationInfo));
        }
    }


    @ParameterizedTest(name = "When authorizationInfo.isAllowedToAccess returns {0} then throw exception: {1}")
    @MethodSource("provideArguments")
    void validateAccessibility_whenPassedAnInvoiceItem(final boolean hasAccessReturn, final boolean expectedHasAccess) {
        final var invoiceItem = InvoiceItemGenerator.generateForHallmarking();
        final AuthorizationInfo mockAuthorizationInfo = Mockito.mock();
        doReturn(hasAccessReturn).when(mockAuthorizationInfo)
                                 .isAllowedToAccess(any(), anyString(), any());

        if (expectedHasAccess) {
            assertDoesNotThrow(() -> serviceUnderTest.validateAccessibility(invoiceItem, mockAuthorizationInfo));
        } else {
            assertThrows(AccessDeniedException.class, () -> serviceUnderTest.validateAccessibility(invoiceItem, mockAuthorizationInfo));
        }
    }

    private static Stream<Arguments> provideArguments() {
        final boolean hasAccessReturnsTrue = true;
        final boolean hasAccessReturnsFalse = false;
        final boolean expectValid = true;
        final boolean expectNotValid = false;
        return Stream.of(
                Arguments.of(hasAccessReturnsTrue, expectValid),
                Arguments.of(hasAccessReturnsFalse, expectNotValid));
    }

}