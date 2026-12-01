package ch.admin.bazg.prezius.billing.application.ports.in.query;

import ch.admin.bazg.prezius.billing.domain.BusinessPartner;
import ch.admin.bazg.prezius.common.authorization.AuthorizationInfo;

import java.util.List;

public interface GetBusinessPartnersQuery {

    List<BusinessPartner> getBusinessPartners(AuthorizationInfo authorizationInfo);

}