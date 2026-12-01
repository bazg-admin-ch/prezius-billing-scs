import { Injectable, inject } from '@angular/core';
import { ActivatedRouteSnapshot, Resolve } from '@angular/router';
import { Observable, switchMap } from 'rxjs';
import { HallmarkingBillingService } from './hallmarking-billing.service';
import { GetHallmarkingBillingResponseDto, OrderType } from '../modules/openapi';
import { isValidUuid } from '../utils/UuidUtils';
import { OrderService } from './order.service';

@Injectable({
  providedIn: 'root'
})
export class HallmarkingBillingResolverService implements Resolve<GetHallmarkingBillingResponseDto> {
  private readonly billingService = inject(HallmarkingBillingService);
  private readonly orderService = inject(OrderService);

  resolve(route: ActivatedRouteSnapshot): Observable<GetHallmarkingBillingResponseDto> {
    this.billingService.orderId = route.queryParams['order-business-id'] || route.queryParams['order-id'];
    if (isValidUuid(this.billingService.orderId)) {
      return this.billingService.fetchBillingByOrderId();
    }
    return this.orderService.fetchOrderIdByBusinessId(this.billingService.orderId, OrderType.Hallmarking).pipe(
      switchMap((orderUuid: string) => {
        this.billingService.orderId = orderUuid;
        return this.billingService.fetchBillingByOrderId();
      })
    );
  }
}
