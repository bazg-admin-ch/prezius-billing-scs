package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import javax.annotation.Nullable;

record AddressRestDto(
        @Nullable
        String street,
        @Nullable
        String number,
        @Nullable
        String zipCode,
        @Nullable
        String city,
        String country
) {}
