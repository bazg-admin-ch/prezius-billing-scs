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
  QdPageInfoBannerConfig,
  QdPageModule,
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

export interface ExternalInvoiceFormData {
  readonly countries: string[];
  readonly controlOffices: string[];
  readonly isNeOnlyUser: boolean;
}

const EMPTY_FORM_DATA: ExternalInvoiceFormData = {
  countries: [],
  controlOffices: [],
  isNeOnlyUser: false
};

const CORRESPONDENCE_LANGUAGES: string[] = ['en', 'de', 'fr', 'it'];

type PositionColumns = 'rubrik' | 'amount';

@Component({
  selector: 'app-external-invoice-form',
  templateUrl: './external-invoice-form.component.html',
  imports: [
    QdDialogModule,
    ReactiveFormsModule,
    QdColumnDirective,
    QdColumnsDirective,
    QdFormModule,
    QdButtonModule,
    QdTableModule,
    QdPageModule,
    TranslatePipe
  ]
})
export class ExternalInvoiceFormComponent implements OnInit {
  private readonly fb = inject(QdFormBuilder);
  private readonly dialogService = inject(QdDialogService);
  private readonly manualInvoiceService = inject(ManualInvoiceService);
  private readonly invoicesService = inject(InvoicesService);
  readonly dialogRef = inject<DialogRef<void>>(DialogRef);

  form: QdFormGroup;
  positions: CreateManualInvoiceItemRequestPositionsInner[] = [];
  isNeOnlyUser: boolean = false;

  readonly infoBannerConfig: QdPageInfoBannerConfig = {
    state: 'info',
    i18n: 'i18n.prezius.billing.external_invoice.info_banner'
  };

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

  readonly nameConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.name' }
  };

  readonly addressStreetConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.address_street' }
  };

  readonly addressStreetNumberConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.address_street_number' }
  };

  readonly zipCodeConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.zip_code' }
  };

  readonly cityConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.city' }
  };

  readonly referenceConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.reference' }
  };

  countryConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.country' },
    filter: true,
    options: []
  };

  languageConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.external_invoice.correspondence_language' },
    options: []
  };

  controlOfficeConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.control_office' },
    options: []
  };

  ngOnInit(): void {
    const data: ExternalInvoiceFormData = this.dialogRef.config.data ?? EMPTY_FORM_DATA;
    this.isNeOnlyUser = data.isNeOnlyUser;
    this.countryConfig = {
      ...this.countryConfig,
      options: data.countries.map((countryCode: string): QdFormOption => ({
        i18n: `i18n.prezius.billing.countries.${countryCode}`,
        value: countryCode
      }))
    };
    this.languageConfig = {
      ...this.languageConfig,
      options: CORRESPONDENCE_LANGUAGES.map((language: string): QdFormOption => ({
        i18n: `i18n.prezius.billing.external_invoice.language.${language}`,
        value: language
      }))
    };
    this.controlOfficeConfig = {
      ...this.controlOfficeConfig,
      options: this.getControlOfficeOptions(data)
    };
    this.form = this.fb.group({
      name: [null, [QdValidators.required(), QdValidators.maxLength(40)]],
      addressStreet: [null, [QdValidators.required(), QdValidators.maxLength(40)]],
      addressStreetNumber: [null, [QdValidators.required(), QdValidators.maxLength(10)]],
      zipCode: [null, [QdValidators.required(), QdValidators.maxLength(10)]],
      city: [null, [QdValidators.required(), QdValidators.maxLength(40)]],
      countryCode: [null, [QdValidators.required()]],
      correspondenceLanguage: [null, [QdValidators.required()]],
      controlOffice: [this.isNeOnlyUser ? ControlOffice.Cdfc : null, [QdValidators.required()]],
      billableBusinessId: [null, [QdValidators.required(), QdValidators.maxLength(50)]]
    });
  }

  private getControlOfficeOptions(data: ExternalInvoiceFormData): QdFormOption[] {
    return data.controlOffices
      .filter((office: string): boolean => (office === ControlOffice.Cdfc) === data.isNeOnlyUser)
      .map((office: string): QdFormOption => ({
        i18n: `i18n.prezius.billing.invoices.table.filter.controlOffice.${office}`,
        value: office
      }));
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
      billableBusinessId: this.form.get('billableBusinessId').value,
      controlOffice: this.form.get('controlOffice').value as ControlOffice,
      positions: this.positions,
      externalRecipient: {
        name: this.form.get('name').value,
        addressStreet: this.form.get('addressStreet').value,
        addressStreetNumber: this.form.get('addressStreetNumber').value,
        zipCode: this.form.get('zipCode').value,
        city: this.form.get('city').value,
        countryCode: this.form.get('countryCode').value,
        correspondenceLanguage: this.form.get('correspondenceLanguage').value
      }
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
