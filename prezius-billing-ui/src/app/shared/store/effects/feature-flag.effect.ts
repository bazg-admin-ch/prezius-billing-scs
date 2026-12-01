import { Injectable, inject } from '@angular/core';
import { Actions, createEffect, ofType } from '@ngrx/effects';
import { of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';
import { FeatureFlagsService } from '../../../services/feature-flags.service';
import { featureFlagsReceived, loadFeatureFlags, loadFeatureFlagsFailed } from '../actions/feature-flag.action';
import { FeatureFlags } from '../reducers/app.reducer';

@Injectable()
export class FeatureFlagEffect {
  private readonly actions$ = inject(Actions);
  private readonly featureFlagsService = inject(FeatureFlagsService);

  readonly loadFeatureFlags$ = createEffect(() =>
    this.actions$.pipe(
      ofType(loadFeatureFlags),
      switchMap(() =>
        this.featureFlagsService.getFeatureFlags().pipe(
          map((featureFlags: FeatureFlags) => featureFlagsReceived({ featureFlags })),
          catchError((error: unknown) => {
            console.error('Could not fetch featureFlags', error);
            return of(loadFeatureFlagsFailed({ error }));
          })
        )
      )
    )
  );
}
