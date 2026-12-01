export type FeatureFlags = { readonly [key: string]: boolean };

export interface AppState {
  readonly featureFlags: FeatureFlags;
}
