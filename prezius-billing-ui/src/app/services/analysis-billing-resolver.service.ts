import { Injectable, inject } from '@angular/core';
import { ActivatedRouteSnapshot, Resolve } from '@angular/router';
import { Observable, switchMap } from 'rxjs';
import { OrderService } from './order.service';
import { AnalysisBillingService } from './analysis-billing.service';
import { GetAnalysisBillingResponseDto, OrderType } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class AnalysisBillingResolverService implements Resolve<GetAnalysisBillingResponseDto> {
  private readonly billingService = inject(AnalysisBillingService);
  private readonly orderService = inject(OrderService);

  resolve(route: ActivatedRouteSnapshot): Observable<GetAnalysisBillingResponseDto> {
    this.billingService.orderId = route.queryParams['order-id'];
    if (this.billingService.orderId) {
      return this.billingService.fetchBillingByOrderId();
    }
    const orderBusinessId = route.queryParams['order-business-id'];
    return this.orderService.fetchOrderIdByBusinessId(orderBusinessId, OrderType.Analysis).pipe(
      switchMap((orderUuid: string) => {
        this.billingService.orderId = orderUuid;
        return this.billingService.fetchBillingByOrderId();
      })
    );
  }
}
