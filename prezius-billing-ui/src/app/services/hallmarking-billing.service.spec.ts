import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { HallmarkingBillingService } from './hallmarking-billing.service';
import {
  BASE_PATH,
  GetHallmarkingBillingService,
  UpdateHallmarkingFeeService,
  HallmarkingFeeUpdateRequestDto
} from '../modules/openapi';
import { backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { readJsonFile } from '../test/test-utils';

describe('HallmarkingBillingService', () => {
  let service: HallmarkingBillingService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        HallmarkingBillingService,
        GetHallmarkingBillingService,
        UpdateHallmarkingFeeService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    service = TestBed.inject(HallmarkingBillingService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should fetch hallmarking billing by order id', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    const mockResponse = readJsonFile('response/get-hallmarking-billing-by-order.json');

    service.orderId = orderId;
    service.fetchBillingByOrderId().subscribe(billing => {
      expect(billing).toEqual(mockResponse);
      expect(billing.orderId).toBe(orderId);
      expect(billing.orderBusinessId).toBe('241205-PHAL-01-111999');
      done();
    });

    const req = httpTestingController.expectOne(
      `${backendServiceEndpointWithoutTrailingSlash}/api/ui/hallmarking-orders/${orderId}/billings`
    );
    expect(req.request.method).toBe('GET');
    req.flush(mockResponse);
  });

  it('should return undefined when orderId is not set', () => {
    service.orderId = null;
    const result = service.fetchBillingByOrderId();
    expect(result).toBeUndefined();
  });

  it('should update billing fees', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    const feesData: HallmarkingFeeUpdateRequestDto = {
      onSiteControlHallmarkingFeeHours: 3.5,
      onSiteTransferFeeHours: 2.0,
      packingFeeHours: 1.5,
      additionalContractFee: 5.0
    };

    service.orderId = orderId;
    service.updateBilling(feesData).subscribe(result => {
      done();
    });

    const req = httpTestingController.expectOne(
      `${backendServiceEndpointWithoutTrailingSlash}/api/ui/hallmarking-orders/${orderId}/fees`
    );
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual(feesData);
    req.flush({});
  });

  it('should update billing$ BehaviorSubject when fetching billing', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    const mockResponse = readJsonFile('response/get-hallmarking-billing-by-order.json');

    service.orderId = orderId;

    service.billing$.subscribe(billing => {
      if (billing) {
        expect(billing).toEqual(mockResponse);
        done();
      }
    });

    service.fetchBillingByOrderId().subscribe();

    const req = httpTestingController.expectOne(
      `${backendServiceEndpointWithoutTrailingSlash}/api/ui/hallmarking-orders/${orderId}/billings`
    );
    req.flush(mockResponse);
  });
});
