import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot } from '@angular/router';
import { of } from 'rxjs';
import { HallmarkingBillingResolverService } from './hallmarking-billing-resolver.service';
import { HallmarkingBillingService } from './hallmarking-billing.service';
import { OrderService } from './order.service';
import { GetHallmarkingBillingResponseDto, OrderType } from '../modules/openapi';

describe('HallmarkingBillingResolverService', () => {
  let resolver: HallmarkingBillingResolverService;
  let mockBillingService: jest.Mocked<Partial<HallmarkingBillingService>>;
  let mockOrderService: jest.Mocked<Partial<OrderService>>;
  let mockRoute: Partial<ActivatedRouteSnapshot>;

  const mockBilling: GetHallmarkingBillingResponseDto = {
    orderId: 'd0a38069-1e17-4429-b751-77ee66fc06ab',
    orderBusinessId: '241205-PHAL-01-111999'
  } as GetHallmarkingBillingResponseDto;

  beforeEach(() => {
    mockBillingService = {
      fetchBillingByOrderId: jest.fn().mockReturnValue(of(mockBilling))
    };

    mockOrderService = {
      fetchOrderIdByBusinessId: jest.fn().mockReturnValue(of('d0a38069-1e17-4429-b751-77ee66fc06ab'))
    };

    TestBed.configureTestingModule({
      providers: [
        HallmarkingBillingResolverService,
        { provide: HallmarkingBillingService, useValue: mockBillingService },
        { provide: OrderService, useValue: mockOrderService }
      ]
    });

    resolver = TestBed.inject(HallmarkingBillingResolverService);
  });

  it('should be created', () => {
    expect(resolver).toBeTruthy();
  });

  it('should resolve with valid UUID from order-id query param', done => {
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

  it('should resolve with valid UUID from order-business-id query param', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    mockRoute = {
      queryParams: { 'order-business-id': orderId }
    };

    resolver.resolve(mockRoute as ActivatedRouteSnapshot).subscribe(result => {
      expect(result).toEqual(mockBilling);
      expect(mockBillingService.orderId).toBe(orderId);
      expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
      expect(mockOrderService.fetchOrderIdByBusinessId).not.toHaveBeenCalled();
      done();
    });
  });

  it('should fetch orderId when order-business-id is not a UUID', done => {
    const orderBusinessId = '241205-PHAL-01-111999';
    const resolvedOrderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    mockRoute = {
      queryParams: { 'order-business-id': orderBusinessId }
    };

    resolver.resolve(mockRoute as ActivatedRouteSnapshot).subscribe(result => {
      expect(result).toEqual(mockBilling);
      expect(mockOrderService.fetchOrderIdByBusinessId).toHaveBeenCalledWith(orderBusinessId, OrderType.Hallmarking);
      expect(mockBillingService.orderId).toBe(resolvedOrderId);
      expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
      done();
    });
  });
});
