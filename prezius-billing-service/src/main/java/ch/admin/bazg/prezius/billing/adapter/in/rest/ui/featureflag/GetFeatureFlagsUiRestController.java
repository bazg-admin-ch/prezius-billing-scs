package ch.admin.bazg.prezius.billing.adapter.in.rest.ui.featureflag;

import ch.admin.bazg.prezius.billing.api.ui.api.EndpointsForFeaturesApi;
import ch.admin.bazg.prezius.billing.api.ui.model.Format;
import ch.admin.bazg.prezius.billing.config.FeatureFlags;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;

import static java.util.stream.Collectors.toMap;

@RestController
@RequiredArgsConstructor
class GetFeatureFlagsUiRestController implements EndpointsForFeaturesApi {
    
    @Override
    public ResponseEntity<Map<String, Boolean>> getFeatureFlags(final Format format) {
        final Map<String, Boolean> features = Arrays.stream(FeatureFlags.values())
                .collect(toMap(FeatureFlags::name, flag -> getIsActive(format, flag)));

        return ResponseEntity.ok(features);
    }

    private boolean getIsActive(final Format format, final FeatureFlags flag) {
        return switch (format) {
            case ALL_ENABLED -> true;
            case ALL_DISABLED -> false;
            case DEFAULT -> flag.isActive();
        };
    }
}
