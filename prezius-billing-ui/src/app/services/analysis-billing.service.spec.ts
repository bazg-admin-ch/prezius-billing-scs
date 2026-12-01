import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { AnalysisBillingService } from './analysis-billing.service';
import { appEnvironment, backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { readJsonFile } from '../test/test-utils';
import {
  BASE_PATH,
  GetAnalysisBillingService,
  UpdateAnAnalysisFeeService,
  UpdateAnAnalysisPositionFeeService,
  UpdateAnalysisFeeRequestBodyUiRestDto
} from '../modules/openapi';

describe('AnalysisBillingService', (): void => {
  let service: AnalysisBillingService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        AnalysisBillingService,
        GetAnalysisBillingService,
        UpdateAnAnalysisFeeService,
        UpdateAnAnalysisPositionFeeService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([AnalysisBillingService], (analysisBillingService: AnalysisBillingService): void => {
    service = analysisBillingService;
  }));

  it('when called fetchBillingByOrderId() then call correct endpoint and return response', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    const mockResponse = readJsonFile('response/get-analysis-billing-by-order.json');

    service.orderId = orderId;
    service.fetchBillingByOrderId().subscribe(data => {
      expect(data).toBe(mockResponse);
      expect(data.orderId).toBe('d0a38069-1e17-4429-b751-77ee66fc06ab');
      expect(data.orderBusinessId).toBe('241205-PMAN-01-111999');
      expect(data.snapshot).toBeTruthy();
      expect(data.metals.length).toBe(2);
      expect(data.metals[0]).toBe('GOLD');
      expect(data.metals[1]).toBe('PALLADIUM');
      expect(data.shippingFee).toBe(2.5);
      expect(data.packingFee.hours).toBe(3.0);
      expect(data.packingFee.totalPrice).toBe(1.0);
      expect(data.totalCostNoVat).toBe(245.0);
      expect(data.totalCostWithVat).toBe(256.3);
      expect(data.vat.vatAmount).toBe(0.9);
      expect(data.vat.vatPercent).toBe(8.1);
      expect(data.vat.vatSubjectAmount).toBe(7.6);
      expect(data.analysisType).toBe('CONFORMITY_EVALUATION');
      expect(data.analysisOption).toBe('CLEAN_SOLUTION');
      expect(data.clientReference).toBe('clientReference abc');
      expect(data.costsSummaryDocumentDeeplink).toBe('https://chartera-output.ch/order');
      expect(data.billingPositions.length).toBe(1);
      expect(data.billingPositions[0].id).toBe('7f9d1751-71e5-4aa2-bb08-a1cbbe8bb903');
      expect(data.billingPositions[0].positionId).toBe('f6765289-fdcf-4f15-9472-2c8bdea6a41a');
      expect(data.billingPositions[0].positionNumber).toBe(1);
      expect(data.billingPositions[0].price).toBe(34.0);
      expect(data.billingPositions[0].description).toBe('position description');
      expect(data.billingPositions[0].overridePrice).toBe(763.4);
      done();
    });

    const request = httpTestingController.expectOne(
      `${appEnvironment.BACKEND_SERVICE_API}api/ui/analysis-orders/${orderId}/billings`
    );
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });

  it('when called updateFees() then call correct endpoint and return response', done => {
    const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';
    const expectedRequestBody = readJsonFile('request/update-analysis-fees.json');
    const updateFormData: UpdateAnalysisFeeRequestBodyUiRestDto = {
      packingFeeHours: 6.75
    };

    service.orderId = orderId;
    service.updateFees(orderId, updateFormData).subscribe(() => {
      done();
    });

    const request = httpTestingController.expectOne(
      `${appEnvironment.BACKEND_SERVICE_API}api/ui/orders/${orderId}/analysis-fees`
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toStrictEqual(expectedRequestBody);
    request.flush({});
    httpTestingController.verify();
  });

  it('when called updatePositionFees() then call correct endpoint and return response', done => {
    const orderId = '3cfeb7cc-c6fc-4339-a37e-144c41f47468';
    const positionId = '0a7babdd-e219-4dbd-9903-ff4ac5ff4c1c';
    const expectedRequestBody = readJsonFile('request/update-analysis-position-fees.json');
    const overridePrice = 547.3;

    service.orderId = orderId;
    service.updatePositionFees(positionId, overridePrice).subscribe(() => {
      done();
    });

    const request = httpTestingController.expectOne(
      `${appEnvironment.BACKEND_SERVICE_API}api/ui/orders/${orderId}/analysis-positions/${positionId}/fees`
    );
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toStrictEqual(expectedRequestBody);
    request.flush({});
    httpTestingController.verify();
  });
});
