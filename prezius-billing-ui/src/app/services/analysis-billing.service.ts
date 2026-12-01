import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import {
  GetAnalysisBillingService,
  GetAnalysisBillingResponseDto,
  UpdateAnAnalysisFeeService,
  UpdateAnalysisFeeRequestBodyUiRestDto,
  UpdateAnalysisFeeResponseBodyUiRestDto,
  UpdateAnAnalysisPositionFeeService,
  UpdateAnalysisPositionFeeFeeRequestDto
} from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class AnalysisBillingService {
  private getAnalysisBillingService = inject(GetAnalysisBillingService);
  private updateAnAnalysisFeeService = inject(UpdateAnAnalysisFeeService);
  private updateAnAnalysisPositionFeeService = inject(UpdateAnAnalysisPositionFeeService);

  public orderId: string = null;

  public billing = new BehaviorSubject<GetAnalysisBillingResponseDto>(null);

  get billing$() {
    return this.billing.asObservable();
  }

  fetchBillingByOrderId(): Observable<GetAnalysisBillingResponseDto> {
    if (!this.orderId) {
      return;
    }

    return this.getAnalysisBillingService.getAnalysisBilling(this.orderId, 'body').pipe(
      tap(billing => {
        this.billing.next(billing);
      })
    );
  }

  updateFees(
    orderId: string,
    feesData: UpdateAnalysisFeeRequestBodyUiRestDto
  ): Observable<UpdateAnalysisFeeResponseBodyUiRestDto> {
    return this.updateAnAnalysisFeeService.updateAnalysisFee(this.orderId, feesData, 'body');
  }

  updatePositionFees(positionId: string, overridePrice: number): Observable<void> {
    const requestBody: UpdateAnalysisPositionFeeFeeRequestDto = {
      overridePrice: overridePrice
    };
    return this.updateAnAnalysisPositionFeeService.updateAnalysisPositionFee(
      this.orderId,
      positionId,
      requestBody,
      'body'
    );
  }
}
