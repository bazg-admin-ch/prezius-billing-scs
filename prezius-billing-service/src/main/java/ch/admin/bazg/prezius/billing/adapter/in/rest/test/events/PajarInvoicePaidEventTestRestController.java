package ch.admin.bazg.prezius.billing.adapter.in.rest.test.events;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.MarkInvoiceAsPaidUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@Tag(name = "Test Events API")
@RestController
@RequestMapping("/test-api/events")
@Profile("!prod")
@RequiredArgsConstructor
@Validated
class PajarInvoicePaidEventTestRestController {

    private final MarkInvoiceAsPaidUseCase markInvoiceAsPaidUseCase;

    @Operation(summary = "Publishes a PajarInvoicePaidEvent",
               responses = { @ApiResponse(responseCode = "204", description = "Event published") }
    )
    @PostMapping("/pajarinvoicepaid")
    @PreAuthorize("hasRoleForAllPartners('errorhandling', 'retry')")
    public ResponseEntity<Void> publishPajarInvoicePaidEvent(@Valid @RequestBody final PajarInvoicePaidEventRequest request) {
        final LocalDateTime paidAt = request.paidAt() != null ? request.paidAt() : LocalDateTime.now();
        markInvoiceAsPaidUseCase.process(request.externalInvoiceId(), paidAt);
        return ResponseEntity.noContent().build();
    }


    record PajarInvoicePaidEventRequest(
            @NotBlank(message = "externalInvoiceId is required") String externalInvoiceId,
            LocalDateTime paidAt
    ) {}

}

