import { Component } from '@angular/core';
import { QdPageConfig, QdPageModule, QdSectionModule } from '@quadrel-enterprise-ui/framework';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-no-access',
  templateUrl: './no-access.component.html',
  imports: [QdPageModule, QdSectionModule, TranslatePipe]
})
export class NoAccessComponent {
  pageConfig: QdPageConfig = {
    title: { i18n: 'i18n.forbidden.noAccess' }
  };
}
