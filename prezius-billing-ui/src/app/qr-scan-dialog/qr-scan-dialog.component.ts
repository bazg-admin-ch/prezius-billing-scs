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
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';

const ORDER_BUSINESS_ID_PATTERN = /^\d{6}-(PMHM|PMAN)-0[1-9]-\d{6}\/[1-9]\d?$/;

@Component({
  selector: 'app-qr-scan-dialog',
  templateUrl: './qr-scan-dialog.component.html',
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
export class QrScanDialogComponent implements OnInit {
  private dialogRef = inject<DialogRef<QrScanDialogResult>>(DialogRef);
  private fb = inject(QdFormBuilder);

  form: QdFormGroup;
  scanInputConfig: QdFormInputConfiguration = {
    inputType: 'text',
    hasAutofocus: true,
    label: { i18n: 'i18n.prezius.billing.qrScanDialog.scannedText.label' },
    hint: { i18n: 'i18n.prezius.billing.qrScanDialog.scannedText.hint' }
  };

  get qrScanResult(): QrScanDialogResult {
    const scannedText = this.form.get('scannedText')?.value;
    if (!scannedText) {
      return null;
    }
    const [orderBusinessId, positionNumber] = scannedText.split('/');
    if (!orderBusinessId || !positionNumber) {
      return null;
    }
    return {
      orderBusinessId: orderBusinessId,
      positionNumber: positionNumber
    };
  }

  ngOnInit(): void {
    this.form = this.fb.group({
      scannedText: [null, [QdValidators.pattern(ORDER_BUSINESS_ID_PATTERN), QdValidators.required()]]
    });
  }

  cancel() {
    this.dialogRef.close(null);
  }

  submit() {
    if (this.form.valid) {
      this.dialogRef.close(this.qrScanResult);
    }
  }
}

export interface QrScanDialogResult {
  orderBusinessId: string;
  positionNumber: string;
}
