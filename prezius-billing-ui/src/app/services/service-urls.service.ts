import { Observable } from 'rxjs';
import { Injectable, inject } from '@angular/core';
import { ServiceURLsUIAPIService, ServiceUrlsResponseDto } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class ServiceUrlsService {
  private readonly serviceUrlsUiapiService = inject(ServiceURLsUIAPIService);

  getServiceUrls(): Observable<ServiceUrlsResponseDto> {
    return this.serviceUrlsUiapiService.getServiceUrls('body');
  }
}
