import { Component, inject } from '@angular/core';
import { DialogRef } from '@angular/cdk/dialog';
import { QdDialogModule, QdTextSectionModule, QdButtonModule } from '@quadrel-enterprise-ui/framework';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-correction-confirmation-dialog',
  templateUrl: './correction-confirmation-dialog.component.html',
  imports: [QdDialogModule, QdTextSectionModule, QdButtonModule, TranslatePipe]
})
export class CorrectionConfirmationDialogComponent {
  private readonly dialogRef = inject<DialogRef<any>>(DialogRef);

  close(): void {
    this.dialogRef.close();
  }

  confirm(): void {
    this.dialogRef.close({ confirmed: true });
  }
}
