import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { ReactiveFormsModule } from '@angular/forms';
import { DialogRef } from '@angular/cdk/dialog';
import { of, Subject } from 'rxjs';
import { ManualInvoiceFormComponent, ManualInvoiceFormData } from './manual-invoice-form.component';
import { QdDialogService, QdFormBuilder } from '@quadrel-enterprise-ui/framework';
import { BusinessPartnerUiRestDto, FeeRubric, ManualInvoiceService } from '../../../modules/openapi';
import { InvoicesService } from '../../../services/invoices.service';
import { mockDialogService, mockManualInvoiceService } from '../../../test/service-mocks';
import { StoreModule } from '@ngrx/store';

const defaultFormData: ManualInvoiceFormData = {
  businessPartners: [{ id: 'bp-1', name: 'Test Partner' } as BusinessPartnerUiRestDto],
  controlOffices: ['ZEMK', 'BIEC', 'CDFC', 'BAZG'],
  isNeOnlyUser: false,
  isControlOfficeEnabled: true
};

describe('ManualInvoiceFormComponent', (): void => {
  let component: ManualInvoiceFormComponent;
  let fixture: ComponentFixture<ManualInvoiceFormComponent>;
  let dialogRefMock: Partial<DialogRef<any>>;
  let invoicesServiceMock: Partial<InvoicesService>;
  let manualInvoiceServiceMock: Partial<ManualInvoiceService>;

  function createComponent(data: ManualInvoiceFormData = defaultFormData): void {
    (dialogRefMock as any).config = { data };
    fixture = TestBed.createComponent(ManualInvoiceFormComponent);
    component = fixture.componentInstance;
    component.ngOnInit();
    fixture.detectChanges();
  }

  function fillValidFormWithControlOffice(controlOffice: string): void {
    component.form.get('businessPartnerId')!.setValue('bp-1');
    component.form.get('billableBusinessId')!.setValue('REF-001');
    component.form.get('controlOffice')!.setValue(controlOffice);
  }

  beforeEach(async (): Promise<void> => {
    dialogRefMock = {
      close: jest.fn(),
      keydownEvents: new Subject<KeyboardEvent>(),
      config: { data: defaultFormData }
    } as any;

    invoicesServiceMock = {
      fetchInvoices: jest.fn().mockReturnValue(of([]))
    };

    manualInvoiceServiceMock = { ...mockManualInvoiceService };

    await TestBed.configureTestingModule({
      imports: [
        ManualInvoiceFormComponent,
        ReactiveFormsModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        QdFormBuilder,
        { provide: DialogRef, useValue: dialogRefMock },
        { provide: QdDialogService, useValue: mockDialogService },
        { provide: ManualInvoiceService, useValue: manualInvoiceServiceMock },
        { provide: InvoicesService, useValue: invoicesServiceMock }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();

    createComponent();
  });

  it('component is created', (): void => {
    expect(component).toBeTruthy();
  });

  describe('isSaveDisabled', () => {
    it('when no position has been added, then save is disabled', (): void => {
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when form is invalid even with positions, then save is disabled', (): void => {
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when form is valid and at least one position exists, then save is enabled', (): void => {
      fillValidFormWithControlOffice('BIEC');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(false);
    });
  });

  describe('positionsTableData', () => {
    it('when positions exist, then table data maps positions correctly', (): void => {
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      const tableData = component.positionsTableData;

      expect(tableData).toHaveLength(1);
      expect(tableData[0].rubrik).toBe('i18n.prezius.billing.manual_invoice.position.rubrik.HALLMARKING');
      expect(tableData[0].amount).toBe('CHF 100.00');
    });
  });

  describe('closeDialog', () => {
    it('when closeDialog is called, then dialog closes without data', (): void => {
      component.closeDialog();

      expect(dialogRefMock.close).toHaveBeenCalled();
    });
  });

  describe('saveInvoice', () => {
    it('when saveInvoice is called with valid data, then manual invoice service is called and dialog closes', (): void => {
      fillValidFormWithControlOffice('BIEC');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      component.saveInvoice();

      expect(manualInvoiceServiceMock.createManualInvoiceItem).toHaveBeenLastCalledWith(
        {
          businessPartnerId: 'bp-1',
          billableBusinessId: 'REF-001',
          controlOffice: 'BIEC',
          positions: [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }]
        },
        'body'
      );
      expect(invoicesServiceMock.fetchInvoices).toHaveBeenCalled();
      expect(dialogRefMock.close).toHaveBeenCalled();
    });

    it('when user is NE only and saveInvoice is called, then request contains preselected CDFC as control office', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true });
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      component.saveInvoice();

      expect(manualInvoiceServiceMock.createManualInvoiceItem).toHaveBeenLastCalledWith(
        expect.objectContaining({ controlOffice: 'CDFC' }),
        'body'
      );
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then request contains BAZG as control office', (): void => {
      createComponent({ ...defaultFormData, isControlOfficeEnabled: false });
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      component.saveInvoice();

      expect(manualInvoiceServiceMock.createManualInvoiceItem).toHaveBeenLastCalledWith(
        expect.objectContaining({ controlOffice: 'BAZG' }),
        'body'
      );
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled and user is NE only, then request contains CDFC as control office', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true, isControlOfficeEnabled: false });
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      component.saveInvoice();

      expect(manualInvoiceServiceMock.createManualInvoiceItem).toHaveBeenLastCalledWith(
        expect.objectContaining({ controlOffice: 'CDFC' }),
        'body'
      );
    });
  });

  describe('controlOffice', () => {
    it('when user is not NE only, then control office options contain all offices except CDFC', (): void => {
      expect(component.controlOfficeConfig.options.map(option => option.value)).toEqual(['ZEMK', 'BIEC', 'BAZG']);
    });

    it('when user is NE only, then CDFC is the only control office option', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true });

      expect(component.controlOfficeConfig.options.map(option => option.value)).toEqual(['CDFC']);
    });

    it('when user is NE only, then CDFC is preselected', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true });

      expect(component.form.get('controlOffice')!.value).toBe('CDFC');
    });

    it('when user is not NE only, then no control office is preselected', (): void => {
      expect(component.form.get('controlOffice')!.value).toBeNull();
    });

    it('when control office is not selected, then save is disabled', (): void => {
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when user opens the dialog, then the control office dropdown is rendered', (): void => {
      const dropdown = fixture.nativeElement.querySelector('[data-test-id="e2e-input-control-office"]');

      expect(dropdown).not.toBeNull();
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then the control office dropdown is not rendered', (): void => {
      createComponent({ ...defaultFormData, isControlOfficeEnabled: false });

      expect(fixture.nativeElement.querySelector('[data-test-id="e2e-input-control-office"]')).toBeNull();
    });

    it('when feature flag DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION is disabled, then save is enabled without a selected control office', (): void => {
      createComponent({ ...defaultFormData, isControlOfficeEnabled: false });
      component.form.get('businessPartnerId')!.setValue('bp-1');
      component.form.get('billableBusinessId')!.setValue('REF-001');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(false);
    });
  });

  describe('openAddPositionDialog for NE only user', () => {
    it('when user is NE only and add position is clicked, then position dialog is opened with NE only restriction', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true });
      (mockDialogService.open as jest.Mock).mockReturnValue({ closed: of(undefined) });

      component.openAddPositionDialog();

      expect(mockDialogService.open).toHaveBeenLastCalledWith(
        expect.anything(),
        expect.objectContaining({ data: { isNeOnlyUser: true } })
      );
    });
  });

  describe('removePosition', () => {
    it('when a position is removed, then it is no longer in the positions list', (): void => {
      (component as any).positions = [
        { feeRubric: FeeRubric.Hallmarking, costNoVat: 100 },
        { feeRubric: FeeRubric.CourseFees, costNoVat: 50 }
      ];

      (component as any).removePosition(0);

      expect(component.positions).toHaveLength(1);
      expect(component.positions[0].feeRubric).toBe(FeeRubric.CourseFees);
    });
  });

  describe('ngOnInit', () => {
    it('when business partners are provided, then businessPartnerConfig is populated with options', (): void => {
      expect(component.businessPartnerConfig.options).toHaveLength(1);
      expect(component.businessPartnerConfig.options[0]).toEqual({ i18n: 'Test Partner', value: 'bp-1' });
    });

    it('when no data is provided, then businessPartnerConfig has no options', (): void => {
      (dialogRefMock as any).config.data = null;

      component.ngOnInit();

      expect(component.businessPartnerConfig.options).toHaveLength(0);
    });
  });

  describe('billableBusinessId validation', () => {
    it('when billableBusinessId is exactly 50 chars, then save is enabled', (): void => {
      fillValidFormWithControlOffice('BIEC');
      component.form.get('billableBusinessId')!.setValue('A'.repeat(50));
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(false);
    });

    it('when billableBusinessId exceeds 50 chars, then save is disabled', (): void => {
      fillValidFormWithControlOffice('BIEC');
      component.form.get('billableBusinessId')!.setValue('A'.repeat(51));
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(true);
    });
  });

  describe('positionsTableData', () => {
    it('when multiple positions exist, then table data maps all positions correctly', (): void => {
      (component as any).positions = [
        { feeRubric: FeeRubric.Hallmarking, costNoVat: 100 },
        { feeRubric: FeeRubric.CourseFees, costNoVat: 50.5 }
      ];

      const tableData = component.positionsTableData;

      expect(tableData).toHaveLength(2);
      expect(tableData[1].rubrik).toBe('i18n.prezius.billing.manual_invoice.position.rubrik.COURSE_FEES');
      expect(tableData[1].amount).toBe('CHF 50.50');
    });
  });

  describe('openAddPositionDialog', () => {
    it('when dialog closes with a result, then position is added to the list', (): void => {
      const result = { position: { feeRubric: FeeRubric.Hallmarking, costNoVat: 100 } };
      (mockDialogService.open as jest.Mock).mockReturnValue({ closed: of(result) });

      component.openAddPositionDialog();

      expect(component.positions).toHaveLength(1);
      expect(component.positions[0]).toEqual(result.position);
    });

    it('when dialog closes without a result, then no position is added', (): void => {
      (mockDialogService.open as jest.Mock).mockReturnValue({ closed: of(undefined) });

      component.openAddPositionDialog();

      expect(component.positions).toHaveLength(0);
    });
  });

  describe('positionsTableConfig secondary actions', () => {
    beforeEach(() => {
      (component as any).positions = [
        { feeRubric: FeeRubric.Hallmarking, costNoVat: 100 },
        { feeRubric: FeeRubric.CourseFees, costNoVat: 50 }
      ];
    });

    it('when edit action is triggered, then opens edit dialog with position data at given index', (): void => {
      (mockDialogService.open as jest.Mock).mockReturnValue({ closed: of(undefined) });

      const editHandler = component.positionsTableConfig.secondaryActions![0].handler;
      editHandler({ index: 0 } as any);

      expect(mockDialogService.open).toHaveBeenCalledWith(
        expect.anything(),
        expect.objectContaining({
          data: expect.objectContaining({ position: { feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }, index: 0 })
        })
      );
    });

    it('when edit dialog closes with updated position, then position is replaced in the list', (): void => {
      const updatedResult = { position: { feeRubric: FeeRubric.BankTradeFees, costNoVat: 200 }, index: 0 };
      (mockDialogService.open as jest.Mock).mockReturnValue({ closed: of(updatedResult) });

      const editHandler = component.positionsTableConfig.secondaryActions![0].handler;
      editHandler({ index: 0 } as any);

      expect(component.positions[0]).toEqual(updatedResult.position);
      expect(component.positions[1].feeRubric).toBe(FeeRubric.CourseFees);
    });

    it('when delete action is triggered, then position is removed from the list', (): void => {
      const deleteHandler = component.positionsTableConfig.secondaryActions![1].handler;
      deleteHandler({ index: 0 } as any);

      expect(component.positions).toHaveLength(1);
      expect(component.positions[0].feeRubric).toBe(FeeRubric.CourseFees);
    });
  });
});
