import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideMockStore } from '@ngrx/store/testing';
import { StoreModule } from '@ngrx/store';
import {
  QD_FILE_MANAGER_TOKEN,
  QdDialogService,
  QdDialogSize,
  QdTableConfig,
  QdTableDataRow,
  QdTableSecondaryAction
} from '@quadrel-enterprise-ui/framework';
import { HttpClientModule } from '@angular/common/http';
import { AnalysisBillingViewComponent } from './analysis-billing-view.component';
import { AnalysisBillingService } from '../../../services/analysis-billing.service';
import { readJsonFile } from '../../../test/test-utils';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule, TranslatePipe } from '@ngx-translate/core';
import { mockAuthorizationService, mockDialogService, mockRouter } from '../../../test/service-mocks';
import { CUSTOM_ELEMENTS_SCHEMA } from '@angular/core';
import { GetAnalysisBillingResponseDto } from '../../../modules/openapi';
import { AnalysisFeesFormComponent } from '../analysis-fees-form/analysis-fees-form.component';
import { QrScanDialogComponent, QrScanDialogResult } from '../../../qr-scan-dialog/qr-scan-dialog.component';
import { of, firstValueFrom } from 'rxjs';
import { DialogRef } from '@angular/cdk/dialog';
import { Router } from '@angular/router';
import { AnalysisPositionFeesFormComponent } from '../analysis-position-fees-form/analysis-position-fees-form.component';

describe('AnalysisSeriesDetailComponent', (): void => {
  let component: AnalysisBillingViewComponent;
  let fixture: ComponentFixture<AnalysisBillingViewComponent>;
  let analysisBillingService: AnalysisBillingService;
  let dialogService: QdDialogService;
  let router: Router;

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [
        AnalysisBillingViewComponent,
        HttpClientModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: QdAuthorizationService, useValue: mockAuthorizationService },
        { provide: QdDialogService, useValue: mockDialogService },
        { provide: Router, useValue: mockRouter },
        TranslatePipe,
        provideMockStore({ initialState: { qdUiTable: {}, qdUiFilter: {}, qdUiSearch: {} } }),
        { provide: QD_FILE_MANAGER_TOKEN, useValue: {} }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA]
    }).compileComponents();
    analysisBillingService = TestBed.inject(AnalysisBillingService);
    dialogService = TestBed.inject(QdDialogService);
    router = TestBed.inject(Router);
  });

  beforeEach((): void => {
    initTestData();
    fixture = TestBed.createComponent(AnalysisBillingViewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  describe('component title', (): void => {
    it('component title is correct', async (): Promise<void> => {
      const config = await firstValueFrom(component.pageConfig$);
      expect(config.title.i18n).toBe('i18n.prezius.billing.billings.demand');
    });
  });

  describe('table data', (): void => {
    it('when component is loaded then set correct additionalFeesTableData', done => {
      component.additionalFeesTableData$.subscribe(tableData => {
        expect(tableData).toHaveLength(2);
        expect(tableData).toContainEqual({ label: 'packing_fee', price: 'CHF 1.00' });
        expect(tableData).toContainEqual({ label: 'shipping_fee', price: 'CHF 2.50' });
        done();
      });
    });

    it('when component is loaded and snapshot is true then set correct positionBillingTableData and enable secondary action edit', done => {
      component.positionBillingTableData$.subscribe(tableData => {
        expect(tableData).toHaveLength(1);
        expect(tableData).toContainEqual({
          analysisOption: 'CLEAN_SOLUTION',
          analysisType: 'CONFORMITY_EVALUATION',
          clientReference: 'clientReference abc',
          description: 'position description',
          metals: 'Au, Pd',
          positionNumber: 1,
          price: 'CHF 34.00',
          positionId: 'f6765289-fdcf-4f15-9472-2c8bdea6a41a',
          overridePrice: 763.4
        });
        expect(isEditResultSecondaryActionDisabled(component.positionBillingTableConfig, tableData[0])).toBeFalsy();
        done();
      });
    });

    it('when component is loaded and snapshot is true then set correct positionBillingTableData and enable secondary action edit', done => {
      const analysisBillingSnapshotFalse = loadAnalysisBillingFromJson();
      analysisBillingSnapshotFalse.snapshot = false;
      setAnalysisBilling(analysisBillingSnapshotFalse);
      fixture.detectChanges();

      component.positionBillingTableData$.subscribe(tableData => {
        expect(isEditResultSecondaryActionDisabled(component.positionBillingTableConfig, tableData[0])).toBeTruthy();
        done();
      });
    });

    it('when component is loaded then set correct summaryTableData', done => {
      component.summaryTableData$.subscribe(tableData => {
        expect(tableData).toHaveLength(4);
        expect(tableData).toContainEqual({
          label: 'i18n.prezius.billing.billings.recap_table.label.totalNoVat',
          price: 'CHF 245.00'
        });
        expect(tableData).toContainEqual({
          label: 'i18n.prezius.billing.billings.recap_table.label.vatSubjectAmount',
          price: 'CHF 7.60'
        });
        expect(tableData).toContainEqual({
          label: 'i18n.prezius.billing.billings.recap_table.label.vatAmount',
          price: 'CHF 0.90'
        });
        expect(tableData).toContainEqual({
          label: 'i18n.prezius.billing.billings.recap_table.label.totalWithVat',
          price: 'CHF 256.30'
        });
        done();
      });
    });
  });

  describe('ModifyFeesButton (via section config)', () => {
    beforeEach(() => {
      mockAuthorizationService.hasRole = jest.fn().mockReturnValue(of(true));
    });

    it('when snapshot=false then additionalFeesConfig has no actions', async () => {
      const billing = { ...loadAnalysisBillingFromJson(), snapshot: false };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const cfg = await firstValueFrom(component.additionalFeesConfig$);
      expect(cfg.actions).toHaveLength(0);
    });

    it('when snapshot=true then additionalFeesConfig has the edit action', async () => {
      const billing = { ...loadAnalysisBillingFromJson(), snapshot: true };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const cfg = await firstValueFrom(component.additionalFeesConfig$);
      expect(cfg.actions).toHaveLength(1);
      expect(cfg.actions[0].type).toBe('edit');
      expect(typeof cfg.actions[0].handler).toBe('function');
    });

    it('clicking edit handler calls dialogService.open with fees form', async () => {
      const billing = { ...loadAnalysisBillingFromJson(), snapshot: true };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const cfg = await firstValueFrom(component.additionalFeesConfig$);

      dialogService.open = jest.fn();
      cfg.actions[0].handler();

      expect(dialogService.open).toHaveBeenCalledTimes(1);
      expect(dialogService.open).toHaveBeenCalledWith(
        AnalysisFeesFormComponent,
        expect.objectContaining({
          title: { i18n: 'i18n.prezius.billing.form.title' },
          dialogSize: QdDialogSize.Default
        })
      );

      expect(dialogService.open).toHaveBeenCalledWith(AnalysisFeesFormComponent, {
        title: { i18n: 'i18n.prezius.billing.form.title' },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false,
        data: {
          updateFormData: { packingFeeHours: billing.packingFee.hours },
          orderId: billing.orderId
        }
      });
    });
  });

  describe('openEditAnalysisPositionFeeDialog', (): void => {
    it('when openEditAnalysisPositionFeeDialog() then call dialogService.open() with correct data', async () => {
      const rowData = {
        positionId: '12c0a2fd-bd91-45b8-b7dc-dd2e3875dd66',
        overridePrice: 65
      };
      const expectedParameter = {
        title: {
          i18n: 'i18n.prezius.billing.position-fee-form.title'
        },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false,
        data: {
          positionId: '12c0a2fd-bd91-45b8-b7dc-dd2e3875dd66',
          overridePrice: 65
        }
      };
      dialogService.open = jest.fn();

      component.openEditAnalysisPositionFeeDialog(rowData);

      expect(dialogService.open).toHaveBeenCalledTimes(1);
      expect(dialogService.open).toHaveBeenCalledWith(AnalysisPositionFeesFormComponent, expectedParameter);
    });
  });

  describe('openQrScanDialog()', (): void => {
    it('dialogService.open() returns string result then do nothing', async () => {
      const expectedParameter = {
        title: {
          i18n: 'i18n.prezius.billing.qrScanDialog.title'
        },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false
      };
      const mockScanDialogRef: Partial<DialogRef<string>> = {
        closed: of('scanDialogResult')
      };
      dialogService.open = jest.fn().mockReturnValue(mockScanDialogRef);

      component.openQrScanDialog();

      expect(dialogService.open).toHaveBeenCalledWith(QrScanDialogComponent, expectedParameter);
      expect(router.navigate).toHaveBeenCalledTimes(0);
    });

    it('dialogService.open() returns QrScanDialogResult with same businessId then do nothing ', async () => {
      const expectedOpenDialogParameter = {
        title: {
          i18n: 'i18n.prezius.billing.qrScanDialog.title'
        },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false
      };
      const scanDialogResult: QrScanDialogResult = {
        orderBusinessId: analysisBillingService.billing.value.orderBusinessId,
        positionNumber: '1'
      };
      const mockScanDialogRef: Partial<DialogRef<QrScanDialogResult>> = {
        closed: of(scanDialogResult)
      };
      dialogService.open = jest.fn().mockReturnValue(mockScanDialogRef);

      component.openQrScanDialog();

      expect(dialogService.open).toHaveBeenCalledWith(QrScanDialogComponent, expectedOpenDialogParameter);
      expect(router.navigate).toHaveBeenCalledTimes(0);
    });

    it('dialogService.open() returns QrScanDialogResult then route to analysis billing view', async () => {
      const expectedOpenDialogParameter = {
        title: {
          i18n: 'i18n.prezius.billing.qrScanDialog.title'
        },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false
      };
      const scanDialogResult: QrScanDialogResult = {
        orderBusinessId: 'new_order_business_id',
        positionNumber: '1'
      };
      const mockScanDialogRef: Partial<DialogRef<QrScanDialogResult>> = {
        closed: of(scanDialogResult)
      };
      dialogService.open = jest.fn().mockReturnValue(mockScanDialogRef);
      const expectedRouterParameter = {
        queryParams: {
          'order-business-id': scanDialogResult.orderBusinessId
        }
      };

      component.openQrScanDialog();

      expect(dialogService.open).toHaveBeenCalledWith(QrScanDialogComponent, expectedOpenDialogParameter);
      expect(router.navigate).toHaveBeenCalledWith(['views/analysis-billings'], expectedRouterParameter);
    });
  });
  describe('CostsSummaryDocumentDeeplink', (): void => {
    it('when costsSummaryDocumentDeeplink is not set then recap config has no actions', async (): Promise<void> => {
      const billingWithLinkUndefined = { ...loadAnalysisBillingFromJson(), costsSummaryDocumentDeeplink: undefined };
      setAnalysisBilling(billingWithLinkUndefined);
      fixture.detectChanges();

      const recapCfg = await firstValueFrom(component.billingsRecapConfig$);
      expect(recapCfg.actions.length).toBe(0);
    });

    it('when costsSummaryDocumentDeeplink is set then recap config exposes the open action', async (): Promise<void> => {
      const billing = { ...loadAnalysisBillingFromJson(), costsSummaryDocumentDeeplink: 'https://example/link' };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const recapCfg = await firstValueFrom(component.billingsRecapConfig$);
      expect(recapCfg.actions.length).toBe(1);
      expect(recapCfg.actions[0].icon).toBe('file');
    });

    it('when openCostsSummaryDocument is called then open link in new tab', async (): Promise<void> => {
      const billing = { ...loadAnalysisBillingFromJson(), costsSummaryDocumentDeeplink: 'https://example/link' };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const windowOpenSpy = jest.spyOn(window, 'open').mockImplementation(() => null);

      component.openCostsSummaryDocument();

      expect(windowOpenSpy).toHaveBeenCalledWith('https://example/link', '_blank');
      windowOpenSpy.mockRestore();
    });

    it('when openCostsSummaryDocument is called with no deeplink then do nothing', async (): Promise<void> => {
      const billing = { ...loadAnalysisBillingFromJson(), costsSummaryDocumentDeeplink: undefined };
      setAnalysisBilling(billing);
      fixture.detectChanges();

      const windowOpenSpy = jest.spyOn(window, 'open').mockImplementation(() => null);

      component.openCostsSummaryDocument();

      expect(windowOpenSpy).not.toHaveBeenCalled();
      windowOpenSpy.mockRestore();
    });
  });

  describe('metalsToString', (): void => {
    it('should convert metals array to abbreviated string', (): void => {
      const metals: GetAnalysisBillingResponseDto.MetalsEnum[] = ['GOLD', 'SILVER'];

      const result = component.metalsToString(metals);

      expect(result).toBe('Au, Ag');
    });

    it('should handle all metal types', (): void => {
      const metals: GetAnalysisBillingResponseDto.MetalsEnum[] = ['GOLD', 'SILVER', 'PLATINUM', 'PALLADIUM'];

      const result = component.metalsToString(metals);

      expect(result).toBe('Au, Ag, Pt, Pd');
    });

    it('should return dash for empty metals array', (): void => {
      const metals: GetAnalysisBillingResponseDto.MetalsEnum[] = [];

      const result = component.metalsToString(metals);

      expect(result).toBe('-');
    });

    it('should handle single metal', (): void => {
      const metals: GetAnalysisBillingResponseDto.MetalsEnum[] = ['PLATINUM'];

      const result = component.metalsToString(metals);

      expect(result).toBe('Pt');
    });
  });

  describe('openFeesDialog', (): void => {
    it('should open dialog with correct configuration', (): void => {
      dialogService.open = jest.fn();

      component.openFeesDialog();

      expect(dialogService.open).toHaveBeenCalledWith(
        AnalysisFeesFormComponent,
        expect.objectContaining({
          title: { i18n: 'i18n.prezius.billing.form.title' },
          dialogSize: QdDialogSize.Default,
          hideCloseHeaderButton: false
        })
      );
    });
  });

  describe('analysisPositionConfig', (): void => {
    it('should have QR scan action', (): void => {
      expect(component.analysisPositionConfig.actions).toHaveLength(1);
      expect(component.analysisPositionConfig.actions[0].type).toBe('qrScan');
      expect(component.analysisPositionConfig.actions[0].icon).toBe('barcodeScan');
    });

    it('should have correct title', (): void => {
      expect(component.analysisPositionConfig.title.i18n).toBe(
        'i18n.prezius.billing.billings.analysis_position_table.title'
      );
    });
  });

  describe('hasUpdateRole$', (): void => {
    it('should check for billing update role', done => {
      component.hasUpdateRole$.subscribe(hasRole => {
        expect(mockAuthorizationService.hasRole).toHaveBeenCalledWith({
          resource: 'billing',
          operation: 'update'
        });
        done();
      });
    });
  });

  describe('ngOnInit', (): void => {
    it('should set snapshot property from billing', done => {
      const billing = { ...loadAnalysisBillingFromJson(), snapshot: true };
      setAnalysisBilling(billing);

      component.ngOnInit();

      component.analysisBilling$.subscribe(() => {
        expect(component.snapshot).toBe(true);
        done();
      });
    });

    it('should handle snapshot false', done => {
      const billing = { ...loadAnalysisBillingFromJson(), snapshot: false };
      setAnalysisBilling(billing);

      component.ngOnInit();

      component.analysisBilling$.subscribe(() => {
        expect(component.snapshot).toBe(false);
        done();
      });
    });
  });

  describe('positionBillingTableConfig', (): void => {
    it('should have correct number of columns', (): void => {
      expect(component.positionBillingTableConfig.columns).toHaveLength(7);
    });

    it('should have edit secondary action', (): void => {
      expect(component.positionBillingTableConfig.secondaryActions).toHaveLength(1);
      expect(component.positionBillingTableConfig.secondaryActions[0].type).toBe('edit');
    });

    it('should have correct main column', (): void => {
      expect(component.positionBillingTableConfig.mainColumn).toBe('analysisType');
    });
  });

  describe('additionalFeesTableConfig', (): void => {
    it('should have 2 columns', (): void => {
      expect(component.additionalFeesTableConfig.columns).toHaveLength(2);
    });

    it('should have label and price columns', (): void => {
      const columnNames = component.additionalFeesTableConfig.columns.map(col => col.column);
      expect(columnNames).toContain('label');
      expect(columnNames).toContain('price');
    });
  });

  describe('summaryTableConfig', (): void => {
    it('should have 2 columns', (): void => {
      expect(component.summaryTableConfig.columns).toHaveLength(2);
    });

    it('should have label and price columns', (): void => {
      const columnNames = component.summaryTableConfig.columns.map(col => col.column);
      expect(columnNames).toContain('label');
      expect(columnNames).toContain('price');
    });
  });

  function initTestData() {
    setAnalysisBilling(loadAnalysisBillingFromJson());
  }

  function setAnalysisBilling(analysisBilling: GetAnalysisBillingResponseDto): void {
    analysisBillingService.billing.next(analysisBilling);
  }

  function loadAnalysisBillingFromJson(): any {
    return readJsonFile('response/get-analysis-billing-by-order.json');
  }

  function isEditResultSecondaryActionDisabled(
    positionTableConfig: QdTableConfig<any>,
    firstTableRow: QdTableDataRow<any>
  ) {
    /* because of Quadrel's weird implementation the secondaryAction.isDisabled field can be a boolean or a function that returns a boolean.
    So we have to check both
     */
    const editResultSecondaryAction: QdTableSecondaryAction<any> = positionTableConfig.secondaryActions[0];
    if (typeof editResultSecondaryAction.isDisabled === 'function') {
      return editResultSecondaryAction.isDisabled(firstTableRow);
    } else {
      return editResultSecondaryAction.isDisabled;
    }
  }
});
