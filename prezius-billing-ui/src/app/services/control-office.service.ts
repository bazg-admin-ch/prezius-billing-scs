import { Injectable, inject } from '@angular/core';
import { BehaviorSubject, combineLatest, map, Observable, tap } from 'rxjs';
import { ControlOfficeAPIService } from '../modules/openapi';
import { QdAuthorizationService, QdRoleFilterMatcher } from '@quadrel-enterprise-ui/auth';

@Injectable({
  providedIn: 'root'
})
export class ControlOfficeService {
  private controlOfficeApiService = inject(ControlOfficeAPIService);
  private authorizationService = inject(QdAuthorizationService);

  private _controlOffices$: BehaviorSubject<string[]> = new BehaviorSubject([]);

  constructor() {
    this.isControlOffice$.subscribe(isControlOffice => {
      this.isControlOffice = isControlOffice;
    });
    this.isBazgOffice$.subscribe(isBazgOffice => {
      this.isBazgOffice = isBazgOffice;
    });
    this.isCdfcOffice$.subscribe(isCdfcOffice => {
      this.isCdfcOffice = isCdfcOffice;
    });
    this.isNeOnlyUser$.subscribe(isNeOnlyUser => {
      this.isNeOnlyUser = isNeOnlyUser;
    });
    this.isNeOnlyReadUser$.subscribe(isNeOnlyReadUser => {
      this.isNeOnlyReadUser = isNeOnlyReadUser;
    });
    this.isNeOnlyCorrectUser$.subscribe((isNeOnlyCorrectUser: boolean): void => {
      this.isNeOnlyCorrectUser = isNeOnlyCorrectUser;
    });
  }

  get controlOffices$() {
    return this._controlOffices$;
  }

  fetchControlOffices() {
    return this.controlOfficeApiService.getControlOffices('body').pipe(
      tap(controlOffices => {
        this._controlOffices$.next(controlOffices);
      })
    );
  }
  private isControlOffice$ = this.authorizationService.hasRoleForAllPartners({
    resource: 'order',
    operation: 'update'
  });

  private isBazgOffice$ = this.authorizationService.hasRoleForAllPartners({
    resource: 'order',
    tenant: 'BAZG'
  });

  private isCdfcOffice$ = this.authorizationService.hasRoleForAllPartners({
    resource: 'order',
    tenant: 'CDFC'
  });

  private isNeOnlyUser$: Observable<boolean> = this.isNeOnlyFor('update');

  private isNeOnlyReadUser$: Observable<boolean> = this.isNeOnlyFor('read');

  private isNeOnlyCorrectUser$: Observable<boolean> = this.isNeOnlyFor('correct');

  private isNeOnlyFor(operation: 'read' | 'update' | 'correct'): Observable<boolean> {
    return combineLatest([
      this.authorizationService.hasRoleForAllPartners({ resource: 'billing', operation, tenant: 'NE' }),
      this.authorizationService.hasRoleForAllPartners({ resource: 'billing', operation, tenant: 'BAZG' }),
      this.authorizationService.hasRoleForAllPartners({
        resource: 'billing',
        operation,
        tenant: QdRoleFilterMatcher.ALL
      })
    ]).pipe(
      map(
        ([hasNeRole, hasBazgRole, hasTenantlessRole]: [boolean, boolean, boolean]): boolean =>
          hasNeRole && !hasBazgRole && !hasTenantlessRole
      )
    );
  }

  isControlOffice = false;
  isBazgOffice = false;
  isCdfcOffice = false;
  isNeOnlyUser = false;
  isNeOnlyReadUser = false;
  isNeOnlyCorrectUser = false;
}
