import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { readJsonFile } from '../test/test-utils';
import { appEnvironment, backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { ControlOfficeService } from './control-office.service';
import { QdAuthorizationService, QdRoleFilter, QdRoleFilterMatcher } from '@quadrel-enterprise-ui/auth';
import { mockAuthorizationService } from '../test/service-mocks';
import { BASE_PATH, ControlOfficeAPIService } from '../modules/openapi';
import { Observable, of } from 'rxjs';

interface BillingRoles {
  readonly hasNeRole: boolean;
  readonly hasBazgRole: boolean;
  readonly hasTenantlessRole: boolean;
}

function createControlOfficeServiceWithBillingRoles(
  roles: BillingRoles,
  operation: 'read' | 'update' | 'correct' = 'update'
): ControlOfficeService {
  const hasRoleForAllPartners = (roleFilter: QdRoleFilter): Observable<boolean> => {
    if (roleFilter.resource !== 'billing' || roleFilter.operation !== operation) {
      return of(false);
    }
    if (roleFilter.tenant === 'NE') {
      return of(roles.hasNeRole);
    }
    if (roleFilter.tenant === 'BAZG') {
      return of(roles.hasBazgRole);
    }
    if (roleFilter.tenant === QdRoleFilterMatcher.ALL) {
      return of(roles.hasTenantlessRole);
    }
    return of(false);
  };
  TestBed.resetTestingModule();
  TestBed.configureTestingModule({
    imports: [HttpClientTestingModule],
    providers: [
      { provide: QdAuthorizationService, useValue: { hasRoleForAllPartners } },
      ControlOfficeAPIService,
      { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
    ]
  });
  return TestBed.inject(ControlOfficeService);
}

describe('ControlOfficeService isNeOnlyUser', (): void => {
  it('when user has billing update role only for tenant NE, then user is NE only', (): void => {
    const service = createControlOfficeServiceWithBillingRoles({
      hasNeRole: true,
      hasBazgRole: false,
      hasTenantlessRole: false
    });

    expect(service.isNeOnlyUser).toBe(true);
  });

  it('when user has billing update role only for tenant BAZG, then user is not NE only', (): void => {
    const service = createControlOfficeServiceWithBillingRoles({
      hasNeRole: false,
      hasBazgRole: true,
      hasTenantlessRole: false
    });

    expect(service.isNeOnlyUser).toBe(false);
  });

  it('when user has billing update roles for tenants NE and BAZG, then user is not NE only', (): void => {
    const service = createControlOfficeServiceWithBillingRoles({
      hasNeRole: true,
      hasBazgRole: true,
      hasTenantlessRole: false
    });

    expect(service.isNeOnlyUser).toBe(false);
  });

  it('when user has tenant-less billing update role, then user is not NE only', (): void => {
    const service = createControlOfficeServiceWithBillingRoles({
      hasNeRole: true,
      hasBazgRole: true,
      hasTenantlessRole: true
    });

    expect(service.isNeOnlyUser).toBe(false);
  });

  it('when user has no billing update role, then user is not NE only', (): void => {
    const service = createControlOfficeServiceWithBillingRoles({
      hasNeRole: false,
      hasBazgRole: false,
      hasTenantlessRole: false
    });

    expect(service.isNeOnlyUser).toBe(false);
  });
});

describe('ControlOfficeService isNeOnlyReadUser', (): void => {
  it('when user has billing read role only for tenant NE, then user is NE only read user', (): void => {
    const service = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: false },
      'read'
    );

    expect(service.isNeOnlyReadUser).toBe(true);
  });

  it('when user has billing read role only for tenant BAZG, then user is not NE only read user', (): void => {
    const service = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: false, hasBazgRole: true, hasTenantlessRole: false },
      'read'
    );

    expect(service.isNeOnlyReadUser).toBe(false);
  });

  it('when user has billing read roles for tenants NE and BAZG, then user is not NE only read user', (): void => {
    const service = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: true, hasTenantlessRole: false },
      'read'
    );

    expect(service.isNeOnlyReadUser).toBe(false);
  });

  it('when user has tenant-less billing read role, then user is not NE only read user', (): void => {
    const service = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: true },
      'read'
    );

    expect(service.isNeOnlyReadUser).toBe(false);
  });

  it('when user has only billing update role for tenant NE, then user is not NE only read user', (): void => {
    const service = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: false },
      'update'
    );

    expect(service.isNeOnlyReadUser).toBe(false);
  });
});

describe('ControlOfficeService isNeOnlyCorrectUser', (): void => {
  it('when user has billing correct role only for tenant NE, then user is NE only correct user', (): void => {
    const service: ControlOfficeService = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: false },
      'correct'
    );

    expect(service.isNeOnlyCorrectUser).toBe(true);
  });

  it('when user has billing correct role only for tenant BAZG, then user is not NE only correct user', (): void => {
    const service: ControlOfficeService = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: false, hasBazgRole: true, hasTenantlessRole: false },
      'correct'
    );

    expect(service.isNeOnlyCorrectUser).toBe(false);
  });

  it('when user has billing correct roles for tenants NE and BAZG, then user is not NE only correct user', (): void => {
    const service: ControlOfficeService = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: true, hasTenantlessRole: false },
      'correct'
    );

    expect(service.isNeOnlyCorrectUser).toBe(false);
  });

  it('when user has tenant-less billing correct role, then user is not NE only correct user', (): void => {
    const service: ControlOfficeService = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: true },
      'correct'
    );

    expect(service.isNeOnlyCorrectUser).toBe(false);
  });

  it('when user has only billing update role for tenant NE, then user is not NE only correct user', (): void => {
    const service: ControlOfficeService = createControlOfficeServiceWithBillingRoles(
      { hasNeRole: true, hasBazgRole: false, hasTenantlessRole: false },
      'update'
    );

    expect(service.isNeOnlyCorrectUser).toBe(false);
  });
});

describe('ControlOfficeService', (): void => {
  let service: ControlOfficeService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        {
          provide: QdAuthorizationService,
          useValue: mockAuthorizationService
        },
        {
          provide: ControlOfficeService
        },
        ControlOfficeAPIService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([ControlOfficeService], (controlOfficeService: ControlOfficeService): void => {
    service = controlOfficeService;
  }));

  it('when called fetchControlOffices() then call correct endpoint and return response', done => {
    const mockResponse = readJsonFile('response/get-control-offices.json');

    service.fetchControlOffices().subscribe(data => {
      expect(data).toBe(mockResponse);
      done();
    });

    const request = httpTestingController.expectOne(`${appEnvironment.BACKEND_SERVICE_API}api/ui/offices`);
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
