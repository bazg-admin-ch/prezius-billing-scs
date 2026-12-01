package ch.admin.bazg.prezius.billing.adapter.in.rest.devops;

import ch.admin.bazg.prezius.billing.application.ports.in.usecase.PublishCreateSalesOrderEventUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Resend Command API", description = "The API for resending commands")
@RestController
@RequestMapping("/api/devops/command/producer")
@RequiredArgsConstructor
class CommandResendDevopsRestController {
    private final PublishCreateSalesOrderEventUseCase publishCreateSalesOrderEventUseCase;

    @Operation(summary = "Sent PajarCreateSalesOrderCommand for each given invoice UUID")
    @PostMapping(value = "/createsalesorder")
    @PreAuthorize("hasRoleForAllPartners('errorhandling', 'retry')")
    public ResponseEntity<Void> sendInvoiceCreationCommands(@RequestBody @Size(min = 1, max = 100) final List<@NotBlank String> invoiceIds) {
        try {
            final List<UUID> mappedInvoiceIds = invoiceIds.stream().map(UUID::fromString).toList();
            publishCreateSalesOrderEventUseCase.process(mappedInvoiceIds);
            return ResponseEntity.ok().build();
        } catch (final IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

}
