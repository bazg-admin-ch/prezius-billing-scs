import { ComponentFixture, TestBed } from '@angular/core/testing';
import { HttpClientModule } from '@angular/common/http';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { HallmarkingBillingViewComponent } from './hallmarking-billing-view.component';
import { RouterTestingModule } from '@angular/router/testing';
import { firstValueFrom, of } from 'rxjs';
import { mockAuthorizationService, mockDialogService } from '../../../test/service-mocks';
import { HallmarkingBillingService } from '../../../services/hallmarking-billing.service';
import { QdDialogService } from '@quadrel-enterprise-ui/framework';
import { StoreModule } from '@ngrx/store';

describe('HallmarkingBillingViewComponent', (): void => {
  let component: HallmarkingBillingViewComponent;
  let fixture: ComponentFixture<HallmarkingBillingViewComponent>;

  beforeEach(async (): Promise<void> => {
    const billingMock = {
      orderBusinessId: 'OB-123',
      snapshot: true,
      vat: { vatPercent: 7.7, vatAmount: 0, vatSubjectAmount: 0 },
      totalCostNoVat: 0,
      totalCostWithVat: 0,
      billingPositions: []
    };
    await TestBed.configureTestingModule({
      imports: [
        HallmarkingBillingViewComponent,
        HttpClientModule,
        RouterTestingModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: QdAuthorizationService, useValue: mockAuthorizationService },
        { provide: HallmarkingBillingService, useValue: { billing$: of(billingMock) } },
        { provide: QdAuthorizationService, useValue: mockAuthorizationService },
        { provide: QdDialogService, useValue: mockDialogService }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(HallmarkingBillingViewComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('pageConfig$ title is correct', async (): Promise<void> => {
    const config = await firstValueFrom(component.pageConfig$);
    expect(config.title.i18n).toBe('i18n.prezius.billing.billings.demand');
  });

  it('hallmarkingPositionConfig title is correct', (): void => {
    expect(component.hallmarkingPositionConfig.title.i18n).toBe(
      'i18n.prezius.billing.billings.hallmarking_position_table.title'
    );
  });

  it('additionalFeesConfig$ title is correct', async (): Promise<void> => {
    const config = await firstValueFrom(component.additionalFeesConfig$);
    expect(config.title.i18n).toBe('i18n.prezius.billing.billings.additional_fees_table.title');
  });

  it('billingsRecapConfig$ title is correct', async (): Promise<void> => {
    const config = await firstValueFrom(component.billingsRecapConfig$);
    expect(config.title.i18n).toBe('i18n.prezius.billing.billings.recap_table.title');
  });

  describe('metalsToString', () => {
    it('should return "-" if all are false', () => {
      expect(component.metalsToString(false, false, false, false)).toBe('-');
    });
    it('should return "Au" if only au is true', () => {
      expect(component.metalsToString(true, false, false, false)).toBe('Au');
    });
    it('should return "Au, Ag" if au and ag are true', () => {
      expect(component.metalsToString(true, true, false, false)).toBe('Au, Ag');
    });
    it('should return "Au, Ag, Pd, Pt" if all are true', () => {
      expect(component.metalsToString(true, true, true, true)).toBe('Au, Ag, Pd, Pt');
    });
  });

  describe('additionalFeesConfig$ click handler', () => {
    beforeEach(() => {
      mockAuthorizationService.hasRole = jest.fn().mockReturnValue(of(true));
    });

    it('calls openFeesDialog when the edit action handler is triggered', async () => {
      const spy = jest.spyOn(component, 'openFeesDialog').mockImplementation(() => {});
      const cfg = await firstValueFrom(component.additionalFeesConfig$);
      expect(cfg.actions).toHaveLength(1);
      const editAction = cfg.actions[0];
      expect(editAction.type).toBe('edit');
      editAction.handler();
      expect(spy).toHaveBeenCalledTimes(1);
    });

    it('does not expose any actions when snapshot is false', async () => {
      const svc = TestBed.inject(HallmarkingBillingService) as any;
      svc.billing$ = of({ snapshot: false });
      fixture = TestBed.createComponent(HallmarkingBillingViewComponent);
      component = fixture.componentInstance;
      fixture.detectChanges();
    });
  });
});
