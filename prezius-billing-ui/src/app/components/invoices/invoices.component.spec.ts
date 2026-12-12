import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideMockStore } from '@ngrx/store/testing';
import { StoreModule } from '@ngrx/store';
import { QD_FILE_MANAGER_TOKEN, QdDialogService, QdTreeModule } from '@quadrel-enterprise-ui/framework';
import { HttpClientModule } from '@angular/common/http';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { InvoicesComponent } from './invoices.component';
import { InvoicesService } from '../../services/invoices.service';
import { mockAuthorizationService, mockControlOfficeService, mockDialogService } from '../../test/service-mocks';
import { ControlOfficeService } from '../../services/control-office.service';
import { BusinessPartnerService } from '../../services/businesspartner.service';
import { BusinessPartnerUiRestDto, CountriesService, SearchInvoiceResponseItemDto } from '../../modules/openapi';
import { BehaviorSubject, Observable, of, take } from 'rxjs';
import { readJsonFile } from '../../test/test-utils';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { FeatureFlagsService } from '../../services/feature-flags.service';
import { BROWSER_WINDOW, BrowserWindow } from '../../services/browser-window';
import { CorrectionConfirmationDialogComponent } from './correction-confirmation-dialog/correction-confirmation-dialog.component';
import { CorrectManualInvoiceDialogComponent } from './correct-manual-invoice-dialog/correct-manual-invoice-dialog.component';
import { ExternalInvoiceFormComponent } from './external-invoice-form/external-invoice-form.component';

describe('InvoicesComponent', (): void => {
  let component: InvoicesComponent;
  let fixture: ComponentFixture<InvoicesComponent>;
  let controlOfficeServiceMock: ControlOfficeService;
  let invoiceServiceMock: Partial<InvoicesService>;
  let businessPartnerServiceMock: BusinessPartnerService;
  let businessPartnersSubject: BehaviorSubject<BusinessPartnerUiRestDto[]>;
  let featureFlagsServiceMock: Partial<FeatureFlagsService>;
  let browserWindow: BrowserWindow;

  beforeEach(async (): Promise<void> => {
    browserWindow = { location: { href: '' } };
    businessPartnersSubject = new BehaviorSubject<BusinessPartnerUiRestDto[]>([]);
    businessPartnerServiceMock = {
      businessPartners$: businessPartnersSubject.asObservable()
    } as any;

    invoiceServiceMock = {
      invoice$: of(readJsonFile('response/search_invoices.json')),
      setCurrentFilter: jest.fn(),
      fetchInvoices: jest.fn().mockReturnValue(of([])),
      cancelInvoice: jest.fn().mockReturnValue(of(void 0)),
      downloadCsv: jest.fn()
    };

    featureFlagsServiceMock = {
      getFeatureFlags: jest
        .fn()
        .mockReturnValue(
          of({ DFEA_4475_CORRECTION_OF_BILLINGS: true, DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true })
        )
    };

    await TestBed.configureTestingModule({
      imports: [
        InvoicesComponent,
        HttpClientModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: InvoicesService, useValue: invoiceServiceMock },
        { provide: ControlOfficeService, useValue: mockControlOfficeService },
        { provide: BusinessPartnerService, useValue: businessPartnerServiceMock },
        { provide: QdAuthorizationService, useValue: mockAuthorizationService },
        { provide: FeatureFlagsService, useValue: featureFlagsServiceMock },
        { provide: QdDialogService, useValue: mockDialogService },
        { provide: CountriesService, useValue: { getCountries: jest.fn().mockReturnValue(of(['CH', 'DE'])) } },
        { provide: BROWSER_WINDOW, useValue: browserWindow },
        provideMockStore({ initialState: { qdUiTable: {}, qdUiFilter: {}, qdUiSearch: {} } }),
        { provide: QD_FILE_MANAGER_TOKEN, useValue: {} }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA]
    });
    TestBed.overrideComponent(InvoicesComponent, { remove: { imports: [QdTreeModule] } });
    await TestBed.compileComponents();
    controlOfficeServiceMock = TestBed.inject(ControlOfficeService);
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(InvoicesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach((): void => {
    jest.restoreAllMocks();
  });

  function latestValue<T>(source$: Observable<T>): T {
    let latest: T;
    source$
      .subscribe((value: T): void => {
        latest = value;
      })
      .unsubscribe();
    return latest;
  }

  function createComponentWithFeatureFlags(flags: { [key: string]: boolean }): void {
    featureFlagsServiceMock.getFeatureFlags = jest.fn().mockReturnValue(of(flags));
    fixture = TestBed.createComponent(InvoicesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  it('component is created', (): void => {
    expect(component).toBeTruthy();
  });

  describe('component title', (): void => {
    it('component title is correct', (done): void => {
      component.pageConfig$.pipe(take(1)).subscribe(config => {
        expect(config.title.i18n).toBe('i18n.prezius.billing.invoices.title');
        done();
      });
    });
  });

  describe('officeFilterItems', (): void => {
    beforeEach((): void => {
      controlOfficeServiceMock.isControlOffice = false;
      controlOfficeServiceMock.isCdfcOffice = false;
      controlOfficeServiceMock.isBazgOffice = false;
    });

    it('returns all the offices if the user is a business partner', () => {
      expect(component.officeFilterItems).toHaveLength(9);
    });

    it('returns only the CDFC office if the user is working at the CDFC office', () => {
      controlOfficeServiceMock.isControlOffice = true;
      controlOfficeServiceMock.isCdfcOffice = true;
      expect(component.officeFilterItems).toHaveLength(1);
      expect(component.officeFilterItems).toContainEqual({
        i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice.CDFC',
        item: 'CDFC'
      });
    });

    it('does not return the CDFC office if the user is working for a BAZG office', () => {
      controlOfficeServiceMock.isControlOffice = true;
      controlOfficeServiceMock.isBazgOffice = true;
      expect(component.officeFilterItems).toHaveLength(8);
      expect(component.officeFilterItems).not.toContainEqual({
        i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice.CDFC',
        item: 'CDFC'
      });
    });
  });

  describe('tree data', (): void => {
    it('when component is loaded then set correct additionalFeesTableData', done => {
      controlOfficeServiceMock.isBazgOffice = false;
      component.treeData$.subscribe(treeData => {
        expect(treeData).toHaveLength(2);
        expect(treeData[0].invoice).toBe('240726-PMIS-09-575706');
        expect(treeData[0].businessPartner).toBe('Marlène Francine Bouverot');
        expect(treeData[0].intermediaryBusinessPartner).toBe('Intermediary Company');
        expect(treeData[0].office).toBe('CDFC');
        expect(treeData[0].date).toBe('26.07.2024');
        expect(treeData[0].totalCostWithVat).toBe('CHF 61.00');
        expect(treeData[0].status).toBe('i18n.prezius.billing.invoices.table.status.REQUESTED');
        expect(treeData[0].correctionStatus).toBeUndefined();
        expect(treeData[0].nestedRows).toHaveLength(2);
        expect(treeData[0].nestedRows[0].invoice).toBe('240724-PMHM-09-334052');
        expect(treeData[0].nestedRows[0].totalCostWithVat).toBe('CHF 29.00');
        expect(treeData[0].nestedRows[1].invoice).toBe('240724-PMAN-05-884059');
        expect(treeData[0].nestedRows[1].totalCostWithVat).toBe('CHF 32.00');

        expect(treeData[1].invoice).toBe('240726-PMIS-05-495936');
        expect(treeData[1].businessPartner).toBe('KUMECHANIK GmbH');
        expect(treeData[1].intermediaryBusinessPartner).toBe('');
        expect(treeData[1].office).toBe('CFEC');
        expect(treeData[1].date).toBe('26.07.2024');
        expect(treeData[1].totalCostWithVat).toBe('CHF 131.50');
        expect(treeData[1].status).toBe('i18n.prezius.billing.invoices.table.status.REQUESTED');
        expect(treeData[1].correctionStatus).toBeUndefined();
        expect(treeData[1].nestedRows).toHaveLength(1);
        expect(treeData[1].nestedRows[0].invoice).toBe('240726-PMHM-05-386432');
        expect(treeData[1].nestedRows[0].totalCostWithVat).toBe('CHF 131.50');
        done();
      });
    });

    it('when invoice has correctionStatus then set correctionStatus i18n label in treeData', (done: jest.DoneCallback): void => {
      const mockInvoices: SearchInvoiceResponseItemDto[] = [
        {
          ...readJsonFile('response/search_invoices.json')[0],
          correctionStatus: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested
        }
      ];
      (invoiceServiceMock as any).invoice$ = of(mockInvoices);
      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeData$.subscribe((treeData): void => {
        expect(treeData[0].correctionStatus).toBe('i18n.prezius.billing.invoices.table.correctionStatus.IN_PROGRESS');
        done();
      });
    });

    it('when invoice is from CDFC office then set invoice document links to prezius-input and invoice item document links to billing detail view, otherwise set invoice document links to chartera output', done => {
      component.treeData$.subscribe(treeData => {
        expect(treeData[0].document).toBe('6404249e-9022-4b8a-87f3-f70d674798f7');
        expect(treeData[0].nestedRows[0].document).toBe('4af56438-2238-4628-9ccb-3087a05550dc');
        expect(treeData[0].nestedRows[1].document).toBe('dc1eb57e-725c-4dd8-b201-8791b48620dd');

        expect(treeData[1].document).toBe('a0a0d02d-06b5-484d-8014-9035635af9b7');
        expect(treeData[1].nestedRows[0].document).toBe('5cbf3b4b-2d59-4f55-86e9-c576867d8087');

        expect(component.documentLinkMap.size).toBe(5);
        expect(component.documentLinkMap.get('6404249e-9022-4b8a-87f3-f70d674798f7')).toBe(
          'http://localhost:4205/prezius-input/views/invoice-inputs?correlation-id=6404249e-9022-4b8a-87f3-f70d674798f7'
        );
        expect(component.documentLinkMap.get('4af56438-2238-4628-9ccb-3087a05550dc')).toBe(
          'http://localhost:4203/prezius-billing/views/hallmarking-billings?order-id=4af56438-2238-4628-9ccb-3087a05550dc'
        );
        expect(component.documentLinkMap.get('dc1eb57e-725c-4dd8-b201-8791b48620dd')).toBe(
          'http://localhost:4203/prezius-billing/views/analysis-billings?order-id=dc1eb57e-725c-4dd8-b201-8791b48620dd'
        );
        expect(component.documentLinkMap.get('5cbf3b4b-2d59-4f55-86e9-c576867d8087')).toBe(
          'http://localhost:4203/prezius-billing/views/hallmarking-billings?order-id=5cbf3b4b-2d59-4f55-86e9-c576867d8087'
        );
        expect(component.documentLinkMap.get('a0a0d02d-06b5-484d-8014-9035635af9b7')).toBe(
          'https://chartera-output.ch/invoice/456'
        );
        done();
      });
    });
  });

  describe('filter', () => {
    it('should set current filter and fetch invoices', () => {
      const queryString = 'filter=officeName$CFEC';

      component.filter(queryString);

      expect(invoiceServiceMock.setCurrentFilter).toHaveBeenCalledWith(queryString);
      expect(invoiceServiceMock.fetchInvoices).toHaveBeenCalled();
    });

    it('should update currentFilter property', () => {
      const queryString = 'filter=officeName$CFEC&search=240726';

      component.filter(queryString);

      expect((component as any).currentFilter).toBe(queryString);
    });
  });
  describe('search', () => {
    beforeEach(() => {
      (invoiceServiceMock.setCurrentFilter as jest.Mock).mockClear();
      (invoiceServiceMock.fetchInvoices as jest.Mock).mockClear();
    });

    it('should set current filter and fetch invoices with search query', () => {
      const searchQuery = 'search=240726';

      component.search(searchQuery);

      expect(invoiceServiceMock.setCurrentFilter).toHaveBeenCalledWith(searchQuery);
      expect(invoiceServiceMock.fetchInvoices).toHaveBeenCalled();
    });

    it('should not change currentFilter property', () => {
      (component as any).currentFilter = 'filter=officeName$CFEC';
      const searchQuery = 'search=240726';

      component.search(searchQuery);

      expect((component as any).currentFilter).toBe('filter=officeName$CFEC');
    });
  });

  describe('exportCsv', () => {
    it('should call downloadCsv with current filter', () => {
      (component as any).currentFilter = 'filter=officeName$CFEC';

      component.exportCsv();

      expect(invoiceServiceMock.downloadCsv).toHaveBeenCalledWith('filter=officeName$CFEC');
    });

    it('should call downloadCsv with empty string when no filter', () => {
      (component as any).currentFilter = '';

      component.exportCsv();

      expect(invoiceServiceMock.downloadCsv).toHaveBeenCalledWith('');
    });
  });

  describe('disableButton', () => {
    it('should disable export CSV button when creationDate end date is not set', () => {
      const filterData = {
        categories: [
          {
            category: 'creationDate',
            items: ['2024-01-01T00:00:00.000Z', null]
          }
        ]
      };

      component.disableButton(filterData as any);

      expect(component.disableExportCsvButton).toBe(true);
    });

    it('should enable export CSV button when creationDate end date is set', () => {
      const filterData = {
        categories: [
          {
            category: 'creationDate',
            items: ['2024-01-01T00:00:00.000Z', '2024-12-31T23:59:59.999Z']
          }
        ]
      };

      component.disableButton(filterData as any);

      expect(component.disableExportCsvButton).toBe(false);
    });
  });

  describe('openDocumentLinkInNewTab', () => {
    beforeEach(() => {
      component.documentLinkMap.set('doc-id-1', 'https://example.com/document/1');
      // Mock btoa and encodeURIComponent which are used in the method
      global.btoa = jest.fn().mockReturnValue('encoded-url');
      global.encodeURIComponent = jest.fn().mockReturnValue('encoded-back-url');
      global.window.open = jest.fn();
    });

    it('should open document link in a new tab with back parameter', () => {
      const value = { selectedValue: 'doc-id-1' };
      component.openDocumentLinkInNewTab(value);
      expect(global.btoa).toHaveBeenCalled();
      expect(global.encodeURIComponent).toHaveBeenCalled();
      expect(global.window.open).toHaveBeenCalledWith('https://example.com/document/1&back=encoded-back-url', '_blank');
    });

    it('should encode pipe characters in the back URL before base64 encoding', () => {
      global.btoa = jest.fn().mockReturnValue('encoded-url');
      browserWindow.location.href =
        'https://example.com/views/invoices?filter=creationDate$2024-01-01T00:00:00.000Z|businessPartner$1000036947';
      const value = { selectedValue: 'doc-id-1' };

      component.openDocumentLinkInNewTab(value);

      expect(global.btoa).toHaveBeenCalledWith(
        'https://example.com/views/invoices?filter=creationDate$2024-01-01T00:00:00.000Z%7CbusinessPartner$1000036947'
      );
    });
  });

  describe('getServiceLabel', () => {
    it('should return application label for APPLICATION billable kind', () => {
      const label = (component as any).getServiceLabel('APPLICATION');

      expect(label).toBe('i18n.prezius.billing.invoices.table.service.application');
    });

    it('should return order label for ORDER billable kind', () => {
      const label = (component as any).getServiceLabel('ORDER');

      expect(label).toBe('i18n.prezius.billing.invoices.table.service.order');
    });

    it('should return order label for undefined billable kind', () => {
      const label = (component as any).getServiceLabel(undefined);

      expect(label).toBe('i18n.prezius.billing.invoices.table.service.order');
    });
  });

  describe('businessPartnerFilterItems', () => {
    it('should return mapped business partner items', () => {
      businessPartnersSubject.next([
        { id: 'BP001', name: 'Business Partner 1' },
        { id: 'BP002', name: 'Business Partner 2' }
      ]);

      const items = component.businessPartnerFilterItems;

      expect(items).toHaveLength(2);
      expect(items[0]).toEqual({ item: 'BP001', i18n: 'Business Partner 1' });
      expect(items[1]).toEqual({ item: 'BP002', i18n: 'Business Partner 2' });
    });

    it('should return empty array when no business partners', () => {
      businessPartnersSubject.next([]);

      const items = component.businessPartnerFilterItems;

      expect(items).toHaveLength(0);
    });
  });

  describe('getInitialFilterDate', () => {
    it('should return date with specified days in the past', () => {
      const result = (component as any).getInitialFilterDate(30);
      const resultDate = new Date(result);
      const expectedDate = new Date();
      expectedDate.setDate(expectedDate.getDate() - 30);

      expect(resultDate.getDate()).toBe(expectedDate.getDate());
    });

    it('should return current date when no days specified', () => {
      const result = (component as any).getInitialFilterDate(0);
      const resultDate = new Date(result);
      const expectedDate = new Date();

      expect(resultDate.getDate()).toBe(expectedDate.getDate());
    });
  });

  describe('showManualInvoiceButton$', () => {
    it('when user has billing update role for all partners, then button is visible', done => {
      component.showManualInvoiceButton$.pipe(take(1)).subscribe(visible => {
        expect(visible).toBe(true);
        done();
      });
    });

    it('when feature flag DFEA_4475_CORRECTION_OF_BILLINGS is disabled, then button is not visible', done => {
      createComponentWithFeatureFlags({ DFEA_4475_CORRECTION_OF_BILLINGS: false });

      component.showManualInvoiceButton$.pipe(take(1)).subscribe(visible => {
        expect(visible).toBe(false);
        done();
      });
    });

    it('when user has billing update role only for a business partner, then button is not visible', done => {
      jest
        .spyOn(mockAuthorizationService as QdAuthorizationService, 'hasRoleForAllPartners')
        .mockReturnValue(of(false));
      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.showManualInvoiceButton$.pipe(take(1)).subscribe(visible => {
        expect(visible).toBe(false);
        done();
      });
    });
  });

  describe('pageConfig$', () => {
    it('when user has billing update role for all partners, then page has manual and external invoice actions with action menu label', () => {
      const config = latestValue(component.pageConfig$);

      expect(config.customActionsLabel).toEqual({ i18n: 'i18n.prezius.billing.invoices.actions' });
      expect(config.pageTypeConfig.customActions).toHaveLength(2);
      expect(config.pageTypeConfig.customActions[0].label).toEqual({
        i18n: 'i18n.prezius.billing.manual_invoice.record'
      });
      expect(config.pageTypeConfig.customActions[1].label).toEqual({
        i18n: 'i18n.prezius.billing.external_invoice.record'
      });
    });

    it('when user has billing update role only for a business partner, then page has no custom actions', () => {
      jest
        .spyOn(mockAuthorizationService as QdAuthorizationService, 'hasRoleForAllPartners')
        .mockReturnValue(of(false));
      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      expect(latestValue(component.pageConfig$).pageTypeConfig.customActions).toEqual([]);
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then page has only manual invoice action with add button label and no action menu label', () => {
      createComponentWithFeatureFlags({
        DFEA_4475_CORRECTION_OF_BILLINGS: true,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false
      });

      const config = latestValue(component.pageConfig$);

      expect(config.customActionsLabel).toBeUndefined();
      expect(config.pageTypeConfig.customActions).toHaveLength(1);
      expect(config.pageTypeConfig.customActions[0].label).toEqual({
        i18n: 'i18n.prezius.billing.manual_invoice.add_button'
      });
    });

    it('when feature flag DFEA_4475_CORRECTION_OF_BILLINGS is disabled, then page has no custom actions', () => {
      createComponentWithFeatureFlags({
        DFEA_4475_CORRECTION_OF_BILLINGS: false,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: true
      });

      expect(latestValue(component.pageConfig$).pageTypeConfig.customActions).toEqual([]);
    });
  });

  describe('filterData$', () => {
    function getServiceFilterItems(): string[] {
      const serviceCategory = latestValue(component.filterData$).categories.find(
        category => category.category === 'billableKind'
      );
      return (serviceCategory.items as { item: string }[]).map(filterItem => filterItem.item);
    }

    it('when user has billing update role for all partners, then service filter contains manual option', () => {
      const serviceCategory = latestValue(component.filterData$).categories.find(
        category => category.category === 'billableKind'
      );

      expect(serviceCategory.items).toContainEqual({
        item: 'MANUAL',
        i18n: 'i18n.prezius.billing.invoices.table.filter.service.manual'
      });
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then service filter does not contain manual option', () => {
      createComponentWithFeatureFlags({
        DFEA_4475_CORRECTION_OF_BILLINGS: true,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false
      });

      expect(getServiceFilterItems()).toEqual(['ORDER', 'APPLICATION']);
    });
  });

  describe('export CSV button', () => {
    function isExportCsvButtonRendered(): boolean {
      fixture.detectChanges();
      return fixture.nativeElement.textContent.includes('i18n.prezius.billing.exportCsv');
    }

    beforeEach((): void => {
      controlOfficeServiceMock.isControlOffice = true;
      controlOfficeServiceMock.isBazgOffice = false;
      controlOfficeServiceMock.isNeOnlyUser = false;
      controlOfficeServiceMock.isNeOnlyReadUser = false;
    });

    it('when user is NE only with billing read role, then export CSV button is rendered', () => {
      controlOfficeServiceMock.isNeOnlyReadUser = true;

      expect(isExportCsvButtonRendered()).toBe(true);
    });

    it('when user is BAZG employee, then export CSV button is not rendered', () => {
      controlOfficeServiceMock.isBazgOffice = true;

      expect(isExportCsvButtonRendered()).toBe(false);
    });

    it('when user is not NE only, then export CSV button is not rendered', () => {
      expect(isExportCsvButtonRendered()).toBe(false);
    });
  });

  describe('openExternalInvoiceDialog', () => {
    beforeEach((): void => {
      controlOfficeServiceMock.isNeOnlyUser = false;
    });

    it('when openExternalInvoiceDialog is called, then countries are fetched and dialog is opened with them', () => {
      component.openExternalInvoiceDialog();

      expect(TestBed.inject(CountriesService).getCountries).toHaveBeenCalled();
      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        ExternalInvoiceFormComponent,
        expect.objectContaining({
          title: { i18n: 'i18n.prezius.billing.external_invoice.record' },
          data: {
            countries: ['CH', 'DE'],
            controlOffices: controlOfficeServiceMock.controlOffices$.value,
            isNeOnlyUser: false
          }
        })
      );
    });

    it('when user is NE only, then dialog is opened with NE only user data', () => {
      controlOfficeServiceMock.isNeOnlyUser = true;

      component.openExternalInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        ExternalInvoiceFormComponent,
        expect.objectContaining({ data: expect.objectContaining({ isNeOnlyUser: true }) })
      );
    });
  });

  describe('openManualInvoiceDialog', () => {
    beforeEach((): void => {
      controlOfficeServiceMock.isNeOnlyUser = false;
    });

    it('when openManualInvoiceDialog is called, then dialog service is invoked', () => {
      component.openManualInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenCalled();
    });

    it('when openManualInvoiceDialog is called, then dialog is opened with businessPartners and control offices from services', () => {
      businessPartnersSubject.next([{ id: 'bp-1', name: 'Test Partner' }]);

      component.openManualInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        expect.anything(),
        expect.objectContaining({
          data: {
            businessPartners: [{ id: 'bp-1', name: 'Test Partner' }],
            controlOffices: controlOfficeServiceMock.controlOffices$.value,
            isNeOnlyUser: false,
            isControlOfficeEnabled: true
          }
        })
      );
    });

    it('when user is NE only, then dialog is opened with NE only user data', () => {
      controlOfficeServiceMock.isNeOnlyUser = true;

      component.openManualInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        expect.anything(),
        expect.objectContaining({ data: expect.objectContaining({ isNeOnlyUser: true }) })
      );
    });

    it('when openManualInvoiceDialog is called, then dialog is titled as manual invoice record', () => {
      component.openManualInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        expect.anything(),
        expect.objectContaining({ title: { i18n: 'i18n.prezius.billing.manual_invoice.record' } })
      );
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then dialog is opened with previous title and without control office selection', () => {
      createComponentWithFeatureFlags({
        DFEA_4475_CORRECTION_OF_BILLINGS: true,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false
      });

      component.openManualInvoiceDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        expect.anything(),
        expect.objectContaining({
          title: { i18n: 'i18n.prezius.billing.manual_invoice.title' },
          data: expect.objectContaining({ isControlOfficeEnabled: false })
        })
      );
    });
  });

  describe('getServiceLabel', () => {
    it('should return manual label for MANUAL billable kind', () => {
      const label = (component as any).getServiceLabel('MANUAL');

      expect(label).toBe('i18n.prezius.billing.invoices.table.service.manual');
    });
  });

  describe('getCorrectionStatusLabel', () => {
    it.each([
      ['REQUESTED', 'i18n.prezius.billing.invoices.table.correctionStatus.IN_PROGRESS'],
      ['REJECTED', 'i18n.prezius.billing.invoices.table.correctionStatus.IN_PROGRESS'],
      ['SALES_ORDER_CREATED', 'i18n.prezius.billing.invoices.table.correctionStatus.CORRECTED'],
      [undefined, undefined],
      [null, undefined]
    ])(
      'should map correction status %s to %s',
      (correctionStatus: string | null | undefined, expected: string | undefined): void => {
        expect((component as any).getCorrectionStatusLabel(correctionStatus)).toBe(expected);
      }
    );
  });

  describe('getStatusLabel', () => {
    it('should return i18n key for REQUESTED status', () => {
      const label = (component as any).getStatusLabel('REQUESTED');

      expect(label).toBe('i18n.prezius.billing.invoices.table.status.REQUESTED');
    });

    it('should return i18n key for REJECTED status', () => {
      const label = (component as any).getStatusLabel('REJECTED');
      expect(label).toBe('i18n.prezius.billing.invoices.table.status.REJECTED');
    });

    it('should return i18n key for SALES_ORDER_CREATED status', () => {
      const label = (component as any).getStatusLabel('SALES_ORDER_CREATED');

      expect(label).toBe('i18n.prezius.billing.invoices.table.status.SALES_ORDER_CREATED');
    });

    it('should return i18n key for PAID status', () => {
      const label = (component as any).getStatusLabel('PAID');

      expect(label).toBe('i18n.prezius.billing.invoices.table.status.PAID');
    });

    it('should return i18n key for CANCELED status', () => {
      const label = (component as any).getStatusLabel('CANCELED');

      expect(label).toBe('i18n.prezius.billing.invoices.table.status.CANCELED');
    });

    it('should return empty string for unknown status', () => {
      const label = (component as any).getStatusLabel('UNKNOWN_STATUS');

      expect(label).toBe('');
    });

    it('should return empty string for undefined status', () => {
      const label = (component as any).getStatusLabel(undefined);

      expect(label).toBe('');
    });
  });

  describe('treeConfig$', () => {
    beforeEach((): void => {
      controlOfficeServiceMock.isBazgOffice = true;
      controlOfficeServiceMock.isCdfcOffice = false;
    });

    it('treeConfig$ includes status column', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const columns = config.columns.map(c => c.column);
        expect(columns).toContain('status');
        done();
      });
    });

    it('when feature flag DFEA_4475_CORRECTION_OF_BILLINGS is disabled, then treeConfig$ does not include status column', done => {
      featureFlagsServiceMock.getFeatureFlags = jest
        .fn()
        .mockReturnValue(of({ DFEA_4475_CORRECTION_OF_BILLINGS: false }));

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const columns = config.columns.map(c => c.column);
        expect(columns).not.toContain('status');
        done();
      });
    });

    it('status column is between totalCostWithVat and document', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const columns = config.columns.map(c => c.column);
        const statusIdx = columns.indexOf('status');
        const totalCostIdx = columns.indexOf('totalCostWithVat');
        const documentIdx = columns.indexOf('document');
        expect(statusIdx).toBeGreaterThan(totalCostIdx);
        expect(statusIdx).toBeLessThan(documentIdx);
        done();
      });
    });

    it('treeConfig$ includes edit and cancel secondary actions in order', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        expect(config.secondaryActions).toHaveLength(2);
        expect(config.secondaryActions[0].type).toBe('edit');
        expect(config.secondaryActions[1].type).toBe('cancel');
        done();
      });
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then treeConfig$ includes only cancel secondary action', done => {
      createComponentWithFeatureFlags({
        DFEA_4475_CORRECTION_OF_BILLINGS: true,
        DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION: false
      });

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        expect(config.secondaryActions).toHaveLength(1);
        expect(config.secondaryActions[0].type).toBe('cancel');
        done();
      });
    });

    it('when feature flag DFEA_4475_CORRECTION_OF_BILLINGS is disabled, then treeConfig$ has no secondary actions', done => {
      featureFlagsServiceMock.getFeatureFlags = jest
        .fn()
        .mockReturnValue(of({ DFEA_4475_CORRECTION_OF_BILLINGS: false }));

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        expect(config.secondaryActions).toBeUndefined();
        done();
      });
    });

    it('cancel and edit secondary actions are hidden for non MANUAL rows and subrows', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const isEditHidden = config.secondaryActions[0].isHidden as (row: any) => boolean;
        const isCancelHidden = config.secondaryActions[1].isHidden as (row: any) => boolean;
        expect(
          isCancelHidden({
            billableKind: 'APPLICATION',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        expect(
          isCancelHidden({
            billableKind: 'ORDER',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        expect(
          isCancelHidden({
            billableKind: undefined,
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        expect(
          isEditHidden({
            billableKind: 'APPLICATION',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        expect(
          isEditHidden({
            billableKind: 'ORDER',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        expect(
          isEditHidden({
            billableKind: undefined,
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(true);
        done();
      });
    });

    it.each([
      SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
      SearchInvoiceResponseItemDto.StatusEnum.Paid,
      SearchInvoiceResponseItemDto.StatusEnum.Rejected
    ])(
      'cancel secondary action is visible for MANUAL rows with status %s',
      (status: SearchInvoiceResponseItemDto.StatusEnum): void => {
        let isHidden: (row: any) => boolean;
        component.treeConfig$.pipe(take(1)).subscribe(config => {
          isHidden = config.secondaryActions[1].isHidden as (row: any) => boolean;
        });
        expect(isHidden({ billableKind: 'MANUAL', statusEnum: status })).toBe(false);
      }
    );

    it.each([SearchInvoiceResponseItemDto.StatusEnum.Requested, SearchInvoiceResponseItemDto.StatusEnum.Canceled])(
      'cancel secondary action is hidden for MANUAL rows with status %s',
      (status: SearchInvoiceResponseItemDto.StatusEnum): void => {
        let isHidden: (row: any) => boolean;
        component.treeConfig$.pipe(take(1)).subscribe(config => {
          isHidden = config.secondaryActions[1].isHidden as (row: any) => boolean;
        });
        expect(isHidden({ billableKind: 'MANUAL', statusEnum: status })).toBe(true);
      }
    );

    it('cancel secondary action is hidden for MANUAL rows with a correction in progress', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const isHidden = config.secondaryActions[1].isHidden as (row: any) => boolean;
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested
          })
        ).toBe(true);
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Rejected
          })
        ).toBe(true);
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.SalesOrderCreated
          })
        ).toBe(false);
        done();
      });
    });

    it.each([SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated, SearchInvoiceResponseItemDto.StatusEnum.Paid])(
      'edit secondary action is visible for MANUAL rows with status %s',
      (status: SearchInvoiceResponseItemDto.StatusEnum): void => {
        let isHidden: (row: any) => boolean;
        component.treeConfig$.pipe(take(1)).subscribe(config => {
          isHidden = config.secondaryActions[0].isHidden as (row: any) => boolean;
        });
        expect(isHidden({ billableKind: 'MANUAL', statusEnum: status })).toBe(false);
      }
    );

    it.each([
      SearchInvoiceResponseItemDto.StatusEnum.Requested,
      SearchInvoiceResponseItemDto.StatusEnum.Canceled,
      SearchInvoiceResponseItemDto.StatusEnum.Rejected
    ])(
      'edit secondary action is hidden for MANUAL rows with status %s',
      (status: SearchInvoiceResponseItemDto.StatusEnum): void => {
        let isHidden: (row: any) => boolean;
        component.treeConfig$.pipe(take(1)).subscribe(config => {
          isHidden = config.secondaryActions[0].isHidden as (row: any) => boolean;
        });
        expect(isHidden({ billableKind: 'MANUAL', statusEnum: status })).toBe(true);
      }
    );

    it('edit secondary action is hidden for MANUAL rows with a correction in progress', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const isHidden = config.secondaryActions[0].isHidden as (row: any) => boolean;
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested
          })
        ).toBe(true);
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Rejected
          })
        ).toBe(true);
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
            correctionStatusEnum: SearchInvoiceResponseItemDto.CorrectionStatusEnum.SalesOrderCreated
          })
        ).toBe(false);
        done();
      });
    });

    it('cancel secondary action does not depend on the office of the user', done => {
      controlOfficeServiceMock.isBazgOffice = false;
      controlOfficeServiceMock.isCdfcOffice = false;

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const isHidden = config.secondaryActions[1].isHidden as (row: any) => boolean;
        expect(
          isHidden({
            billableKind: 'MANUAL',
            statusEnum: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated
          })
        ).toBe(false);
        done();
      });
    });

    it('when user has no billing correct role for all partners, then treeConfig$ has no secondary actions', done => {
      jest
        .spyOn(mockAuthorizationService as QdAuthorizationService, 'hasRoleForAllPartners')
        .mockReturnValue(of(false));
      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        expect(config.secondaryActions).toBeUndefined();
        expect(mockAuthorizationService.hasRoleForAllPartners).toHaveBeenCalledWith({
          resource: 'billing',
          operation: 'correct'
        });
        done();
      });
    });

    it('treeConfig$ includes correction status column after status column', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const columns = config.columns.map(c => c.column);
        expect(columns.indexOf('correctionStatus')).toBe(columns.indexOf('status') + 1);
        done();
      });
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then treeConfig$ does not include correction status column', done => {
      createComponentWithFeatureFlags({ DFEA_4475_CORRECTION_OF_BILLINGS: true });

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        const columns = config.columns.map(c => c.column);
        expect(columns).toContain('status');
        expect(columns).not.toContain('correctionStatus');
        done();
      });
    });

    it('clicking cancel secondary action opens correction confirmation dialog', done => {
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        config.secondaryActions[1].handler({ rowData: { invoiceId: 'inv-id-1' }, index: 0, type: 'cancel' });
        expect(mockDialogService.open).toHaveBeenCalledWith(
          CorrectionConfirmationDialogComponent,
          expect.objectContaining({
            title: { i18n: 'i18n.prezius.billing.invoices.correction_confirmation_dialog.title' }
          })
        );
        done();
      });
    });

    it('clicking edit secondary action opens correct manual invoice dialog', done => {
      controlOfficeServiceMock.isNeOnlyUser = true;
      controlOfficeServiceMock.isNeOnlyCorrectUser = false;
      component.treeConfig$.pipe(take(1)).subscribe(config => {
        config.secondaryActions[0].handler({ rowData: { invoiceId: 'inv-id-1' }, index: 0, type: 'edit' });
        expect(mockDialogService.open).toHaveBeenCalledWith(
          CorrectManualInvoiceDialogComponent,
          expect.objectContaining({
            title: { i18n: 'i18n.prezius.billing.manual_invoice.correction.title' },
            data: { invoiceId: 'inv-id-1', isNeOnlyUser: false }
          })
        );
        done();
      });
    });

    it('when user is NE only for billing correct, then openCorrectInvoiceDialog passes isNeOnlyUser true', (): void => {
      controlOfficeServiceMock.isNeOnlyUser = false;
      controlOfficeServiceMock.isNeOnlyCorrectUser = true;

      component.openCorrectInvoiceDialog('inv-id-1');

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        CorrectManualInvoiceDialogComponent,
        expect.objectContaining({
          data: { invoiceId: 'inv-id-1', isNeOnlyUser: true }
        })
      );
      controlOfficeServiceMock.isNeOnlyCorrectUser = false;
    });

    it('when correct manual invoice dialog returns success, then fetchInvoices refreshes treeData with updated amount and IN_PROGRESS correctionStatus', (): void => {
      const initialInvoice: SearchInvoiceResponseItemDto = {
        ...readJsonFile('response/search_invoices.json')[0],
        id: 'inv-id-1',
        billableKind: SearchInvoiceResponseItemDto.BillableKindEnum.Manual,
        status: SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
        totalCostsWithVat: 100,
        correctionStatus: undefined
      };
      const refreshedInvoice: SearchInvoiceResponseItemDto = {
        ...initialInvoice,
        totalCostsWithVat: 150,
        correctionStatus: SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested
      };
      const invoicesSubject: BehaviorSubject<SearchInvoiceResponseItemDto[]> = new BehaviorSubject<
        SearchInvoiceResponseItemDto[]
      >([initialInvoice]);
      (invoiceServiceMock as { invoice$: Observable<SearchInvoiceResponseItemDto[]> }).invoice$ =
        invoicesSubject.asObservable();
      invoiceServiceMock.fetchInvoices = jest
        .fn()
        .mockImplementation((): Observable<SearchInvoiceResponseItemDto[]> => {
          invoicesSubject.next([refreshedInvoice]);
          return of([refreshedInvoice]);
        });

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      (mockDialogService as { open: jest.Mock }).open = jest.fn().mockReturnValue({ closed: of({ success: true }) });

      component.openCorrectInvoiceDialog('inv-id-1');

      expect(invoiceServiceMock.fetchInvoices).toHaveBeenCalled();
      const refreshedRows = latestValue(component.treeData$);
      expect(refreshedRows[0].totalCostWithVat).toBe('CHF 150.00');
      expect(refreshedRows[0].correctionStatus).toBe(
        'i18n.prezius.billing.invoices.table.correctionStatus.IN_PROGRESS'
      );
    });

    it('when correct manual invoice dialog is cancelled, then fetchInvoices is not called', done => {
      (invoiceServiceMock.fetchInvoices as jest.Mock).mockClear();
      (mockDialogService as any).open = jest.fn().mockReturnValue({ closed: of(undefined) });

      component.openCorrectInvoiceDialog('inv-id-1');

      expect(invoiceServiceMock.fetchInvoices).not.toHaveBeenCalled();
      done();
    });
  });

  describe('cancelInvoice via correction dialog', () => {
    const invoiceRowData = { invoiceId: 'invoice-uuid-123', billableKind: 'ORDER' };

    it('when user confirms correction dialog, then cancelInvoice is called with the invoice id', done => {
      (mockDialogService as any).open = jest.fn().mockReturnValue({ closed: of({ confirmed: true }) });

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        config.secondaryActions[1].handler({ rowData: invoiceRowData, index: 0, type: 'cancel' });

        expect(invoiceServiceMock.cancelInvoice).toHaveBeenCalledWith('invoice-uuid-123');
        done();
      });
    });

    it('when user confirms correction dialog, then fetchInvoices is called after cancelInvoice', done => {
      (mockDialogService as any).open = jest.fn().mockReturnValue({ closed: of({ confirmed: true }) });

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        config.secondaryActions[1].handler({ rowData: invoiceRowData, index: 0, type: 'cancel' });

        expect(invoiceServiceMock.fetchInvoices).toHaveBeenCalled();
        done();
      });
    });

    it('when user cancels correction dialog, then cancelInvoice is not called', done => {
      (mockDialogService as any).open = jest.fn().mockReturnValue({ closed: of(undefined) });

      component.treeConfig$.pipe(take(1)).subscribe(config => {
        config.secondaryActions[1].handler({ rowData: invoiceRowData, index: 0, type: 'cancel' });

        expect(invoiceServiceMock.cancelInvoice).not.toHaveBeenCalled();
        done();
      });
    });
  });

  describe('openDocumentLinkInNewTab', () => {
    it('when document id is not in the map, then window.open is not called', () => {
      global.window.open = jest.fn();

      component.openDocumentLinkInNewTab({ selectedValue: 'non-existent-id' });

      expect(global.window.open).not.toHaveBeenCalled();
    });
  });

  describe('treeData$ with APPLICATION invoice', () => {
    it('when invoice is APPLICATION type, then nestedRows are empty', done => {
      (invoiceServiceMock as any).invoice$ = of([
        {
          id: 'app-invoice-123',
          businessId: 'APP-001',
          businessPartner: 'Test Partner',
          intermediaryBusinessPartner: null,
          office: 'CFEC',
          billableKind: 'APPLICATION',
          creationDate: '2024-01-01',
          totalCostsWithVat: 100,
          invoiceDocumentDeeplink: null,
          items: []
        }
      ]);

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeData$.subscribe(treeData => {
        expect(treeData[0].nestedRows).toHaveLength(0);
        done();
      });
    });
  });

  describe('treeData$ with MANUAL invoice', () => {
    const manualInvoice = {
      id: 'manual-invoice-456',
      businessId: 'MANUAL-001',
      businessPartner: 'Test Partner',
      intermediaryBusinessPartner: null,
      office: 'CFEC',
      billableKind: 'MANUAL',
      creationDate: '2024-03-01',
      totalCostsWithVat: 75,
      invoiceDocumentDeeplink: null,
      items: [
        {
          id: 'item-1',
          billableBusinessId: 'ITEM-001',
          billingType: 'MANUAL',
          billableId: 'item-billable-id-1',
          totalCostsWithVat: 75
        }
      ]
    };

    it('when invoice is MANUAL type, then item document links point to prezius-input with invoice correlation-id', done => {
      (invoiceServiceMock as any).invoice$ = of([manualInvoice]);

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeData$.subscribe(treeData => {
        expect(treeData[0].nestedRows).toHaveLength(1);
        expect(treeData[0].nestedRows[0].document).toBe('item-billable-id-1');
        expect(component.documentLinkMap.get('item-billable-id-1')).toBe(
          'http://localhost:4205/prezius-input/views/invoice-inputs?correlation-id=manual-invoice-456'
        );
        done();
      });
    });

    it('when invoice is MANUAL type and feature flag DFEA_4475_CORRECTION_OF_BILLINGS is disabled, then item document links use standard billing view links', done => {
      (featureFlagsServiceMock as any).getFeatureFlags = jest
        .fn()
        .mockReturnValue(of({ DFEA_4475_CORRECTION_OF_BILLINGS: false }));
      (invoiceServiceMock as any).invoice$ = of([manualInvoice]);

      fixture = TestBed.createComponent(InvoicesComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();

      component.treeData$.subscribe(treeData => {
        expect(treeData[0].nestedRows).toHaveLength(1);
        expect(component.documentLinkMap.get('item-billable-id-1')).toBe(
          'http://localhost:4203/prezius-billing/views/analysis-billings?order-id=item-billable-id-1'
        );
        done();
      });
    });
  });
});
