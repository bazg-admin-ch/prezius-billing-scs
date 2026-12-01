package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import ch.admin.bazg.prezius.billing.application.ports.out.GetBusinessPartnersRemotePort;
import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.billing.domain.valueobjects.ControlOfficeGroup;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Profile("datahub-mock")
@Service
@Slf4j
class GetBusinessPartnerRemotePortMock implements GetBusinessPartnersRemotePort {

    private final List<BusinessPartner> sampleBps = Arrays.asList(
            new BusinessPartner("1000131412", "Altersheim Mels", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.NE),
            new BusinessPartner("1000131417", "BAUMET AG", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000131418", "MET Asset Management Holding AG", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BAZG),
            new BusinessPartner("1000131419", "Bricona met GmbH", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000131423", "Verein Schlau", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000131422", "Benita Edel", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000096366", "Pinguin Test 1 CS", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000096367", "Pinguin Test 2 CS", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH),
            new BusinessPartner("1000096368", "Pinguin Test 3 CS", "Street", "17", "1234", "Vessy", "CH", "+41790000000", "email@bazg.ch", "FR", ControlOfficeGroup.BOTH));

    @PostConstruct
    void postConstruct() {
        log.info("Using {} implementation for {}", this.getClass().getSimpleName(), DataHubBusinessPartnerRestApiAdapter.class.getSimpleName());
    }

    @Override
    public List<BusinessPartner> getAll() {
        return sampleBps;
    }

    @Override
    public Optional<BusinessPartner> getById(final String id) {
        return sampleBps.stream()
                        .filter(bp -> bp.getId().equals(id))
                        .findFirst();
    }
}
