import { createReducer, on } from '@ngrx/store';
import { featureFlagsReceived, loadFeatureFlagsFailed } from '../actions/feature-flag.action';
import { FeatureFlags } from './app.reducer';

export const initialFeatureFlagsState: FeatureFlags = {
  PREZIUS_3_0: false,
  DFEA_4475_CORRECTION_OF_BILLINGS: false,
  DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false
};

export const featureFlagsReducer = createReducer(
  initialFeatureFlagsState,
  on(featureFlagsReceived, (state: FeatureFlags, { featureFlags }: { featureFlags: FeatureFlags }): FeatureFlags => ({
    ...state,
    ...featureFlags
  })),
  on(loadFeatureFlagsFailed, (state: FeatureFlags): FeatureFlags => ({
    ...state
  }))
);
