import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot } from '@angular/router';
import { of } from 'rxjs';
import { AnalysisBillingResolverService } from './analysis-billing-resolver.service';
import { AnalysisBillingService } from './analysis-billing.service';
import { OrderService } from './order.service';
import { GetAnalysisBillingResponseDto, OrderType } from '../modules/openapi';

describe('AnalysisBillingResolverService', () => {
  let resolver: AnalysisBillingResolverService;
  let mockBillingService: jest.Mocked<Partial<AnalysisBillingService>>;
  let mockOrderService: jest.Mocked<Partial<OrderService>>;
  let mockRoute: Partial<ActivatedRouteSnapshot>;

  const mockBilling: GetAnalysisBillingResponseDto = {
    orderId: 'd0a38069-1e17-4429-b751-77ee66fc06ab',
    orderBusinessId: '241205-PMAN-01-111999'
  } as GetAnalysisBillingResponseDto;

  beforeEach(() => {
    mockBillingService = {
      fetchBillingByOrderId: jest.fn().mockReturnValue(of(mockBilling))
    };

    mockOrderService = {
      fetchOrderIdByBusinessId: jest.fn().mockReturnValue(of('d0a38069-1e17-4429-b751-77ee66fc06ab'))
    };

    TestBed.configureTestingModule({
      providers: [
        AnalysisBillingResolverService,
        { provide: AnalysisBillingService, useValue: mockBillingService },
        { provide: OrderService, useValue: mockOrderService }
      ]
    });

    resolver = TestBed.inject(AnalysisBillingResolverService);
  });

  it('should be created', () => {
    expect(resolver).toBeTruthy();
  });

  it('should resolve with orderId from route queryParams', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    mockRoute = {
      queryParams: { 'order-id': orderId }
    };

    resolver.resolve(mockRoute as ActivatedRouteSnapshot).subscribe(result => {
      expect(result).toEqual(mockBilling);
      expect(mockBillingService.orderId).toBe(orderId);
      expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
      expect(mockOrderService.fetchOrderIdByBusinessId).not.toHaveBeenCalled();
      done();
    });
  });

  it('should resolve with orderBusinessId when orderId not present', done => {
    const orderBusinessId = '241205-PMAN-01-111999';
    const resolvedOrderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    mockRoute = {
      queryParams: { 'order-business-id': orderBusinessId }
    };

    resolver.resolve(mockRoute as ActivatedRouteSnapshot).subscribe(result => {
      expect(result).toEqual(mockBilling);
      expect(mockOrderService.fetchOrderIdByBusinessId).toHaveBeenCalledWith(orderBusinessId, OrderType.Analysis);
      expect(mockBillingService.orderId).toBe(resolvedOrderId);
      expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
      done();
    });
  });
});
