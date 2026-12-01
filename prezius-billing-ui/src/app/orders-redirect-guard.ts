import { Injectable, inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, RouterStateSnapshot } from '@angular/router';
import { serviceBaseURLs } from '../environments/environment';
import { HallmarkingBillingService } from './services/hallmarking-billing.service';
import { AnalysisBillingService } from './services/analysis-billing.service';

@Injectable({
  providedIn: 'root'
})
export class OrdersRedirectGuard implements CanActivate {
  private hallmarkingBillingService = inject(HallmarkingBillingService);
  private analysisBillingService = inject(AnalysisBillingService);

  canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot): boolean {
    if (this.hallmarkingBillingService.orderId) {
      window.location.href = `${serviceBaseURLs.order}hallmarking-orders/${this.hallmarkingBillingService.orderId}/details`;
    } else if (this.analysisBillingService.orderId) {
      window.location.href = `${serviceBaseURLs.order}analysis-orders/${this.analysisBillingService.orderId}/details`;
    } else {
      window.location.href = `${serviceBaseURLs.order}orders`;
    }
    return true;
  }
}
