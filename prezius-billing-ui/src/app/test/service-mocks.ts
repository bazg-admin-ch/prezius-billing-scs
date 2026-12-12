import {
  QdAuthConfigState,
  QdAuthenticationService,
  QdAuthorizationService,
  QdClaims,
  QdConfigService,
  QdRoleFilter
} from '@quadrel-enterprise-ui/auth';
import { BehaviorSubject, Observable, of, Subject } from 'rxjs';
import { QdDialogAuthSessionEndService, QdDialogService } from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { Router } from '@angular/router';
import { InvoicesService } from '../services/invoices.service';
import { readJsonFile } from './test-utils';
import { ControlOfficeService } from '../services/control-office.service';
import { AnalysisBillingService } from '../services/analysis-billing.service';
import { HallmarkingBillingService } from '../services/hallmarking-billing.service';
import { ServiceUrlsService } from '../services/service-urls.service';
import { ManualInvoiceService } from '../modules/openapi';
import { FeatureFlagsService } from '../services/feature-flags.service';

export const mockAuthorizationService: Partial<QdAuthorizationService> = {
  hasRole(
    roleFilterOrSystem: QdRoleFilter | QdRoleFilter['system'],
    resource?: QdRoleFilter['resource'],
    operation?: QdRoleFilter['operation']
  ): Observable<boolean> {
    return of(true);
  },
  hasRoleForAllPartners(
    roleFilterOrSystem: QdRoleFilter | QdRoleFilter['system'],
    resource?: QdRoleFilter['resource'],
    operation?: QdRoleFilter['operation']
  ): Observable<boolean> {
    return of(true);
  }
};

export const mockDialogRef: Partial<DialogRef<string>> = {
  closed: of('some-result'),
  keydownEvents: new Subject<KeyboardEvent>()
};

export const mockDialogService: Partial<QdDialogService> = {
  open: jest.fn().mockReturnValue(mockDialogRef),
  pageDialogCanClose$: new Subject(),
  clearPageDialogCanClose: jest.fn()
};

export const mockRouter: Partial<Router> = {
  navigate: jest.fn(),
  events: new Subject()
};

export const mockInvoiceService: Partial<InvoicesService> = {
  invoice$: of(readJsonFile('response/search_invoices.json'))
};

export const mockControlOfficeService: Partial<ControlOfficeService> = {
  controlOffices$: new BehaviorSubject(readJsonFile('response/get_offices.json')),
  isNeOnlyCorrectUser: false
};

export const mockAnalysisBillingService: Partial<AnalysisBillingService> = {
  fetchBillingByOrderId: jest.fn(),
  updateFees: jest.fn(),
  updatePositionFees: jest.fn()
};

export const mockHallmarkingBillingService: Partial<HallmarkingBillingService> = {
  fetchBillingByOrderId: jest.fn()
};

export const fakeAuthenticationService: Partial<QdAuthenticationService> = {
  registerBeforeSessionLogoutHandler: (): void => {},
  getClaims(): Observable<QdClaims> {
    return of();
  }
};

export const fakeLogoutHandler = () => of();

export const fakeAuthSupportService: Partial<QdDialogAuthSessionEndService> = {
  getLogoutHandler: () => fakeLogoutHandler
};

export const fakeConfigService: Partial<QdConfigService> = {
  get config$(): Observable<QdAuthConfigState> {
    return of({} as QdAuthConfigState);
  }
};

export const fakeServiceUrlService: Partial<ServiceUrlsService> = {
  getServiceUrls: jest.fn().mockReturnValue(
    of({
      preziusRegisterServiceBaseUrl: 'http://localhost:4290/prezius-register/',
      preziusApplicationServiceBaseUrl: 'http://localhost:4297/prezius-application/',
      preziusMatchmakingServiceBaseUrl: 'http://localhost:4221/prezius-matchmaking/',
      preziusOrderServiceBaseUrl: 'http://localhost:4200/prezius-order/',
      preziusAnalysisServiceBaseUrl: 'http://localhost:4269/prezius-analysis/',
      preziusReportingServiceBaseUrl: 'http://localhost:4206/prezius-reporting/',
      preziusAuditServiceBaseUrl: 'http://localhost:4265/prezius-audit/'
    })
  )
};

export const mockFeatureFlagsService: Partial<FeatureFlagsService> = {
  getFeatureFlags: jest.fn().mockReturnValue(
    of({
      DFEA_4475_CORRECTION_OF_BILLINGS: true,
      DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true,
      PREZIUS_3_0: true
    })
  )
};

export const mockManualInvoiceService: Partial<ManualInvoiceService> = {
  createManualInvoiceItem: jest.fn().mockReturnValue(of(undefined))
};
