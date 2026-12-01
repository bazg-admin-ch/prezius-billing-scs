import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { appEnvironment, backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { OrderService } from './order.service';
import { OrderType } from '../models/OrderType';
import { readJsonFile } from '../test/test-utils';
import { BASE_PATH, GetOrderIdByOrderBusinessIdUIAPIService } from '../modules/openapi';

describe('OrderService', (): void => {
  let service: OrderService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        OrderService,
        GetOrderIdByOrderBusinessIdUIAPIService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([OrderService], (orderService: OrderService): void => {
    service = orderService;
  }));

  it('when called fetchOrderIdByBusinessId() then call correct endpoint and return response', done => {
    const expectedOrderId = '352175aa-12bb-4122-ab86-1c83f86ce149';
    const mockResponse = readJsonFile('response/get_order_id');
    const orderBusinessId = 'id_575';
    const orderType = OrderType.HALLMARKING;

    service.fetchOrderIdByBusinessId(orderBusinessId, orderType).subscribe(data => {
      expect(data).toBe(expectedOrderId);
      done();
    });

    const request = httpTestingController.expectOne(
      `${appEnvironment.BACKEND_SERVICE_API}api/ui/orders/HALLMARKING/${orderBusinessId}/id`
    );
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
