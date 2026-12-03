import { TestBed } from '@angular/core/testing';
import { mockAnalysisBillingService, mockHallmarkingBillingService } from './test/service-mocks';
import { OrdersRedirectGuard } from './orders-redirect-guard';
import { AnalysisBillingService } from './services/analysis-billing.service';
import { HallmarkingBillingService } from './services/hallmarking-billing.service';
import { BROWSER_WINDOW, BrowserWindow } from './services/browser-window';

describe('OrdersRedirectGuard', (): void => {
  let service: OrdersRedirectGuard;
  let browserWindow: BrowserWindow;

  beforeEach((): void => {
    browserWindow = { location: { href: '' } };
    TestBed.configureTestingModule({
      providers: [
        {
          provide: AnalysisBillingService,
          useValue: mockAnalysisBillingService
        },
        {
          provide: HallmarkingBillingService,
          useValue: mockHallmarkingBillingService
        },
        { provide: BROWSER_WINDOW, useValue: browserWindow }
      ]
    });
    service = TestBed.inject(OrdersRedirectGuard);
  });

  it('when called canActivate() then set default window location href and return true', done => {
    expect(browserWindow.location.href).toBe('');

    const response: boolean = service.canActivate(null, null);
    expect(response).toBe(true);
    expect(browserWindow.location.href).toBe(`http://localhost:4200/prezius-order/orders`);
    done();
  });

  it('when called canActivate() with analysis order id then set correct window location href and return true', done => {
    expect(browserWindow.location.href).toBe('');
    const ANALYSIS_ORDER_ID: string = 'a2e8b208-b355-4d18-b53b-c5389d0f0a97';
    mockAnalysisBillingService.orderId = ANALYSIS_ORDER_ID;

    const response: boolean = service.canActivate(null, null);
    expect(response).toBe(true);
    expect(browserWindow.location.href).toBe(
      `http://localhost:4200/prezius-order/analysis-orders/${ANALYSIS_ORDER_ID}/details`
    );
    done();
  });

  it('when called canActivate() with hallmarking order id then set correct window location href and return true', done => {
    expect(browserWindow.location.href).toBe('');
    const HALLMARKING_ORDER_ID: string = '3c29c561-56cb-4fb8-ac97-74aa7c798d8f';
    mockHallmarkingBillingService.orderId = HALLMARKING_ORDER_ID;

    const response: boolean = service.canActivate(null, null);
    expect(response).toBe(true);
    expect(browserWindow.location.href).toBe(
      `http://localhost:4200/prezius-order/hallmarking-orders/${HALLMARKING_ORDER_ID}/details`
    );
    done();
  });
});
