import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { EndpointsForFeaturesService } from '../modules/openapi';

@Injectable({
  providedIn: 'root'
})
export class FeatureFlagsService {
  private readonly endpointsForFeaturesService = inject(EndpointsForFeaturesService);

  getFeatureFlags(): Observable<{ [key: string]: boolean }> {
    return this.endpointsForFeaturesService.getFeatureFlags(undefined, 'body');
  }
}
