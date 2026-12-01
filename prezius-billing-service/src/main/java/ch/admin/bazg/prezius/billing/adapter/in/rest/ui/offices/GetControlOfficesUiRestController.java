package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.offices;

import ch.admin.bazg.prezius.billing.api.ui.api.ControlOfficeApiApi;
import ch.admin.bazg.prezius.billing.api.ui.model.ControlOffice;
import ch.admin.bazg.prezius.billing.application.ports.in.query.GetAllControlOfficesQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
class GetControlOfficesUiRestController implements ControlOfficeApiApi {
    private final GetAllControlOfficesQuery getAllControlOfficesQuery;
    private final ControlOfficeMapper mapper;

    @Override
    public ResponseEntity<List<ControlOffice>> getControlOffices() {
        return ResponseEntity.ok(getAllControlOfficesQuery.getAllControlOffices()
                .stream()
                .map(mapper::toDto)
                .toList());
    }
}