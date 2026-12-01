import { featureFlagsReceived } from '../actions/feature-flag.action';
import { FeatureFlags } from './app.reducer';
import { featureFlagsReducer, initialFeatureFlagsState } from './feature-flags.reducer';

describe('FeatureFlag Reducer Test', (): void => {
  it('givenUnknownAction_whenReducing_thenInitialStateIsReturned', (): void => {
    const action = {
      PREZIUS_3_0: false,
      DFEA_4475_CORRECTION_OF_BILLINGS: false
    } as any;

    const state = featureFlagsReducer(initialFeatureFlagsState, action);

    expect(state).toBe(initialFeatureFlagsState);
  });

  it('givenReceivedFeatureFlags_whenReducing_thenFeatureFlagsStateIsUpdated', (): void => {
    const action = featureFlagsReceived({
      featureFlags: {
        PREZIUS_3_0: true,
        DFEA_4475_CORRECTION_OF_BILLINGS: true,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true
      } as FeatureFlags
    });

    const state = featureFlagsReducer(initialFeatureFlagsState, action);

    expect(state).toStrictEqual({
      PREZIUS_3_0: true,
      DFEA_4475_CORRECTION_OF_BILLINGS: true,
      DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true
    });
  });
});
