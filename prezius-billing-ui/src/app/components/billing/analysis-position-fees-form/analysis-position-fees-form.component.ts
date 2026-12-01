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
import { switchMap } from 'rxjs';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'fees-form',
  templateUrl: './analysis-position-fees-form.component.html',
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
export class AnalysisPositionFeesFormComponent implements OnInit {
  private readonly billingService = inject(AnalysisBillingService);
  private readonly dialogRef = inject<
    DialogRef<{
      orderId: string;
      positionId: string;
      overridePrice: number;
    }>
  >(DialogRef);
  private readonly fb = inject(QdFormBuilder);

  orderId: string = null;
  positionId: string = null;
  overridePrice: number = null;
  form: QdFormGroup;

  overridePriceFormConfig: QdFormInputConfiguration = {
    label: { i18n: 'i18n.prezius.billing.position-fee-form.label.override_price' },
    hint: { i18n: 'i18n.prezius.billing.position-fee-form.hint.override_price' },
    inputType: 'number'
  };

  ngOnInit(): void {
    this.overridePrice = this.dialogRef.config.data?.overridePrice;
    this.orderId = this.dialogRef.config.data?.orderId;
    this.positionId = this.dialogRef.config.data?.positionId;
    this.form = this.fb.group({
      overridePrice: [this.overridePrice, [QdValidators.required(), QdValidators.min(0)]]
    });
  }

  submitForm() {
    const overridePrice: number = parseFloat(this.form.get('overridePrice')?.value);
    this.billingService
      .updatePositionFees(this.positionId, overridePrice)
      .pipe(switchMap(() => this.billingService.fetchBillingByOrderId()))
      .subscribe();
    this.closeDialog();
  }

  closeDialog() {
    this.dialogRef.close();
  }
}
