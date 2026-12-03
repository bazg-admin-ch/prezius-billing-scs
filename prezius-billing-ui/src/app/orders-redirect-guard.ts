import { Injectable, inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, RouterStateSnapshot } from '@angular/router';
import { serviceBaseURLs } from '../environments/environment';
import { BROWSER_WINDOW } from './services/browser-window';
import { HallmarkingBillingService } from './services/hallmarking-billing.service';
import { AnalysisBillingService } from './services/analysis-billing.service';

@Injectable({
  providedIn: 'root'
})
export class OrdersRedirectGuard implements CanActivate {
  private hallmarkingBillingService = inject(HallmarkingBillingService);
  private analysisBillingService = inject(AnalysisBillingService);
  private readonly browserWindow = inject(BROWSER_WINDOW);

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean {
    if (this.hallmarkingBillingService.orderId) {
      this.browserWindow.location.href = `${serviceBaseURLs.order}hallmarking-orders/${this.hallmarkingBillingService.orderId}/details`;
    } else if (this.analysisBillingService.orderId) {
      this.browserWindow.location.href = `${serviceBaseURLs.order}analysis-orders/${this.analysisBillingService.orderId}/details`;
    } else {
      this.browserWindow.location.href = `${serviceBaseURLs.order}orders`;
    }
    return true;
  }
}
