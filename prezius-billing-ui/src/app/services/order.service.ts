import { Injectable, inject } from '@angular/core';
import { map, Observable } from 'rxjs';
import { GetOrderIdByOrderBusinessIdUIAPIService, GetOrderIdResponseDto, OrderType } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class OrderService {
  private readonly getOrderIdService = inject(GetOrderIdByOrderBusinessIdUIAPIService);

  fetchOrderIdByBusinessId(orderBusinessId: string, orderType: string): Observable<string> {
    return this.getOrderIdService
      .getByOrderBusinessId(orderType as OrderType, orderBusinessId, 'body')
      .pipe(map((response: GetOrderIdResponseDto) => response.orderId));
  }
}
