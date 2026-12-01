import { Component, OnInit, inject } from '@angular/core';
import { HallmarkingFeeUpdateRequestDto } from '../../../modules/openapi';
import { HallmarkingBillingService } from '../../../services/hallmarking-billing.service';
import {
  QdFormBuilder,
  QdFormCheckboxesConfiguration,
  QdFormGroup,
  QdFormInputConfiguration,
  QdValidators,
  QdDialogModule,
  QdColumnDirective,
  QdColumnsDirective,
  QdFormModule,
  QdButtonModule
} from '@quadrel-enterprise-ui/framework';
import { DialogRef } from '@angular/cdk/dialog';
import { take } from 'rxjs';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'fees-form',
  templateUrl: './hallmarking-fees-form.component.html',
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
export class HallmarkingFeesFormComponent implements OnInit {
  private billingService = inject(HallmarkingBillingService);
  dialogRef = inject<
    DialogRef<{
      preziusFeesUpdateFormData: HallmarkingFeeUpdateRequestDto;
      orderId: string;
    }>
  >(DialogRef);
  private fb = inject(QdFormBuilder);

  public orderId: string = null;
  fees: HallmarkingFeeUpdateRequestDto;
  form: QdFormGroup;

  onSiteControlHallmarkingFee: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.on_site_control_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.on_site_control_fee' },
    inputType: 'number',
    step: 0.25
  };
  onSiteTransferFee: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.on_site_transfer_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.on_site_transfer_fee' },
    inputType: 'number',
    step: 0.25
  };
  transferFee: QdFormCheckboxesConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.transfer_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.transfer_fee' },
    options: [{ i18n: 'i18n.prezius.billing.form.label.transfer_fee_activated', value: 'activated' }]
  };
  packingFee: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.packing_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.packing_fee' },
    inputType: 'number',
    step: 0.25
  };
  additionalContractFee: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.additional_contract_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.additional_contract_fee' },
    inputType: 'number',
    step: 0.25
  };

  ngOnInit(): void {
    this.fees = this.dialogRef.config.data?.preziusFeesUpdateFormData;
    this.orderId = this.dialogRef.config.data?.orderId;
    this.form = this.fb.group({
      onSiteControlHallmarkingFee: [
        this.fees.onSiteControlHallmarkingFeeHours,
        [QdValidators.required(), QdValidators.min(0)]
      ],
      onSiteTransferFee: [this.fees.onSiteTransferFeeHours, [QdValidators.required(), QdValidators.min(0)]],
      transferFee: [this.fees.transferFixedPrice ? ['activated'] : []],
      packingFee: [this.fees.packingFeeHours, [QdValidators.required(), QdValidators.min(0)]],
      additionalContractFee: [this.fees.additionalContractFee, [QdValidators.required(), QdValidators.min(0)]]
    });
  }

  submitForm() {
    const batchData: HallmarkingFeeUpdateRequestDto = {
      onSiteControlHallmarkingFeeHours: parseFloat(this.form.get('onSiteControlHallmarkingFee')?.value),
      onSiteTransferFeeHours: parseFloat(this.form.get('onSiteTransferFee')?.value),
      transferFixedPrice: this.form.get('transferFee')?.value.includes('activated'),
      packingFeeHours: parseFloat(this.form.get('packingFee')?.value),
      additionalContractFee: parseFloat(this.form.get('additionalContractFee')?.value)
    };
    this.billingService
      .updateBilling(batchData)
      .pipe(take(1))
      .subscribe(() => this.billingService.fetchBillingByOrderId().pipe(take(1)).subscribe());
    this.closeDialog();
  }

  closeDialog() {
    this.dialogRef.close();
  }
}
