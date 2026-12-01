import { Component, OnInit, inject } from '@angular/core';
import {
  QdFormBuilder,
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
import { AnalysisBillingService } from '../../../services/analysis-billing.service';
import { UpdateAnalysisFeeRequestBodyUiRestDto } from '../../../modules/openapi';
import { switchMap } from 'rxjs';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'fees-form',
  templateUrl: './analysis-fees-form.component.html',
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
export class AnalysisFeesFormComponent implements OnInit {
  private readonly billingService = inject(AnalysisBillingService);
  private readonly dialogRef = inject<
    DialogRef<{
      updateFormData: UpdateAnalysisFeeRequestBodyUiRestDto;
      orderId: string;
    }>
  >(DialogRef);
  private readonly fb = inject(QdFormBuilder);

  private orderId: string = null;
  private fees: UpdateAnalysisFeeRequestBodyUiRestDto;
  form: QdFormGroup;

  packingFee: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.form.label.packing_fee' },
    hint: { i18n: 'i18n.prezius.billing.form.hint.packing_fee' },
    inputType: 'number',
    step: 0.25
  };

  ngOnInit(): void {
    this.fees = this.dialogRef.config.data?.updateFormData;
    this.orderId = this.dialogRef.config.data?.orderId;
    this.form = this.fb.group({
      packingFee: [this.fees.packingFeeHours, [QdValidators.required(), QdValidators.min(0)]]
    });
  }

  submitForm() {
    const updateData: UpdateAnalysisFeeRequestBodyUiRestDto = {
      packingFeeHours: parseFloat(this.form.get('packingFee')?.value)
    };
    this.billingService
      .updateFees(this.orderId, updateData)
      .pipe(switchMap(() => this.billingService.fetchBillingByOrderId()))
      .subscribe();
    this.closeDialog();
  }

  closeDialog() {
    this.dialogRef.close();
  }
}
