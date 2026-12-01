import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, catchError, Observable, of, tap } from 'rxjs';
import { BusinessPartnerAPIService, BusinessPartnerUiRestDto } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class BusinessPartnerService {
  private businessPartnerApiService = inject(BusinessPartnerAPIService);

  private businessPartners = new BehaviorSubject([]);

  get businessPartners$() {
    return this.businessPartners.asObservable();
  }

  fetchBusinessPartners() {
    return this.businessPartnerApiService.getBusinessPartners('body').pipe(
      tap(businessPartners => {
        this.businessPartners.next(businessPartners);
      }),
      catchError((): Observable<BusinessPartnerUiRestDto[]> => {
        return of([]);
      })
    );
  }
}
