package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.order;

import ch.admin.bazg.prezius.billing.api.ui.api.GetOrderIdByOrderBusinessIdUiApiApi;
import ch.admin.bazg.prezius.billing.api.ui.model.GetOrderIdResponseDto;
import ch.admin.bazg.prezius.billing.api.ui.model.OrderType;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetOrderIdQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GetOrderIdUiRestController implements GetOrderIdByOrderBusinessIdUiApiApi {

    private final GetOrderIdQuery getOrderIdQuery;

    @Override
    @PreAuthorize("hasRole('billing', 'read')")
    public ResponseEntity<GetOrderIdResponseDto> getByOrderBusinessId(final OrderType orderType, final String orderBusinessId) {
        final var domainOrderType = ch.admin.bazg.prezius.common.domain.order.OrderType.valueOf(orderType.getValue());
        final var orderId = getOrderIdQuery.getByOrderBusinessId(domainOrderType, orderBusinessId);
        final var response = GetOrderIdResponseDto.builder().orderId(orderId).build();
        return ResponseEntity.ok(response);
    }
}
