import { Injectable, inject } from '@angular/core';
import { Resolve } from '@angular/router';
import { Observable } from 'rxjs';
import { BusinessPartnerService } from './businesspartner.service';
import { BusinessPartnerUiRestDto } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class BusinessPartnerResolverService implements Resolve<BusinessPartnerUiRestDto[]> {
  private businessPartnerService = inject(BusinessPartnerService);

  resolve(): Observable<BusinessPartnerUiRestDto[]> {
    return this.businessPartnerService.fetchBusinessPartners();
  }
}
