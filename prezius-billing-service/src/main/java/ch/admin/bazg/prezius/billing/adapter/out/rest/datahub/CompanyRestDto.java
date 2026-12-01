package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import javax.annotation.Nullable;

record CompanyRestDto(
        String name,
        @Nullable
        String legalForm
) {}
