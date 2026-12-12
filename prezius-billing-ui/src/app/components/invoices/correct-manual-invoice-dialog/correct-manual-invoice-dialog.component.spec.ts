import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateLoader, TranslateModule, TranslateNoOpLoader } from '@ngx-translate/core';
import { ReactiveFormsModule } from '@angular/forms';
import { DialogRef } from '@angular/cdk/dialog';
import { StoreModule } from '@ngrx/store';
import { of, Subject, throwError } from 'rxjs';
import { HttpResponse } from '@angular/common/http';
import {
  CorrectManualInvoiceDialogComponent,
  CorrectManualInvoiceDialogData,
  CorrectManualInvoiceDialogResult
} from './correct-manual-invoice-dialog.component';
import { QdDialogService, QdDialogSize, QdNotificationsService } from '@quadrel-enterprise-ui/framework';
import {
  FeeRubric,
  ManualInvoiceCorrectionsService,
  ManualInvoicePositionsResponseDto,
  ManualInvoicePositionsService
} from '../../../modules/openapi';
import {
  ManualInvoicePositionFormComponent,
  ManualInvoicePositionResult
} from '../manual-invoice-position-form/manual-invoice-position-form.component';

const defaultDialogData: CorrectManualInvoiceDialogData = {
  invoiceId: 'test-invoice-id',
  isNeOnlyUser: false
};

const mockPositionsResponse: ManualInvoicePositionsResponseDto = {
  invoiceVersion: 1,
  positions: [
    {
      positionId: 'pos-1',
      feeRubric: FeeRubric.Hallmarking,
      costNoVat: 100,
      costWithVat: 100
    },
    {
      positionId: 'pos-2',
      feeRubric: FeeRubric.OtherServicesWithVat,
      costNoVat: 200,
      costWithVat: 216.2
    }
  ]
};

describe('CorrectManualInvoiceDialogComponent', (): void => {
  let component: CorrectManualInvoiceDialogComponent;
  let fixture: ComponentFixture<CorrectManualInvoiceDialogComponent>;
  let dialogRefMock: Partial<DialogRef<CorrectManualInvoiceDialogResult>>;
  let dialogServiceMock: Partial<QdDialogService>;
  let manualInvoicePositionsServiceMock: Partial<ManualInvoicePositionsService>;
  let manualInvoiceCorrectionsServiceMock: Partial<ManualInvoiceCorrectionsService>;
  let notificationsServiceMock: Partial<QdNotificationsService>;

  function createComponent(data: CorrectManualInvoiceDialogData = defaultDialogData): void {
    (dialogRefMock as { config: { data: CorrectManualInvoiceDialogData } }).config = { data };
    fixture = TestBed.createComponent(CorrectManualInvoiceDialogComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  function queryByTestId(testId: string): HTMLElement | null {
    return fixture.nativeElement.querySelector(`[data-test-id="${testId}"]`);
  }

  function queryAllByTestId(testId: string): HTMLElement[] {
    return Array.from(fixture.nativeElement.querySelectorAll(`[data-test-id="${testId}"]`));
  }

  function querySectionEditButton(): HTMLButtonElement | null {
    return fixture.nativeElement.querySelector('qd-section-toolbar-action button');
  }

  function setPositionAmountValue(index: number, value: number | string | null): void {
    component.positionsArray.at(index).controls.newAmount.setValue(value);
    fixture.detectChanges();
  }

  beforeEach(async (): Promise<void> => {
    dialogRefMock = {
      close: jest.fn(),
      keydownEvents: new Subject<KeyboardEvent>(),
      config: { data: defaultDialogData }
    };

    dialogServiceMock = {
      open: jest.fn().mockReturnValue({ closed: of(undefined) }),
      pageDialogCanClose$: new Subject(),
      clearPageDialogCanClose: jest.fn()
    };

    manualInvoicePositionsServiceMock = {
      getManualInvoicePositions: jest.fn().mockReturnValue(of(mockPositionsResponse))
    };

    manualInvoiceCorrectionsServiceMock = {
      correctManualInvoice: jest.fn().mockReturnValue(of(new HttpResponse({ status: 202 })))
    };

    notificationsServiceMock = {
      add: jest.fn()
    };

    await TestBed.configureTestingModule({
      imports: [
        CorrectManualInvoiceDialogComponent,
        ReactiveFormsModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: DialogRef, useValue: dialogRefMock },
        { provide: QdDialogService, useValue: dialogServiceMock },
        { provide: ManualInvoicePositionsService, useValue: manualInvoicePositionsServiceMock },
        { provide: ManualInvoiceCorrectionsService, useValue: manualInvoiceCorrectionsServiceMock },
        { provide: QdNotificationsService, useValue: notificationsServiceMock }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();

    createComponent();
  });

  it('component is created', (): void => {
    expect(component).toBeTruthy();
  });

  describe('initial view mode', (): void => {
    it('given loaded positions, when initialized, then renders Quadrel view table with disabled submit', (): void => {
      expect(manualInvoicePositionsServiceMock.getManualInvoicePositions).toHaveBeenCalledWith('test-invoice-id');
      expect(component.loading).toBe(false);
      expect(component.mode).toBe('view');
      expect(component.invoiceVersion).toBe(1);
      expect(component.positions).toHaveLength(2);
      expect(component.viewTableData).toEqual([
        { rubrik: 'i18n.prezius.billing.manual_invoice.position.rubrik.HALLMARKING', amount_chf: 100 },
        { rubrik: 'i18n.prezius.billing.manual_invoice.position.rubrik.OTHER_SERVICES_WITH_VAT', amount_chf: 200 }
      ]);

      expect(queryByTestId('e2e-correction-positions-table-element')).not.toBeNull();
      expect(querySectionEditButton()).not.toBeNull();
      expect(queryByTestId('e2e-quick-edit-positions')).toBeNull();
      expect(queryByTestId('e2e-btn-add-new-position')).toBeNull();
      expect(queryByTestId('e2e-btn-save-changes')).toBeNull();

      const submitBtn: HTMLButtonElement = queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement;
      expect(submitBtn.disabled).toBe(true);
    });

    it('given position with zero amount, when rendered in view mode, then includes zero amount in table data', (): void => {
      manualInvoicePositionsServiceMock.getManualInvoicePositions = jest.fn().mockReturnValue(
        of({
          invoiceVersion: 1,
          positions: [{ positionId: 'pos-zero', feeRubric: FeeRubric.Hallmarking, costNoVat: 0, costWithVat: 0 }]
        })
      );

      createComponent();

      expect(component.viewTableData).toEqual([
        { rubrik: 'i18n.prezius.billing.manual_invoice.position.rubrik.HALLMARKING', amount_chf: 0 }
      ]);
    });

    it('given load error, when initialized, then shows critical banner with native reload link and reloads on click', (): void => {
      manualInvoicePositionsServiceMock.getManualInvoicePositions = jest
        .fn()
        .mockReturnValueOnce(throwError((): Error => new Error('Server error')))
        .mockReturnValueOnce(of(mockPositionsResponse));

      createComponent();

      expect(component.loading).toBe(false);
      expect(component.loadFailed).toBe(true);
      expect(component.errorBannerConfig).toEqual({
        state: 'critical',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.load_error',
        link: {
          i18n: 'i18n.prezius.billing.manual_invoice.correction.reload',
          handler: expect.any(Function)
        }
      });
      expect(queryByTestId('e2e-correction-error-banner')).not.toBeNull();
      expect(queryByTestId('e2e-correction-positions-table-element')).toBeNull();

      const reloadLink: HTMLElement = queryByTestId('e2e-correction-error-banner-link') as HTMLElement;
      expect(reloadLink).not.toBeNull();
      reloadLink.click();
      fixture.detectChanges();

      expect(manualInvoicePositionsServiceMock.getManualInvoicePositions).toHaveBeenCalledTimes(2);
      expect(component.loadFailed).toBe(false);
      expect(component.errorBannerConfig).toBeNull();
      expect(component.positions).toHaveLength(2);
      expect(queryByTestId('e2e-correction-positions-table-element')).not.toBeNull();
      expect(queryByTestId('e2e-correction-error-banner-link')).toBeNull();
    });
  });

  describe('edit mode and adding/removing positions', (): void => {
    it('given view mode, when clicking edit positions action, then switches to quick-edit mode and keeps submit disabled', (): void => {
      querySectionEditButton()?.click();
      fixture.detectChanges();

      expect(component.mode).toBe('edit');
      expect(component.quickEditConfig.canAdd).toBe(false);
      expect(queryByTestId('e2e-quick-edit-positions')).not.toBeNull();
      expect(queryByTestId('e2e-btn-add-new-position')).not.toBeNull();
      expect(queryByTestId('e2e-btn-save-changes')).not.toBeNull();
      expect(component.positionsArray.length).toBe(2);

      setPositionAmountValue(0, '150.00');

      const submitBtn: HTMLButtonElement = queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement;
      expect(submitBtn.disabled).toBe(true);
    });

    it('given edit mode for BAZG user, when adding new position, then opens ManualInvoicePositionFormComponent modal and appends row to FormArray', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.ShippingFeesNoVat, costNoVat: 30 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-add-new-position') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(dialogServiceMock.open).toHaveBeenCalledWith(ManualInvoicePositionFormComponent, {
        title: { i18n: 'i18n.prezius.billing.manual_invoice.position.add_title' },
        dialogSize: QdDialogSize.Default,
        data: { isNeOnlyUser: false }
      });
      expect(component.positions).toHaveLength(3);
      expect(component.positionsArray.length).toBe(3);
      expect(component.positions[2]).toEqual(
        expect.objectContaining({
          feeRubric: FeeRubric.ShippingFeesNoVat,
          costNoVat: 30,
          isNew: true
        })
      );
      expect(component.positionsArray.at(2).controls.oldAmount.value).toBe('');
      expect(component.positionsArray.at(2).controls.newAmount.value).toBe('30.00');
      expect(component.positionsArray.at(2).controls.rowKind.value).toBe('new');
    });

    it('given edit mode for NE-only user, when adding new position, then passes isNeOnlyUser true to modal', (): void => {
      createComponent({ invoiceId: 'test-invoice-id', isNeOnlyUser: true });
      component.enterEditMode();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-add-new-position') as HTMLButtonElement).click();

      expect(dialogServiceMock.open).toHaveBeenCalledWith(
        ManualInvoicePositionFormComponent,
        expect.objectContaining({
          data: { isNeOnlyUser: true }
        })
      );
    });

    it('given newly added position in edit mode, when checking quick-edit secondary action, then delete is disabled for existing rows and removes new row', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.Hallmarking, costNoVat: 50 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      component.openAddPositionDialog();
      fixture.detectChanges();
      expect(component.positions).toHaveLength(3);

      const deleteAction = component.quickEditConfig.secondaryActions![0];
      const existingRow = component.positionsArray.at(0).value as Record<string, string>;
      const newRow = component.positionsArray.at(2).value as Record<string, string>;

      expect((deleteAction.isDisabled as (row: Record<string, string>) => boolean)(existingRow)).toBe(true);
      expect((deleteAction.isDisabled as (row: Record<string, string>) => boolean)(newRow)).toBe(false);

      component.removePosition(0);
      expect(component.positions).toHaveLength(3);

      deleteAction.handler(newRow as never);
      fixture.detectChanges();

      expect(component.positions).toHaveLength(2);
      expect(component.positionsArray.length).toBe(2);
    });

    it('given invalid negative, non-numeric, or empty amount in edit mode, when checking save button, then save changes is disabled', (): void => {
      component.enterEditMode();
      fixture.detectChanges();

      setPositionAmountValue(0, '-10');
      expect(component.isSaveChangesDisabled).toBe(true);
      expect((queryByTestId('e2e-btn-save-changes') as HTMLButtonElement).disabled).toBe(true);

      setPositionAmountValue(0, 'abc');
      expect(component.isSaveChangesDisabled).toBe(true);

      setPositionAmountValue(0, null);
      expect(component.isSaveChangesDisabled).toBe(true);

      setPositionAmountValue(0, '0');
      expect(component.isSaveChangesDisabled).toBe(false);
    });

    it('given newly added position reduced below 0.05 in edit mode, when checking save button, then save changes is disabled', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.Hallmarking, costNoVat: 50 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      component.openAddPositionDialog();
      fixture.detectChanges();

      setPositionAmountValue(2, '0');
      expect(component.isSaveChangesDisabled).toBe(true);

      setPositionAmountValue(2, '0.05');
      expect(component.isSaveChangesDisabled).toBe(false);
    });
  });

  describe('review mode and red highlighting', (): void => {
    it('given edited and added positions, when saving changes, then transitions to read-only review grid without POST and highlights changes in red', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.ShippingFeesNoVat, costNoVat: 30 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      fixture.detectChanges();
      setPositionAmountValue(0, '0');
      component.openAddPositionDialog();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-save-changes') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(manualInvoiceCorrectionsServiceMock.correctManualInvoice).not.toHaveBeenCalled();
      expect(component.mode).toBe('review');
      expect(queryByTestId('e2e-quick-edit-positions')).toBeNull();
      expect(queryByTestId('e2e-correction-positions-grid')).not.toBeNull();
      expect(querySectionEditButton()).not.toBeNull();

      const rubricCells: HTMLElement[] = queryAllByTestId('e2e-correction-position-rubrik');
      const oldAmountCells: HTMLElement[] = queryAllByTestId('e2e-correction-position-old-amount');
      const newAmountCells: HTMLElement[] = queryAllByTestId('e2e-correction-position-new-amount');

      expect(rubricCells[0].classList.contains('changed-value')).toBe(false);
      expect(oldAmountCells[0].textContent?.trim()).toBe('100.00');
      expect(oldAmountCells[0].classList.contains('changed-value')).toBe(false);
      expect(newAmountCells[0].textContent?.trim()).toBe('0.00');
      expect(newAmountCells[0].classList.contains('changed-value')).toBe(true);

      expect(rubricCells[1].classList.contains('changed-value')).toBe(false);
      expect(oldAmountCells[1].textContent?.trim()).toBe('200.00');
      expect(newAmountCells[1].textContent?.trim()).toBe('200.00');
      expect(newAmountCells[1].classList.contains('changed-value')).toBe(false);

      expect(rubricCells[2].classList.contains('changed-value')).toBe(true);
      expect(oldAmountCells[2].textContent?.trim()).toBe('');
      expect(newAmountCells[2].textContent?.trim()).toBe('30.00');
      expect(newAmountCells[2].classList.contains('changed-value')).toBe(true);

      const submitBtn: HTMLButtonElement = queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement;
      expect(submitBtn.disabled).toBe(false);
    });

    it('given review mode, when clicking edit positions action again, then returns to edit mode preserving edits and additions', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.Hallmarking, costNoVat: 45 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      setPositionAmountValue(0, '150.50');
      component.openAddPositionDialog();
      component.saveChanges();
      fixture.detectChanges();

      querySectionEditButton()?.click();
      fixture.detectChanges();

      expect(component.mode).toBe('edit');
      expect(component.positions).toHaveLength(3);
      expect(component.positions[0].costNoVat).toBe(150.5);
      expect(component.positions[2].costNoVat).toBe(45);
      expect(component.positionsArray.at(0).controls.newAmount.value).toBe('150.50');
      expect(component.positionsArray.at(2).controls.newAmount.value).toBe('45.00');
    });

    it('given no actual changes saved to review mode, then submit button remains disabled', (): void => {
      component.enterEditMode();
      setPositionAmountValue(0, '150');
      setPositionAmountValue(0, '100');
      component.saveChanges();
      fixture.detectChanges();

      expect(component.mode).toBe('review');
      expect(component.hasChanges).toBe(false);
      expect(component.isSubmitDisabled).toBe(true);
      expect((queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement).disabled).toBe(true);
    });
  });

  describe('submitCorrection and error handling', (): void => {
    it('given reviewed changes, when submitting correction, then posts only changed and new positions and closes dialog', (): void => {
      const modalResult: ManualInvoicePositionResult = {
        position: { feeRubric: FeeRubric.ShippingFeesNoVat, costNoVat: 30 }
      };
      dialogServiceMock.open = jest.fn().mockReturnValue({ closed: of(modalResult) });

      component.enterEditMode();
      setPositionAmountValue(0, '150');
      component.openAddPositionDialog();
      component.saveChanges();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement).click();

      expect(manualInvoiceCorrectionsServiceMock.correctManualInvoice).toHaveBeenCalledWith(
        'test-invoice-id',
        {
          invoiceVersion: 1,
          updatedPositions: [{ positionId: 'pos-1', costNoVat: 150 }],
          newPositions: [{ feeRubric: FeeRubric.ShippingFeesNoVat, costNoVat: 30 }]
        },
        'response'
      );
      expect(notificationsServiceMock.add).toHaveBeenCalledWith('global', {
        state: 'positive',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.success',
        showAsSnackbar: true
      });
      expect(dialogRefMock.close).toHaveBeenCalledWith({ success: true });
    });

    it('given 409 version conflict on submit, when clicking banner reload link, then loads fresh positions and submits with updated invoiceVersion', (): void => {
      const freshResponse: ManualInvoicePositionsResponseDto = {
        invoiceVersion: 2,
        positions: [
          {
            positionId: 'pos-1',
            feeRubric: FeeRubric.Hallmarking,
            costNoVat: 120,
            costWithVat: 120
          }
        ]
      };
      manualInvoicePositionsServiceMock.getManualInvoicePositions = jest.fn().mockReturnValue(of(freshResponse));
      manualInvoiceCorrectionsServiceMock.correctManualInvoice = jest
        .fn()
        .mockReturnValueOnce(throwError((): { status: number } => ({ status: 409 })))
        .mockReturnValueOnce(of(new HttpResponse({ status: 202 })));

      component.enterEditMode();
      setPositionAmountValue(0, '150');
      component.saveChanges();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement).click();
      fixture.detectChanges();

      expect(component.submitting).toBe(false);
      expect(component.versionConflict).toBe(true);
      expect(component.errorBannerConfig).toEqual({
        state: 'critical',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.version_conflict',
        link: {
          i18n: 'i18n.prezius.billing.manual_invoice.correction.reload',
          handler: expect.any(Function)
        }
      });
      expect(notificationsServiceMock.add).toHaveBeenCalledWith('global', {
        state: 'critical',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.version_conflict',
        showAsSnackbar: true
      });
      expect((queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement).disabled).toBe(true);
      expect(querySectionEditButton()?.disabled).toBe(true);

      const reloadLink: HTMLElement = queryByTestId('e2e-correction-error-banner-link') as HTMLElement;
      expect(reloadLink).not.toBeNull();
      reloadLink.click();
      fixture.detectChanges();

      expect(component.mode).toBe('view');
      expect(component.invoiceVersion).toBe(2);
      expect(component.versionConflict).toBe(false);
      expect(component.errorBannerConfig).toBeNull();
      expect(component.positions).toHaveLength(1);
      expect(component.positions[0].costNoVat).toBe(120);
      expect(queryByTestId('e2e-correction-error-banner-link')).toBeNull();

      component.enterEditMode();
      setPositionAmountValue(0, '175');
      component.saveChanges();
      fixture.detectChanges();

      (queryByTestId('e2e-btn-submit-correction') as HTMLButtonElement).click();

      expect(manualInvoiceCorrectionsServiceMock.correctManualInvoice).toHaveBeenLastCalledWith(
        'test-invoice-id',
        {
          invoiceVersion: 2,
          updatedPositions: [{ positionId: 'pos-1', costNoVat: 175 }],
          newPositions: []
        },
        'response'
      );
      expect(dialogRefMock.close).toHaveBeenCalledWith({ success: true });
    });

    it.each([
      [403, 'i18n.prezius.billing.manual_invoice.correction.forbidden_error'],
      [422, 'i18n.prezius.billing.manual_invoice.correction.validation_error'],
      [500, 'i18n.prezius.billing.manual_invoice.correction.error']
    ])(
      'given HTTP %s error on submit, then shows matching banner without reload link',
      (status: number, expectedI18n: string): void => {
        manualInvoiceCorrectionsServiceMock.correctManualInvoice = jest
          .fn()
          .mockReturnValue(throwError((): { status: number } => ({ status })));

        component.enterEditMode();
        setPositionAmountValue(0, '150');
        component.saveChanges();
        fixture.detectChanges();

        component.submitCorrection();
        fixture.detectChanges();

        expect(component.submitting).toBe(false);
        expect(component.versionConflict).toBe(false);
        expect(component.errorBannerConfig).toEqual({
          state: 'critical',
          i18n: expectedI18n
        });
        expect(queryByTestId('e2e-correction-error-banner-link')).toBeNull();
        expect(notificationsServiceMock.add).toHaveBeenCalledWith('global', {
          state: 'critical',
          i18n: expectedI18n,
          showAsSnackbar: true
        });
        expect(dialogRefMock.close).not.toHaveBeenCalled();
      }
    );
  });

  describe('closeDialog', (): void => {
    it('when closeDialog is called, closes dialogRef', (): void => {
      component.closeDialog();

      expect(dialogRefMock.close).toHaveBeenCalledWith();
    });
  });
});
