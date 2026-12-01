import { Component, OnInit, inject } from '@angular/core';
import {
  QdFormBuilder,
  QdFormDropdownConfiguration,
  QdFormGroup,
  QdFormInputConfiguration,
  QdFormOption,
  QdValidators,
  QdDialogModule,
  QdColumnDirective,
  QdColumnsDirective,
  QdFormModule,
  QdButtonModule
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { CreateManualInvoiceItemRequestPositionsInner, FeeRubric } from '../../../modules/openapi';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

export interface ManualInvoicePositionData {
  position?: CreateManualInvoiceItemRequestPositionsInner;
  index?: number;
  isNeOnlyUser?: boolean;
}

export interface ManualInvoicePositionResult {
  position: CreateManualInvoiceItemRequestPositionsInner;
  index?: number;
}

const FEE_RUBRIC_OPTIONS: QdFormOption[] = [
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.HALLMARKING',
    value: FeeRubric.Hallmarking
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.ANALYSIS_AND_EXPERTISE_NO_VAT',
    value: FeeRubric.AnalysisAndExpertiseNoVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.ANALYSIS_AND_EXPERTISE_WITH_VAT',
    value: FeeRubric.AnalysisAndExpertiseWithVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.OTHER_SERVICES_NO_VAT',
    value: FeeRubric.OtherServicesNoVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.OTHER_SERVICES_WITH_VAT',
    value: FeeRubric.OtherServicesWithVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.SHIPPING_FEES_NO_VAT',
    value: FeeRubric.ShippingFeesNoVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.SHIPPING_FEES_WITH_VAT',
    value: FeeRubric.ShippingFeesWithVat
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.REGISTRATION_RENEWAL_MARK',
    value: FeeRubric.RegistrationRenewalMark
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.REGISTRATION_RENEWAL_MELTERS_LICENCE',
    value: FeeRubric.RegistrationRenewalMeltersLicence
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.PROFESSIONAL_LICENSE_TRADER',
    value: FeeRubric.ProfessionalLicenseTrader
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.BANK_TRADE_FEES',
    value: FeeRubric.BankTradeFees
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.PURCHASE_MELTING_GOODS',
    value: FeeRubric.PurchaseMeltingGoods
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.COURSE_FEES',
    value: FeeRubric.CourseFees
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.IMPORT_EXPORT_CONTROL',
    value: FeeRubric.ImportExportControl
  },
  {
    i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik.MARKET_SURVEILLANCE',
    value: FeeRubric.MarketSurveillance
  }
];

@Component({
  selector: 'app-manual-invoice-position-form',
  templateUrl: './manual-invoice-position-form.component.html',
  imports: [
    QdDialogModule,
    ReactiveFormsModule,
    QdColumnDirective,
    QdColumnsDirective,
    QdFormModule,
    QdButtonModule,
    TranslatePipe
  ]
})
export class ManualInvoicePositionFormComponent implements OnInit {
  private readonly fb = inject(QdFormBuilder);
  readonly dialogRef = inject<DialogRef<ManualInvoicePositionResult>>(DialogRef);

  form: QdFormGroup;

  feeRubricConfig: QdFormDropdownConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.position.rubrik' },
    options: []
  };

  readonly amountConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.manual_invoice.position.amount' },
    inputType: 'number',
    step: 0.05
  };

  ngOnInit(): void {
    const data: ManualInvoicePositionData = this.dialogRef.config.data ?? {};
    this.feeRubricConfig = {
      ...this.feeRubricConfig,
      options: data.isNeOnlyUser
        ? FEE_RUBRIC_OPTIONS.filter((option: QdFormOption): boolean => option.value === FeeRubric.Hallmarking)
        : FEE_RUBRIC_OPTIONS
    };
    this.form = this.fb.group({
      feeRubric: [data.position?.feeRubric ?? null, [QdValidators.required()]],
      costNoVat: [data.position?.costNoVat ?? null, [QdValidators.required(), QdValidators.min(0.05)]]
    });
  }

  savePosition(): void {
    const result: ManualInvoicePositionResult = {
      position: {
        feeRubric: this.form.get('feeRubric').value as FeeRubric,
        costNoVat: parseFloat(this.form.get('costNoVat')!.value)
      },
      index: this.dialogRef.config.data?.index
    };
    this.dialogRef.close(result);
  }

  closeDialog(): void {
    this.dialogRef.close();
  }
}
