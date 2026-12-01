import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { ReactiveFormsModule } from '@angular/forms';
import { DialogRef } from '@angular/cdk/dialog';
import { of, Subject } from 'rxjs';
import { ExternalInvoiceFormComponent, ExternalInvoiceFormData } from './external-invoice-form.component';
import { QdDialogService, QdFormBuilder } from '@quadrel-enterprise-ui/framework';
import { FeeRubric, ManualInvoiceService } from '../../../modules/openapi';
import { InvoicesService } from '../../../services/invoices.service';
import { mockDialogService, mockManualInvoiceService } from '../../../test/service-mocks';
import { StoreModule } from '@ngrx/store';

const defaultFormData: ExternalInvoiceFormData = {
  countries: ['CH', 'DE'],
  controlOffices: ['ZEMK', 'BIEC', 'CDFC', 'BAZG'],
  isNeOnlyUser: false
};

describe('ExternalInvoiceFormComponent', (): void => {
  let component: ExternalInvoiceFormComponent;
  let fixture: ComponentFixture<ExternalInvoiceFormComponent>;
  let dialogRefMock: Partial<DialogRef<any>>;
  let invoicesServiceMock: Partial<InvoicesService>;
  let manualInvoiceServiceMock: Partial<ManualInvoiceService>;

  function createComponent(data: ExternalInvoiceFormData = defaultFormData): void {
    (dialogRefMock as any).config = { data };
    fixture = TestBed.createComponent(ExternalInvoiceFormComponent);
    component = fixture.componentInstance;
    component.ngOnInit();
    fixture.detectChanges();
  }

  function fillValidForm(controlOffice: string): void {
    component.form.patchValue({
      name: 'Max Muster',
      addressStreet: 'Bahnhofstrasse',
      addressStreetNumber: '12a',
      zipCode: '3003',
      city: 'Bern',
      countryCode: 'CH',
      correspondenceLanguage: 'de',
      controlOffice,
      billableBusinessId: 'REF-001'
    });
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
        ExternalInvoiceFormComponent,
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
      fillValidForm('BIEC');

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when a recipient field is missing even with positions, then save is disabled', (): void => {
      fillValidForm('BIEC');
      component.form.get('city').setValue(null);
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when street name exceeds 40 characters, then save is disabled', (): void => {
      fillValidForm('BIEC');
      component.form.get('addressStreet').setValue('A'.repeat(41));
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(true);
    });

    it('when form is valid and at least one position exists, then save is enabled', (): void => {
      fillValidForm('BIEC');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      expect(component.isSaveDisabled).toBe(false);
    });
  });

  describe('dropdown options', () => {
    it('when dialog is opened, then country options are built from the given country codes', (): void => {
      expect(component.countryConfig.options).toEqual([
        { i18n: 'i18n.prezius.billing.countries.CH', value: 'CH' },
        { i18n: 'i18n.prezius.billing.countries.DE', value: 'DE' }
      ]);
    });

    it('when dialog is opened, then language options are en, de, fr and it', (): void => {
      expect(component.languageConfig.options.map(option => option.value)).toEqual(['en', 'de', 'fr', 'it']);
    });

    it('when user is NE only, then control office is preselected as CDFC and only CDFC is selectable', (): void => {
      createComponent({ ...defaultFormData, isNeOnlyUser: true });

      expect(component.form.get('controlOffice').value).toBe('CDFC');
      expect(component.controlOfficeConfig.options.map(option => option.value)).toEqual(['CDFC']);
    });

    it('when user is not NE only, then control office is not preselected and CDFC is not selectable', (): void => {
      expect(component.form.get('controlOffice').value).toBeNull();
      expect(component.controlOfficeConfig.options.map(option => option.value)).toEqual(['ZEMK', 'BIEC', 'BAZG']);
    });
  });

  describe('saveInvoice', () => {
    it('when saveInvoice is called with valid data, then request contains external recipient without business partner id and dialog closes', (): void => {
      fillValidForm('BIEC');
      (component as any).positions = [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }];

      component.saveInvoice();

      expect(manualInvoiceServiceMock.createManualInvoiceItem).toHaveBeenLastCalledWith(
        {
          billableBusinessId: 'REF-001',
          controlOffice: 'BIEC',
          positions: [{ feeRubric: FeeRubric.Hallmarking, costNoVat: 100 }],
          externalRecipient: {
            name: 'Max Muster',
            addressStreet: 'Bahnhofstrasse',
            addressStreetNumber: '12a',
            zipCode: '3003',
            city: 'Bern',
            countryCode: 'CH',
            correspondenceLanguage: 'de'
          }
        },
        'body'
      );
      expect(invoicesServiceMock.fetchInvoices).toHaveBeenCalled();
      expect(dialogRefMock.close).toHaveBeenCalled();
    });
  });

  describe('closeDialog', () => {
    it('when closeDialog is called, then dialog closes without creating an invoice', (): void => {
      component.closeDialog();

      expect(dialogRefMock.close).toHaveBeenCalled();
    });
  });
});
