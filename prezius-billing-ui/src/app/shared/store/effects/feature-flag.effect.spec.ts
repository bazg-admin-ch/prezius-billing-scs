import { TestBed } from '@angular/core/testing';
import { provideMockActions } from '@ngrx/effects/testing';
import { Action } from '@ngrx/store';
import { Observable, throwError } from 'rxjs';
import { TestScheduler } from 'rxjs/internal/testing/TestScheduler';
import { FeatureFlagsService } from '../../../services/feature-flags.service';
import { featureFlagsReceived, loadFeatureFlags, loadFeatureFlagsFailed } from '../actions/feature-flag.action';
import { FeatureFlags } from '../reducers/app.reducer';
import { FeatureFlagEffect } from './feature-flag.effect';

describe('Feature Flag Effects', (): void => {
  let actions$: Observable<Action>;
  let mockFeatureFlagsService: jest.Mocked<Pick<FeatureFlagsService, 'getFeatureFlags'>>;
  let effects: FeatureFlagEffect;
  let testScheduler: TestScheduler;

  beforeEach((): void => {
    actions$ = new Observable<Action>();
    mockFeatureFlagsService = {
      getFeatureFlags: jest.fn()
    };

    TestBed.configureTestingModule({
      providers: [
        FeatureFlagEffect,
        provideMockActions(() => actions$),
        {
          provide: FeatureFlagsService,
          useValue: mockFeatureFlagsService
        }
      ]
    });

    effects = TestBed.inject(FeatureFlagEffect);
    testScheduler = new TestScheduler((actual: unknown, expected: unknown): void => {
      expect(actual).toEqual(expected);
    });
  });

  it('givenSuccessfulResponse_whenLoadFeatureFlagsIsDispatched_thenFeatureFlagsReceivedIsEmitted', (): void => {
    testScheduler.run(({ cold, hot, expectObservable }): void => {
      actions$ = hot('-a', { a: loadFeatureFlags() });
      mockFeatureFlagsService.getFeatureFlags.mockReturnValue(cold('--a|', { a: {} as FeatureFlags }));

      expectObservable(effects.loadFeatureFlags$).toBe('---c', {
        c: featureFlagsReceived({ featureFlags: {} })
      });
    });
  });

  it('givenFailedResponse_whenLoadFeatureFlagsIsDispatched_thenLoadFeatureFlagsFailedIsEmitted', (): void => {
    const consoleErrorSpy = jest.spyOn(console, 'error').mockImplementation((): void => undefined);

    testScheduler.run(({ hot, expectObservable }): void => {
      const mockError = new Error('request failed');
      actions$ = hot('-a', { a: loadFeatureFlags() });
      mockFeatureFlagsService.getFeatureFlags.mockReturnValue(throwError(() => mockError));

      expectObservable(effects.loadFeatureFlags$).toBe('-c', {
        c: loadFeatureFlagsFailed({ error: mockError })
      });
    });

    consoleErrorSpy.mockRestore();
  });
});
