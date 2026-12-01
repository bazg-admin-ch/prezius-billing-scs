import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import {
  GetHallmarkingBillingService,
  GetHallmarkingBillingResponseDto,
  UpdateHallmarkingFeeService,
  HallmarkingFeeUpdateRequestDto
} from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class HallmarkingBillingService {
  private getHallmarkingBillingService = inject(GetHallmarkingBillingService);
  private updateHallmarkingFeeService = inject(UpdateHallmarkingFeeService);

  public orderId: string = null;
  private billing = new BehaviorSubject<GetHallmarkingBillingResponseDto>(null);

  get billing$() {
    return this.billing.asObservable();
  }

  fetchBillingByOrderId(): Observable<GetHallmarkingBillingResponseDto> {
    if (!this.orderId) {
      return;
    }
    return this.getHallmarkingBillingService.getHallmarkingBilling(this.orderId, 'body').pipe(
      tap(billing => {
        this.billing.next(billing);
      })
    );
  }

  updateBilling(feesData: HallmarkingFeeUpdateRequestDto): Observable<void> {
    return this.updateHallmarkingFeeService.update(this.orderId, feesData, 'body');
  }
}
