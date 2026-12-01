package ch.admin.bazg.prezius.billing.application.ports.in.query;

import java.util.Set;

public interface GetCountriesQuery {

    Set<String> getAllCountryCodes();

}
