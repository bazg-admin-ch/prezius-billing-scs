import { AppState } from '../reducers/app.reducer';
import { FF_PREZIUS_3_0, featureFlagsSelector } from './feature-flags.selector';

describe('Feature flag selector', (): void => {
  it('givenFeatureFlagsState_whenSelecting_thenFeatureFlagsAreReturned', (): void => {
    const mockState: AppState['featureFlags'] = {
      PREZIUS_TEST_FEATURE_FLAG: true
    };

    expect(featureFlagsSelector.projector(mockState)).toStrictEqual({ PREZIUS_TEST_FEATURE_FLAG: true });
  });

  it('givenMarkManagementFeatureFlag_whenSelecting_thenFeatureFlagValueIsReturned', (): void => {
    const mockState: AppState = {
      featureFlags: {
        PREZIUS_3_0: true
      }
    };

    expect(FF_PREZIUS_3_0(mockState)).toBe(true);
  });
});
