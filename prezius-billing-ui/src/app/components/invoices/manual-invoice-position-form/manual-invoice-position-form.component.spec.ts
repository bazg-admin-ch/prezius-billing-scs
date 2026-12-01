import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { ReactiveFormsModule } from '@angular/forms';
import { DialogRef } from '@angular/cdk/dialog';
import { ManualInvoicePositionFormComponent } from './manual-invoice-position-form.component';
import { QdFormBuilder } from '@quadrel-enterprise-ui/framework';
import { FeeRubric } from '../../../modules/openapi';

describe('ManualInvoicePositionFormComponent', (): void => {
  let component: ManualInvoicePositionFormComponent;
  let fixture: ComponentFixture<ManualInvoicePositionFormComponent>;
  let dialogRefMock: Partial<DialogRef<any>>;

  function createComponent(data: any = {}): void {
    dialogRefMock = {
      close: jest.fn(),
      config: { data }
    } as any;

    TestBed.overrideProvider(DialogRef, { useValue: dialogRefMock });
    fixture = TestBed.createComponent(ManualInvoicePositionFormComponent);
    component = fixture.componentInstance;
    component.ngOnInit();
  }

  beforeEach(async (): Promise<void> => {
    await TestBed.configureTestingModule({
      imports: [
        ManualInvoicePositionFormComponent,
        ReactiveFormsModule,
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [QdFormBuilder, { provide: DialogRef, useValue: {} }],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();
  });

  describe('given no pre-existing position data', () => {
    beforeEach(() => createComponent());

    it('component is created', (): void => {
      expect(component).toBeTruthy();
    });

    it('when the form is empty, then the form is invalid', (): void => {
      expect(component.form.valid).toBe(false);
    });

    it('when only feeRubric is filled, then the form is still invalid', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.Hallmarking);

      expect(component.form.valid).toBe(false);
    });

    it('when only costNoVat is filled, then the form is still invalid', (): void => {
      component.form.get('costNoVat')!.setValue(100);

      expect(component.form.valid).toBe(false);
    });

    it('when both feeRubric and costNoVat are filled, then the form is valid', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.Hallmarking);
      component.form.get('costNoVat')!.setValue(100);

      expect(component.form.valid).toBe(true);
    });

    it('when savePosition is called with valid form, then dialog closes with position data', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.CourseFees);
      component.form.get('costNoVat')!.setValue(50.5);

      component.savePosition();

      expect(dialogRefMock.close).toHaveBeenCalledWith({
        position: { feeRubric: FeeRubric.CourseFees, costNoVat: 50.5 },
        index: undefined
      });
    });

    it('when closeDialog is called, then dialog closes without data', (): void => {
      component.closeDialog();

      expect(dialogRefMock.close).toHaveBeenCalledWith();
    });
  });

  describe('given pre-existing position data', () => {
    const existingPosition = { feeRubric: FeeRubric.Hallmarking, costNoVat: 75 };

    beforeEach(() => createComponent({ position: existingPosition, index: 2 }));

    it('when the form is initialized, then existing position values are pre-filled', (): void => {
      expect(component.form.get('feeRubric')!.value).toBe(FeeRubric.Hallmarking);
      expect(component.form.get('costNoVat')!.value).toBe(75);
    });

    it('when savePosition is called, then dialog closes with updated position and index', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.CourseFees);
      component.form.get('costNoVat')!.setValue(120);

      component.savePosition();

      expect(dialogRefMock.close).toHaveBeenCalledWith({
        position: { feeRubric: FeeRubric.CourseFees, costNoVat: 120 },
        index: 2
      });
    });
  });

  describe('costNoVat validation', () => {
    beforeEach(() => createComponent());

    it('when costNoVat is below minimum (0.04), then form is invalid', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.Hallmarking);
      component.form.get('costNoVat')!.setValue(0.04);

      expect(component.form.valid).toBe(false);
    });

    it('when costNoVat equals minimum (0.05), then form is valid', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.Hallmarking);
      component.form.get('costNoVat')!.setValue(0.05);

      expect(component.form.valid).toBe(true);
    });

    it('when costNoVat is zero, then form is invalid', (): void => {
      component.form.get('feeRubric')!.setValue(FeeRubric.Hallmarking);
      component.form.get('costNoVat')!.setValue(0);

      expect(component.form.valid).toBe(false);
    });
  });

  describe('feeRubricConfig', () => {
    beforeEach(() => createComponent());

    it('has all 15 fee rubric options', (): void => {
      expect(component.feeRubricConfig.options).toHaveLength(15);
    });

    it('includes HALLMARKING as the first option', (): void => {
      expect(component.feeRubricConfig.options[0].value).toBe(FeeRubric.Hallmarking);
    });
  });

  describe('feeRubricConfig for NE only user', () => {
    beforeEach(() => createComponent({ isNeOnlyUser: true }));

    it('when user is NE only, then only HALLMARKING fee rubric is available', (): void => {
      expect(component.feeRubricConfig.options).toEqual([
        { i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.HALLMARKING', value: FeeRubric.Hallmarking }
      ]);
    });
  });
});
