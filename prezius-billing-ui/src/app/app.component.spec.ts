import { ComponentFixture, TestBed } from '@angular/core/testing';
import { NO_ERRORS_SCHEMA } from '@angular/core';
import { Router } from '@angular/router';
import { MockStore, provideMockStore } from '@ngrx/store/testing';
import { StoreModule } from '@ngrx/store';
import { TranslateModule, TranslateService } from '@ngx-translate/core';
import { QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import { QdDialogAuthSessionEndService, QdShellConfig } from '@quadrel-enterprise-ui/framework';
import { of } from 'rxjs';
import { AppComponent } from './app.component';
import { ServiceUrlsService } from './services/service-urls.service';
import {
  fakeAuthenticationService,
  fakeAuthSupportService,
  fakeConfigService,
  fakeServiceUrlService,
  mockRouter
} from './test/service-mocks';
import { AppState } from './shared/store/reducers/app.reducer';
import { featureFlagsSelector } from './shared/store/selectors/feature-flags.selector';

const buildProviders = () => [
  { provide: QdDialogAuthSessionEndService, useValue: fakeAuthSupportService },
  { provide: QdAuthenticationService, useValue: fakeAuthenticationService },
  { provide: ServiceUrlsService, useValue: fakeServiceUrlService },
  { provide: QdConfigService, useValue: fakeConfigService },
  { provide: Router, useValue: mockRouter }
];

const createInitialState = (featureFlagEnabled: boolean): AppState => ({
  featureFlags: {
    PREZIUS_3_0: featureFlagEnabled
  }
});

describe('AppComponent', (): void => {
  let component: AppComponent;
  let fixture: ComponentFixture<AppComponent>;
  let authenticationService: QdAuthenticationService;
  let translationService: TranslateService;
  let serviceUrlsService: ServiceUrlsService;
  let store: MockStore<AppState>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [AppComponent, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        ...buildProviders(),
        provideMockStore({
          initialState: createInitialState(true)
        })
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();

    serviceUrlsService = TestBed.inject(ServiceUrlsService);
    authenticationService = TestBed.inject(QdAuthenticationService);
    translationService = TestBed.inject(TranslateService);
    store = TestBed.inject(MockStore);
    store.overrideSelector(featureFlagsSelector, { PREZIUS_3_0: true });
    store.refreshState();

    fixture = TestBed.createComponent(AppComponent);
    component = fixture.componentInstance;
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { assign: jest.fn() }
    });
  });

  it('should create', (): void => {
    expect(component).toBeTruthy();
  });

  it('should test if the registerLogoutHandler is called in ngOnInit', (): void => {
    const registerLogoutHandler = jest.spyOn(authenticationService, 'registerBeforeSessionLogoutHandler');

    component.ngOnInit();

    expect(registerLogoutHandler).toHaveBeenCalled();
  });

  it('should generate the shellConfig when ngOnInit is called', (done: jest.DoneCallback): void => {
    const getClaimsFunction = jest.spyOn(authenticationService, 'getClaims');

    component.ngOnInit();

    expect(getClaimsFunction).toHaveBeenCalledTimes(1);
    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config).toBeTruthy();
      expect(config.serviceNavigation.isInfoActive).toBeFalsy();
      expect(config.serviceNavigation.showLanguages).toBeTruthy();
      expect(config.serviceNavigation.showNotifications).toBeTruthy();
      expect(config.serviceNavigation.showEportalServices).toBeTruthy();
      expect(config.serviceNavigation.showProfile).toBeTruthy();
      expect(config.headerWidget.isDisabled).toBeTruthy();
      expect(config.isFooterSticky).toBeTruthy();
      done();
    });
  });

  it('should show always preziusInfo', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(1);
      expect(config.navigation[0].i18n).toBe('i18n.navigation.preziusInfo');
      expect(config.navigation[0].icon).toBe('circleInfo');
      done();
    });
  });

  it('should show Reporting for EMK with prezius_@reporting_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@reporting_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const reportingItem = config.navigation.find(
        navigationItem => navigationItem.i18n === 'i18n.navigation.reporting'
      );
      expect(reportingItem).toBeTruthy();
      expect(reportingItem?.icon).toBe('analytics');
      done();
    });
  });

  it('should show Order for GP with prezius_@order_#read role in bproles', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@order_#read'] } } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const orderItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.orders');
      expect(orderItem).toBeTruthy();
      expect(orderItem?.icon).toBe('cube');
      done();
    });
  });

  it('should show Order for EMK with prezius_@order_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@order_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const orderItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.orders');
      expect(orderItem).toBeTruthy();
      expect(orderItem?.icon).toBe('cube');
      done();
    });
  });

  it('should show Application for EMK with prezius_@marklicence-application_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(
        of({ userroles: ['prezius_@marklicence-application_#read'], bproles: {} } as unknown as QdClaims)
      );

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.application');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('licenseDraft');
      done();
    });
  });

  it('should show Application for EMK with prezius_@agreement-application_#read role (OR condition)', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@agreement-application_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(
        config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.application')
      ).toBeTruthy();
      done();
    });
  });

  it('should show Application for GP with prezius_@application_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@application_#read'] } } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.application');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('licenseDraft');
      done();
    });
  });

  it('should show Billing for GP with prezius_@billing_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@billing_#read'] } } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.invoices');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('fileText');
      done();
    });
  });

  it('should show Billing for EMK with prezius_@billing_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@billing_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const appItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.invoices');
      expect(appItem).toBeTruthy();
      expect(appItem?.icon).toBe('fileText');
      done();
    });
  });

  it('should show Matchmaking only for EMK with prezius_@bpmatching_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@bpmatching_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const matchItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.matchmaking');
      expect(matchItem).toBeTruthy();
      expect(matchItem?.icon).toBe('circleArrow');
      done();
    });
  });

  it('should not show Matchmaking for GP-only (prezius_@bpmatching_#read only in bproles)', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: { bp1: ['prezius_@bpmatching_#read'] } } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(
        config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.matchmaking')
      ).toBeFalsy();
      done();
    });
  });

  it('should show Analysis only for EMK with prezius_@analysis_#read role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_@analysis_#read'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const analysisItem = config.navigation.find(
        navigationItem => navigationItem.i18n === 'i18n.navigation.protocols'
      );
      expect(analysisItem).toBeTruthy();
      expect(analysisItem?.icon).toBe('task');
      done();
    });
  });

  it('should show Audit for users with the auditcase role', (done: jest.DoneCallback): void => {
    const getServiceUrlsFunction = jest.spyOn(serviceUrlsService, 'getServiceUrls');
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['auditcase'], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      const auditItem = config.navigation.find(navigationItem => navigationItem.i18n === 'i18n.navigation.audit');
      expect(auditItem).toBeTruthy();
      expect(auditItem?.icon).toBe('eye');
      auditItem?.handler();
      expect(getServiceUrlsFunction).toHaveBeenCalled();
      done();
    });
  });

  it('should not show Audit without the auditcase role', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: [], bproles: {} } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.audit')).toBeFalsy();
      done();
    });
  });

  it('should not show Reporting and Analysis for GP-only', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(
      of({
        userroles: [],
        bproles: { bp1: ['prezius_@reporting_#read', 'prezius_@analysis_#read'] }
      } as unknown as QdClaims)
    );

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.reporting')).toBeFalsy();
      expect(config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.protocols')).toBeFalsy();
      done();
    });
  });

  it('should show all 7 items for EMK with all roles present', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(
      of({
        userroles: [
          'prezius_@marklicence-application_#read',
          'prezius_@bpmatching_#read',
          'prezius_@billing_#read',
          'prezius_@reporting_#read',
          'prezius_@order_#read',
          'prezius_@analysis_#read'
        ],
        bproles: {}
      } as unknown as QdClaims)
    );

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(7);

      let capturedHref = '';
      delete (window as { location?: Location }).location;
      Object.defineProperty(window, 'location', {
        configurable: true,
        value: {
          set href(url: string) {
            capturedHref = url;
          }
        }
      });

      const expectedNavigation = [
        { i18n: 'i18n.navigation.preziusInfo', icon: 'circleInfo', url: 'http://localhost:4290/prezius-register/' },
        {
          i18n: 'i18n.navigation.application',
          icon: 'licenseDraft',
          url: 'http://localhost:4297/prezius-application/'
        },
        { i18n: 'i18n.navigation.matchmaking', icon: 'circleArrow', url: 'http://localhost:4221/prezius-matchmaking/' },
        { i18n: 'i18n.navigation.invoices', icon: 'fileText', url: null, isCurrent: true },
        { i18n: 'i18n.navigation.reporting', icon: 'analytics', url: 'http://localhost:4206/prezius-reporting/' },
        { i18n: 'i18n.navigation.orders', icon: 'cube', url: 'http://localhost:4200/prezius-order/' },
        { i18n: 'i18n.navigation.protocols', icon: 'task', url: 'http://localhost:4269/prezius-analysis/' }
      ];

      expectedNavigation.forEach((expected, index): void => {
        const actual = config.navigation[index];
        expect(actual.i18n).toBe(expected.i18n);
        expect(actual.icon).toBe(expected.icon);
        expect(actual.isCurrent).toBe(expected.isCurrent);
        actual.handler();
        if (expected.url !== null) {
          expect(capturedHref).toBe(expected.url);
        } else {
          expect(mockRouter.navigate).toHaveBeenCalledWith(['invoices']);
        }
      });

      done();
    });
  });
});

describe('AppComponent – FF=false (legacy navigation)', (): void => {
  let component: AppComponent;
  let fixture: ComponentFixture<AppComponent>;
  let authenticationService: QdAuthenticationService;
  let serviceUrlsService: ServiceUrlsService;
  let router: Router;
  let store: MockStore<AppState>;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [AppComponent, StoreModule.forRoot({}), TranslateModule.forRoot()],
      providers: [
        ...buildProviders(),
        provideMockStore({
          initialState: createInitialState(false)
        })
      ],
      schemas: [NO_ERRORS_SCHEMA]
    }).compileComponents();

    router = TestBed.inject(Router);
    serviceUrlsService = TestBed.inject(ServiceUrlsService);
    authenticationService = TestBed.inject(QdAuthenticationService);
    store = TestBed.inject(MockStore);
    store.overrideSelector(featureFlagsSelector, { PREZIUS_3_0: false });
    store.refreshState();

    fixture = TestBed.createComponent(AppComponent);
    component = fixture.componentInstance;
    Object.defineProperty(window, 'location', {
      configurable: true,
      value: { assign: jest.fn() }
    });
  });

  it('givenDisabledFeatureFlag_whenNgOnInit_thenLegacyNavigationIsRenderedForUserroles', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_reading_role'] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config).toBeTruthy();
      expect(config.navigation.length).toBe(4);
      done();
    });
  });

  it('givenDisabledFeatureFlag_whenNgOnInit_thenLegacyNavigationShowsOnlyPublicLinksWithoutUserroles', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config).toBeTruthy();
      expect(config.navigation).toHaveLength(2);
      done();
    });
  });

  it('should call the router when the navigation handler of the first entry is called', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [] } as unknown as QdClaims));
    const getServiceUrlsFunction = jest.spyOn(serviceUrlsService, 'getServiceUrls');

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(2);
      config.navigation[0].handler();
      expect(getServiceUrlsFunction).toHaveBeenCalled();
      done();
    });
  });

  it('should call the router when the navigation handler of the second entry is called', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(2);
      config.navigation[1].handler();
      expect(router.navigate).toHaveBeenCalled();
      done();
    });
  });

  it('should call the router when the navigation handler of the third entry is called', (done: jest.DoneCallback): void => {
    const getServiceUrlsFunction = jest.spyOn(serviceUrlsService, 'getServiceUrls');
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_reading_role'] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(4);
      config.navigation[2].handler();
      expect(getServiceUrlsFunction).toHaveBeenCalled();
      done();
    });
  });

  it('should call the router when the navigation handler of the fourth entry is called', (done: jest.DoneCallback): void => {
    const getServiceUrlsFunction = jest.spyOn(serviceUrlsService, 'getServiceUrls');
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_reading_role'] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(4);
      config.navigation[3].handler();
      expect(getServiceUrlsFunction).toHaveBeenCalled();
      done();
    });
  });

  it('givenDisabledFeatureFlag_whenNgOnInit_thenLegacyNavigationIconsAndTranslationsAreUsedForPublicLinks', (done: jest.DoneCallback): void => {
    jest.spyOn(authenticationService, 'getClaims').mockReturnValue(of({ userroles: [] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(2);
      expect(config.navigation[0].icon).toBe('cube');
      expect(config.navigation[0].i18n).toBe('i18n.navigation.orders');
      expect(config.navigation[1].icon).toBe('fileText');
      expect(config.navigation[1].i18n).toBe('i18n.navigation.invoices');
      done();
    });
  });

  it('givenDisabledFeatureFlag_whenNgOnInit_thenLegacyNavigationIconsAndTranslationsAreUsedForRestrictedLinks', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['prezius_reading_role'] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation).toHaveLength(4);
      expect(config.navigation[2].icon).toBe('task');
      expect(config.navigation[2].i18n).toBe('i18n.navigation.protocols');
      expect(config.navigation[3].icon).toBe('analytics');
      expect(config.navigation[3].i18n).toBe('i18n.navigation.reporting');
      done();
    });
  });

  it('givenDisabledFeatureFlag_whenNgOnInit_thenAuditNavigationIsNotRenderedForAuditcaseRole', (done: jest.DoneCallback): void => {
    jest
      .spyOn(authenticationService, 'getClaims')
      .mockReturnValue(of({ userroles: ['auditcase'] } as unknown as QdClaims));

    component.ngOnInit();

    component.shellConfig$.subscribe((config: QdShellConfig): void => {
      expect(config.navigation.some(navigationItem => navigationItem.i18n === 'i18n.navigation.audit')).toBeFalsy();
      done();
    });
  });
});
