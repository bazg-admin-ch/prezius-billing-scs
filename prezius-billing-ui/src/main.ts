import { enableProdMode, importProvidersFrom } from '@angular/core';

import {
  appSetup,
  appEnvironment,
  backendServiceEndpointWithoutTrailingSlash,
  authConfig
} from './environments/environment';
import {
  WEBLATE_RESOURCES,
  WeblateTranslationResource,
  LANGUAGE_ENVIRONMENT,
  qdLanguageLoader
} from '@quadrel-enterprise-ui/language';
import { APP_ENVIRONMENT, QdUiModule } from '@quadrel-enterprise-ui/framework';
import { BASE_PATH } from './app/modules/openapi';
import { provideHttpClient, withInterceptorsFromDi } from '@angular/common/http';
import { BrowserModule, bootstrapApplication } from '@angular/platform-browser';
import { AppRoutingModule } from './app/app-routing.module';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ReactiveFormsModule } from '@angular/forms';
import { StoreModule } from '@ngrx/store';
import { featureFlagsReducer } from './app/shared/store/reducers/feature-flags.reducer';
import { EffectsModule } from '@ngrx/effects';
import { FeatureFlagEffect } from './app/shared/store/effects/feature-flag.effect';
import { StoreDevtoolsModule } from '@ngrx/store-devtools';
import { QdAuthModule } from '@quadrel-enterprise-ui/auth';
import { TranslateModule } from '@ngx-translate/core';
import { AppComponent } from './app/app.component';

const appTranslationResource: WeblateTranslationResource = {
  project: 'quadrel',
  component: 'sandbox'
};

if (appSetup.production) {
  enableProdMode();
}

bootstrapApplication(AppComponent, {
  providers: [
    importProvidersFrom(
      BrowserModule,
      AppRoutingModule,
      ReactiveFormsModule,
      StoreModule.forRoot({
        featureFlags: featureFlagsReducer
      }),
      EffectsModule.forRoot([FeatureFlagEffect]),
      StoreDevtoolsModule.instrument({
        name: 'QdAuthSandbox',
        logOnly: appSetup.production,
        connectInZone: true
      }),
      QdUiModule.forRoot(appEnvironment),
      QdAuthModule.forRoot(appSetup, authConfig),
      TranslateModule.forRoot(qdLanguageLoader())
    ),
    {
      provide: WEBLATE_RESOURCES,
      useValue: [appTranslationResource]
    },
    {
      provide: APP_ENVIRONMENT,
      useValue: appEnvironment
    },
    {
      provide: LANGUAGE_ENVIRONMENT,
      useValue: appEnvironment
    },
    {
      provide: BASE_PATH,
      useValue: backendServiceEndpointWithoutTrailingSlash
    },
    provideHttpClient(withInterceptorsFromDi()),
    provideNoopAnimations()
  ]
}).catch(err => console.error(err));
