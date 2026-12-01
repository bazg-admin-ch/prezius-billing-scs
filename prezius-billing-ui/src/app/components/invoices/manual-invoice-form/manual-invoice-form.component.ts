import { Component, OnInit, inject } from '@angular/core';
import {
  QdDialogConfig,
  QdDialogService,
  QdDialogSize,
  QdFormBuilder,
  QdFormDropdownConfiguration,
  QdFormGroup,
  QdFormInputConfiguration,
  QdFormOption,
  QdTableConfig,
  QdValidators,
  QdDialogModule,
  QdColumnDirective,
  QdColumnsDirective,
  QdFormModule,
  QdButtonModule,
  QdTableModule
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { take } from 'rxjs';
import {
  BusinessPartnerUiRestDto,
  ControlOffice,
  CreateManualInvoiceItemRequest,
  CreateManualInvoiceItemRequestPositionsInner,
  ManualInvoiceService
} from '../../../modules/openapi';
import { InvoicesService } from '../../../services/invoices.service';
import {
  ManualInvoicePositionData,
  ManualInvoicePositionFormComponent,
  ManualInvoicePositionResult
} from '../manual-invoice-position-form/manual-invoice-position-form.component';
import { formatCurrency } from '../../../shared/formatCurrency';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

export interface ManualInvoiceFormData {
  readonly businessPartners: BusinessPartnerUiRestDto[];
  readonly controlOffices: string[];
  readonly isNeOnlyUser: boolean;
  readonly isControlOfficeEnabled: boolean;
}

const EMPTY_FORM_DATA: ManualInvoiceFormData = {
  businessPartners: [],
  controlOffices: [],
  isNeOnlyUser: false,
  isControlOfficeEnabled: false
};

type PositionColumns = 'rubrik' | 'amount';

@Component({
  selector: 'app-manual-invoice-form',
  templateUrl: './manual-invoice-form.component.html',
  imports: [
    QdDialogModule,
    ReactiveFormsModule,
    QdColumnDirective,
    QdColumnsDirective,
    QdFormModule,
    QdButtonModule,
    QdTableModule,
    TranslatePipe
  ]
})
export class ManualInvoiceFormComponent implements OnInit {
  private readonly fb = inject(QdFormBuilder);
  private readonly dialogService = inject(QdDialogService);
  private readonly manualInvoiceService = inject(ManualInvoiceService);
  private readonly invoicesService = inject(InvoicesService);
  readonly dialogRef = inject<DialogRef<void>>(DialogRef);

  form: QdFormGroup;
  positions: CreateManualInvoiceItemRequestPositionsInner[] = [];
  isNeOnlyUser: boolean = false;
  isControlOfficeEnabled: boolean = false;

  readonly positionsTableConfig: QdTableConfig<PositionColumns> = {
    i18ns: 'i18n.prezius.billing.manual_invoice.positions.table',
    columns: [
      { column: 'rubrik', type: 'text', options: { isTranslated: true } },
      { column: 'amount', type: 'text' }
    ],
    secondaryActions: [
      {
        type: 'edit',
        handler: data => this.openEditPositionDialog(data.index)
      },
      {
        type: 'delete',
        handler: data => this.removePosition(data.index)
      }
    ]
  };

  businessPartnerConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.business_partner' },
    filter: true,
    options: []
  };

  controlOfficeConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.control_office' },
    options: []
  };

  readonly referenceConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.reference' }
  };

  ngOnInit(): void {
    const data: ManualInvoiceFormData = this.dialogRef.config.data ?? EMPTY_FORM_DATA;
    this.isNeOnlyUser = data.isNeOnlyUser;
    this.isControlOfficeEnabled = data.isControlOfficeEnabled;
    this.businessPartnerConfig = {
      ...this.businessPartnerConfig,
      options: data.businessPartners.map(bp => ({ i18n: bp.name, value: bp.id }))
    };
    this.controlOfficeConfig = {
      ...this.controlOfficeConfig,
      options: this.getControlOfficeOptions(data)
    };
    this.form = this.fb.group({
      businessPartnerId: [null, [QdValidators.required()]],
      billableBusinessId: [null, [QdValidators.required(), QdValidators.maxLength(50)]],
      controlOffice: [this.getInitialControlOffice(), this.isControlOfficeEnabled ? [QdValidators.required()] : []]
    });
  }

  private getControlOfficeOptions(data: ManualInvoiceFormData): QdFormOption[] {
    return data.controlOffices
      .filter((office: string): boolean => (office === ControlOffice.Cdfc) === data.isNeOnlyUser)
      .map((office: string): QdFormOption => ({
        i18n: `i18n.prezius.billing.invoices.table.filter.controlOffice.${office}`,
        value: office
      }));
  }

  private getInitialControlOffice(): ControlOffice | null {
    if (this.isNeOnlyUser) {
      return ControlOffice.Cdfc;
    }
    return this.isControlOfficeEnabled ? null : ControlOffice.Bazg;
  }

  get isSaveDisabled(): boolean {
    return !this.form.valid || this.positions.length === 0;
  }

  get positionsTableData() {
    return this.positions.map(p => ({
      rubrik: `i18n.prezius.billing.manual_invoice.position.rubrik.${p.feeRubric}`,
      amount: formatCurrency(p.costNoVat)
    }));
  }

  openAddPositionDialog(): void {
    const data: ManualInvoicePositionData = { isNeOnlyUser: this.isNeOnlyUser };
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.manual_invoice.position.add_title' },
      dialogSize: QdDialogSize.Default,
      data
    };
    this.dialogService
      .open(ManualInvoicePositionFormComponent, config)
      .closed.pipe(take(1))
      .subscribe((result: ManualInvoicePositionResult | undefined) => {
        if (result) {
          this.positions = [...this.positions, result.position];
        }
      });
  }

  private openEditPositionDialog(index: number): void {
    const data: ManualInvoicePositionData = {
      position: this.positions[index],
      index,
      isNeOnlyUser: this.isNeOnlyUser
    };
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.manual_invoice.position.edit_title' },
      dialogSize: QdDialogSize.Default,
      data
    };
    this.dialogService
      .open(ManualInvoicePositionFormComponent, config)
      .closed.pipe(take(1))
      .subscribe((result: ManualInvoicePositionResult | undefined) => {
        if (result) {
          const updated = [...this.positions];
          updated[result.index!] = result.position;
          this.positions = updated;
        }
      });
  }

  private removePosition(index: number): void {
    this.positions = this.positions.filter((_, i) => i !== index);
  }

  saveInvoice(): void {
    const request: CreateManualInvoiceItemRequest = {
      businessPartnerId: this.form.get('businessPartnerId').value,
      billableBusinessId: this.form.get('billableBusinessId').value,
      controlOffice: this.form.get('controlOffice').value as ControlOffice,
      positions: this.positions
    };
    this.manualInvoiceService
      .createManualInvoiceItem(request, 'body')
      .pipe(take(1))
      .subscribe(() => {
        this.invoicesService.fetchInvoices().pipe(take(1)).subscribe();
        this.dialogRef.close();
      });
  }

  closeDialog(): void {
    this.dialogRef.close();
  }
}
