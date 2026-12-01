package ch.admin.bazg.prezius.billing.adapter.out.rest.datahub;

import lombok.Builder;

import javax.annotation.Nullable;
import java.util.List;

@Builder
record DatahubBusinessPartnerRestDto(
        String id,
        String businessPartnerType,
        @Nullable
        PersonRestDto person,
        @Nullable
        CompanyRestDto company,
        AddressRestDto address,
        @Nullable
        String phoneNumber,
        @Nullable
        String email,
        @Nullable
        String correspondenceLanguage,
        @Nullable
        List<RoleRestDto> roles
){}
