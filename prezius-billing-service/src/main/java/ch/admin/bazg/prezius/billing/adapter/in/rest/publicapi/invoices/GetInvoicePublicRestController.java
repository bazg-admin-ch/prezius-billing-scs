package ch.admin.bazg.prezius.billing.adapter.in.rest.publicapi.invoices;

import ch.admin.bazg.prezius.billing.application.ports.in.query.GetInvoiceByIdQuery;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Invoice API", description = "The API for invoices")
@RestController
@RequestMapping("/api/public/invoices")
@RequiredArgsConstructor
class GetInvoicePublicRestController {

    private final InvoicePublicRestDtoMapper publicRestDtoMapper;
    private final GetInvoiceByIdQuery getInvoiceByIdQuery;

    @Operation(summary = "Get a single invoice")
    @GetMapping(value = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<InvoicePublicRestDto> getOne(@PathVariable final UUID id) {
        return new ResponseEntity<>(publicRestDtoMapper.toDto(getInvoiceByIdQuery.getById(id)), HttpStatus.OK);
    }

}
