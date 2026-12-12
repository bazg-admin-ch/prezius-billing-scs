import { Component, OnDestroy, OnInit, inject } from '@angular/core';
import {
  QdButtonModule,
  QdDialogConfig,
  QdDialogModule,
  QdDialogService,
  QdDialogSize,
  QdFormControl,
  QdFormOption,
  QdGridConfig,
  QdGridModule,
  QdNotificationsService,
  QdPageInfoBannerConfig,
  QdPageModule,
  QdQuickEditConfig,
  QdQuickEditModule,
  QdQuickEditRow,
  QdSectionConfig,
  QdSectionModule,
  QdSpinnerModule,
  QdTableConfig,
  QdTableModule,
  QdValidators
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import {
  AbstractControl,
  FormArray,
  FormGroup,
  ReactiveFormsModule,
  ValidationErrors,
  ValidatorFn
} from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { Subscription, take } from 'rxjs';
import {
  CorrectManualInvoiceRequestDto,
  FeeRubric,
  ManualInvoiceCorrectionsService,
  ManualInvoicePositionDto,
  ManualInvoicePositionsResponseDto,
  ManualInvoicePositionsService,
  NewManualInvoicePositionDto,
  UpdatedManualInvoicePositionDto
} from '../../../modules/openapi';
import {
  ManualInvoicePositionData,
  ManualInvoicePositionFormComponent,
  ManualInvoicePositionResult
} from '../manual-invoice-position-form/manual-invoice-position-form.component';

export type CorrectionDialogMode = 'view' | 'edit' | 'review';

export interface CorrectManualInvoiceDialogData {
  readonly invoiceId: string;
  readonly isNeOnlyUser: boolean;
}

export interface CorrectManualInvoiceDialogResult {
  readonly success: boolean;
}

export interface EditablePosition {
  readonly rowKey: string;
  readonly positionId?: string;
  readonly feeRubric: FeeRubric;
  readonly originalCostNoVat?: number;
  costNoVat: number | null;
  readonly isNew: boolean;
}

type ViewPositionColumn = 'rubrik' | 'amount_chf';

interface ViewPositionRow {
  readonly rubrik: string;
  readonly amount_chf: number;
}

type EditPositionColumn = 'feeRubric' | 'oldAmount' | 'newAmount' | 'rowKey' | 'rowKind';

type PositionRowKind = 'existing' | 'new';

interface PositionRowControls {
  readonly feeRubric: QdFormControl<FeeRubric | null>;
  readonly oldAmount: QdFormControl<string | null>;
  readonly newAmount: QdFormControl<string | number | null>;
  readonly rowKey: QdFormControl<string | null>;
  readonly rowKind: QdFormControl<PositionRowKind | null>;
}

type PositionRowFormGroup = FormGroup<PositionRowControls>;

const MIN_NEW_POSITION_AMOUNT: number = 0.05;

const FEE_RUBRIC_QUICK_EDIT_OPTIONS: QdFormOption[] = Object.values(FeeRubric).map(
  (rubric: FeeRubric): QdFormOption => ({
    i18n: `i18n.prezius.billing.manual_invoice.position.rubrik.${rubric}`,
    value: rubric
  })
);

@Component({
  selector: 'app-correct-manual-invoice-dialog',
  templateUrl: './correct-manual-invoice-dialog.component.html',
  styleUrls: ['./correct-manual-invoice-dialog.component.scss'],
  imports: [
    QdDialogModule,
    ReactiveFormsModule,
    QdButtonModule,
    QdPageModule,
    QdSectionModule,
    QdTableModule,
    QdQuickEditModule,
    QdGridModule,
    QdSpinnerModule,
    TranslatePipe
  ]
})
export class CorrectManualInvoiceDialogComponent implements OnInit, OnDestroy {
  private readonly dialogService: QdDialogService = inject(QdDialogService);
  private readonly manualInvoicePositionsService: ManualInvoicePositionsService = inject(ManualInvoicePositionsService);
  private readonly manualInvoiceCorrectionsService: ManualInvoiceCorrectionsService = inject(
    ManualInvoiceCorrectionsService
  );
  private readonly notificationsService: QdNotificationsService = inject(QdNotificationsService);
  readonly dialogRef: DialogRef<CorrectManualInvoiceDialogResult> =
    inject<DialogRef<CorrectManualInvoiceDialogResult>>(DialogRef);

  private formSubscription: Subscription | null = null;
  private nextRowKeyIndex: number = 0;

  mode: CorrectionDialogMode = 'view';
  loading: boolean = true;
  loadFailed: boolean = false;
  submitting: boolean = false;
  versionConflict: boolean = false;
  errorBannerConfig: QdPageInfoBannerConfig | null = null;
  invoiceId: string = '';
  invoiceVersion: number = 0;
  isNeOnlyUser: boolean = false;

  positions: EditablePosition[] = [];
  viewTableData: ViewPositionRow[] = [];
  positionsForm: FormGroup<{ readonly positions: FormArray<PositionRowFormGroup> }> = new FormGroup({
    positions: new FormArray<PositionRowFormGroup>([])
  });

  readonly viewTableConfig: QdTableConfig<ViewPositionColumn> = {
    i18ns: 'i18n.prezius.billing.manual_invoice.correction',
    columns: [
      { column: 'rubrik', type: 'text', options: { isTranslated: true } },
      { column: 'amount_chf', type: 'currency', options: { showCurrencyUnit: false } }
    ]
  };

  readonly editSectionConfig: QdSectionConfig = {
    title: { i18n: 'i18n.prezius.billing.manual_invoice.correction.positions_heading' }
  };

  readonly reviewGridConfig: QdGridConfig = {
    columns: 4,
    disableResponsiveColspans: true
  };

  readonly quickEditConfig: QdQuickEditConfig<EditPositionColumn> = {
    canAdd: false,
    columns: [
      {
        name: 'feeRubric',
        type: 'enum',
        i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik',
        isEditable: (): boolean => false,
        options: FEE_RUBRIC_QUICK_EDIT_OPTIONS
      },
      {
        name: 'oldAmount',
        type: 'text',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.amount_old_chf',
        isEditable: (): boolean => false
      },
      {
        name: 'newAmount',
        type: 'text',
        i18n: 'i18n.prezius.billing.manual_invoice.correction.amount_new_chf',
        isEditable: (): boolean => true
      },
      {
        name: 'rowKey',
        type: 'text',
        i18n: '',
        isEditable: (): boolean => false,
        isHidden: true
      },
      {
        name: 'rowKind',
        type: 'text',
        i18n: '',
        isEditable: (): boolean => false,
        isHidden: true
      }
    ],
    secondaryActions: [
      {
        label: { i18n: 'i18n.prezius.billing.manual_invoice.positions.table.secondaryActions.delete' },
        isDisabled: (row: QdQuickEditRow<EditPositionColumn>): boolean => row.rowKind !== 'new',
        handler: (row: QdQuickEditRow<EditPositionColumn>): void => {
          this.removePositionByRowKey(String(row.rowKey));
        }
      }
    ]
  };

  viewSectionConfig: QdSectionConfig = this.buildReadOnlySectionConfig();
  reviewSectionConfig: QdSectionConfig = this.buildReadOnlySectionConfig();

  get positionsArray(): FormArray<PositionRowFormGroup> {
    return this.positionsForm.controls.positions;
  }

  ngOnInit(): void {
    const data: CorrectManualInvoiceDialogData = this.dialogRef.config.data ?? {
      invoiceId: '',
      isNeOnlyUser: false
    };
    this.invoiceId = data.invoiceId;
    this.isNeOnlyUser = data.isNeOnlyUser;

    this.loadPositions();
  }

  ngOnDestroy(): void {
    this.formSubscription?.unsubscribe();
  }

  reloadPositions(): void {
    this.loadPositions();
  }

  enterEditMode(): void {
    if (this.loading || this.loadFailed || this.submitting || this.versionConflict) {
      return;
    }
    this.errorBannerConfig = null;
    this.mode = 'edit';
  }

  openAddPositionDialog(): void {
    if (this.mode !== 'edit' || this.submitting) {
      return;
    }
    const data: ManualInvoicePositionData = { isNeOnlyUser: this.isNeOnlyUser };
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.manual_invoice.position.add_title' },
      dialogSize: QdDialogSize.Default,
      data
    };
    this.dialogService
      .open(ManualInvoicePositionFormComponent, config)
      .closed.pipe(take(1))
      .subscribe((result: ManualInvoicePositionResult | undefined): void => {
        if (result) {
          this.addPosition(result.position.feeRubric, result.position.costNoVat);
        }
      });
  }

  removePosition(index: number): void {
    const pos: EditablePosition | undefined = this.positions[index];
    if (!pos || !pos.isNew) {
      return;
    }
    this.positionsArray.removeAt(index);
    this.positions = this.positions.filter((_: EditablePosition, idx: number): boolean => idx !== index);
    this.updateViewTableData();
  }

  onQuickEditFieldBlurred(): void {
    this.syncAmountsFromForm();
  }

  saveChanges(): void {
    this.syncAmountsFromForm();
    if (this.isSaveChangesDisabled) {
      this.positionsForm.markAllAsTouched();
      return;
    }
    this.errorBannerConfig = null;
    this.mode = 'review';
  }

  isPositionChanged(pos: EditablePosition): boolean {
    return pos.isNew || pos.costNoVat !== pos.originalCostNoVat;
  }

  formatAmount(amount: number | null | undefined): string {
    return (amount ?? 0).toFixed(2);
  }

  get allAmountsValid(): boolean {
    return this.positions.every((pos: EditablePosition): boolean => this.isPositionAmountValid(pos));
  }

  get hasChanges(): boolean {
    return this.positions.some((pos: EditablePosition): boolean => this.isPositionChanged(pos));
  }

  get isSaveChangesDisabled(): boolean {
    return (
      this.mode !== 'edit' ||
      this.loading ||
      this.loadFailed ||
      this.submitting ||
      this.positions.length === 0 ||
      this.positionsForm.invalid ||
      !this.allAmountsValid
    );
  }

  get isSubmitDisabled(): boolean {
    return (
      this.mode !== 'review' ||
      this.loading ||
      this.loadFailed ||
      this.submitting ||
      this.versionConflict ||
      this.positions.length === 0 ||
      !this.allAmountsValid ||
      !this.hasChanges
    );
  }

  submitCorrection(): void {
    if (this.isSubmitDisabled) {
      return;
    }
    this.submitting = true;
    this.errorBannerConfig = null;
    this.refreshSectionConfigs();

    const updatedPositions: UpdatedManualInvoicePositionDto[] = this.positions
      .filter((pos: EditablePosition): boolean => !pos.isNew && pos.costNoVat !== pos.originalCostNoVat)
      .map((pos: EditablePosition): UpdatedManualInvoicePositionDto => ({
        positionId: pos.positionId!,
        costNoVat: pos.costNoVat!
      }));

    const newPositions: NewManualInvoicePositionDto[] = this.positions
      .filter((pos: EditablePosition): boolean => pos.isNew)
      .map((pos: EditablePosition): NewManualInvoicePositionDto => ({
        feeRubric: pos.feeRubric,
        costNoVat: pos.costNoVat!
      }));

    const request: CorrectManualInvoiceRequestDto = {
      invoiceVersion: this.invoiceVersion,
      updatedPositions,
      newPositions
    };

    this.manualInvoiceCorrectionsService
      .correctManualInvoice(this.invoiceId, request, 'response')
      .pipe(take(1))
      .subscribe({
        next: (): void => {
          this.notificationsService.add('global', {
            state: 'positive',
            i18n: 'i18n.prezius.billing.manual_invoice.correction.success',
            showAsSnackbar: true
          });
          this.dialogRef.close({ success: true });
        },
        error: (error: { status?: number }): void => {
          this.submitting = false;
          const errorKey: string = this.resolveSubmitErrorKey(error.status);
          this.versionConflict = error.status === 409;
          this.errorBannerConfig = this.createErrorBannerConfig(errorKey, error.status === 409);
          this.refreshSectionConfigs();
          this.notificationsService.add('global', {
            state: 'critical',
            i18n: errorKey,
            showAsSnackbar: true
          });
        }
      });
  }

  closeDialog(): void {
    this.dialogRef.close();
  }

  private loadPositions(): void {
    this.loading = true;
    this.loadFailed = false;
    this.versionConflict = false;
    this.errorBannerConfig = null;
    this.mode = 'view';
    this.refreshSectionConfigs();

    this.manualInvoicePositionsService
      .getManualInvoicePositions(this.invoiceId)
      .pipe(take(1))
      .subscribe({
        next: (response: ManualInvoicePositionsResponseDto): void => {
          this.invoiceVersion = response.invoiceVersion;
          this.positions = response.positions.map((pos: ManualInvoicePositionDto): EditablePosition => ({
            rowKey: this.createRowKey('pos'),
            positionId: pos.positionId,
            feeRubric: pos.feeRubric,
            originalCostNoVat: pos.costNoVat,
            costNoVat: pos.costNoVat,
            isNew: false
          }));
          this.rebuildPositionsForm();
          this.updateViewTableData();
          this.loading = false;
          this.refreshSectionConfigs();
        },
        error: (): void => {
          this.loading = false;
          this.loadFailed = true;
          this.errorBannerConfig = this.createErrorBannerConfig(
            'i18n.prezius.billing.manual_invoice.correction.load_error',
            true
          );
          this.refreshSectionConfigs();
        }
      });
  }

  private addPosition(feeRubric: FeeRubric, costNoVat: number): void {
    const parsedAmount: number | null = this.parseAmount(costNoVat);
    const newPosition: EditablePosition = {
      rowKey: this.createRowKey('new'),
      feeRubric,
      costNoVat: parsedAmount,
      isNew: true
    };
    this.positions = [...this.positions, newPosition];
    this.positionsArray.push(this.createRowFormGroup(newPosition));
    this.updateViewTableData();
  }

  private removePositionByRowKey(rowKey: string): void {
    const index: number = this.positions.findIndex((pos: EditablePosition): boolean => pos.rowKey === rowKey);
    if (index >= 0) {
      this.removePosition(index);
    }
  }

  private rebuildPositionsForm(): void {
    this.formSubscription?.unsubscribe();
    const rowGroups: PositionRowFormGroup[] = this.positions.map((pos: EditablePosition): PositionRowFormGroup =>
      this.createRowFormGroup(pos)
    );
    this.positionsForm = new FormGroup({
      positions: new FormArray<PositionRowFormGroup>(rowGroups)
    });
    this.formSubscription = this.positionsArray.valueChanges.subscribe((): void => {
      this.syncAmountsFromForm();
    });
  }

  private createRowFormGroup(pos: EditablePosition): PositionRowFormGroup {
    return new FormGroup<PositionRowControls>({
      feeRubric: new QdFormControl<FeeRubric | null>(pos.feeRubric),
      oldAmount: new QdFormControl<string | null>(pos.isNew ? '' : this.formatAmount(pos.originalCostNoVat)),
      newAmount: new QdFormControl<string | number | null>(
        pos.costNoVat !== null ? this.formatAmount(pos.costNoVat) : null,
        this.createAmountValidators(pos.isNew)
      ),
      rowKey: new QdFormControl<string | null>(pos.rowKey),
      rowKind: new QdFormControl<PositionRowKind | null>(pos.isNew ? 'new' : 'existing')
    });
  }

  private createAmountValidators(isNew: boolean): ValidatorFn[] {
    const minAmount: number = isNew ? MIN_NEW_POSITION_AMOUNT : 0;
    const amountValidator: ValidatorFn = (control: AbstractControl): ValidationErrors | null => {
      const value: unknown = control.value;
      if (value === null || value === undefined || (typeof value === 'string' && value.trim().length === 0)) {
        return null;
      }
      const parsed: number | null = this.parseAmount(value);
      if (parsed === null) {
        return { invalidAmount: 'i18n.prezius.billing.manual_invoice.correction.validation_error' };
      }
      if (parsed < minAmount) {
        return { min: 'i18n.qd.form.error.min' };
      }
      return null;
    };
    return [QdValidators.required(), amountValidator];
  }

  private syncAmountsFromForm(): void {
    this.positions.forEach((pos: EditablePosition, index: number): void => {
      const rowGroup: PositionRowFormGroup | undefined = this.positionsArray.at(index);
      if (rowGroup) {
        pos.costNoVat = this.parseAmount(rowGroup.controls.newAmount.value);
      }
    });
  }

  private updateViewTableData(): void {
    this.viewTableData = this.positions.map((pos: EditablePosition): ViewPositionRow => ({
      rubrik: `i18n.prezius.billing.manual_invoice.position.rubrik.${pos.feeRubric}`,
      amount_chf: pos.costNoVat ?? 0
    }));
  }

  private refreshSectionConfigs(): void {
    this.viewSectionConfig = this.buildReadOnlySectionConfig();
    this.reviewSectionConfig = this.buildReadOnlySectionConfig();
  }

  private buildReadOnlySectionConfig(): QdSectionConfig {
    return {
      title: { i18n: 'i18n.prezius.billing.manual_invoice.correction.positions_heading' },
      areActionsDisabled: this.submitting || this.versionConflict,
      actions: [
        {
          type: 'edit',
          label: { i18n: 'i18n.prezius.billing.manual_invoice.correction.edit_positions' },
          handler: (): void => this.enterEditMode()
        }
      ]
    };
  }

  private createErrorBannerConfig(i18n: string, includeReloadLink: boolean): QdPageInfoBannerConfig {
    return includeReloadLink
      ? {
          state: 'critical',
          i18n,
          link: {
            i18n: 'i18n.prezius.billing.manual_invoice.correction.reload',
            handler: (): void => this.reloadPositions()
          }
        }
      : {
          state: 'critical',
          i18n
        };
  }

  private isPositionAmountValid(pos: EditablePosition): boolean {
    const amount: number | null = pos.costNoVat;
    if (amount === null || !Number.isFinite(amount)) {
      return false;
    }
    const minAmount: number = pos.isNew ? MIN_NEW_POSITION_AMOUNT : 0;
    return amount >= minAmount;
  }

  private parseAmount(raw: unknown): number | null {
    if (raw === null || raw === undefined) {
      return null;
    }
    if (typeof raw === 'number') {
      return Number.isFinite(raw) ? raw : null;
    }
    if (typeof raw === 'string') {
      const trimmed: string = raw.trim();
      if (trimmed.length === 0) {
        return null;
      }
      const normalized: string = trimmed.replace(/'/g, '').replace(',', '.');
      const parsed: number = Number(normalized);
      return Number.isFinite(parsed) ? parsed : null;
    }
    return null;
  }

  private createRowKey(prefix: string): string {
    const key: string = `${prefix}_${this.nextRowKeyIndex}`;
    this.nextRowKeyIndex += 1;
    return key;
  }

  private resolveSubmitErrorKey(status: number | undefined): string {
    if (status === 409) {
      return 'i18n.prezius.billing.manual_invoice.correction.version_conflict';
    }
    if (status === 403) {
      return 'i18n.prezius.billing.manual_invoice.correction.forbidden_error';
    }
    if (status === 422) {
      return 'i18n.prezius.billing.manual_invoice.correction.validation_error';
    }
    return 'i18n.prezius.billing.manual_invoice.correction.error';
  }
}
