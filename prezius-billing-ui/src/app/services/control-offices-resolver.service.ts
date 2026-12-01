import { Injectable, inject } from '@angular/core';
import { Resolve } from '@angular/router';
import { Observable } from 'rxjs';
import { ControlOfficeService } from './control-office.service';

@Injectable({
  providedIn: 'root'
})
export class ControlOfficesResolverService implements Resolve<string[]> {
  private controlOfficeService = inject(ControlOfficeService);

  resolve(): Observable<string[]> {
    return this.controlOfficeService.fetchControlOffices();
  }
}
