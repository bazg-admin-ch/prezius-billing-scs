import { ServiceUrlsService } from './service-urls.service';
import { HttpClientTestingModule, HttpTestingController, TestRequest } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { readJsonFile } from '../test/test-utils';
import { appEnvironment, backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { BASE_PATH, ServiceURLsUIAPIService, ServiceUrlsResponseDto } from '../modules/openapi';

describe('ServiceUrlsService', (): void => {
  let service: ServiceUrlsService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        ServiceUrlsService,
        ServiceURLsUIAPIService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([ServiceUrlsService], (serviceUrlsService: ServiceUrlsService): void => {
    service = serviceUrlsService;
  }));

  it('should call correct endpoint and return response', (done: jest.DoneCallback): void => {
    const mockResponse = readJsonFile('response/get-service-urls');

    service.getServiceUrls().subscribe((data: ServiceUrlsResponseDto): void => {
      expect(data.preziusAnalysisServiceBaseUrl).toEqual('http://localhost:4269/prezius-analysis/');
      expect(data.preziusOrderServiceBaseUrl).toEqual('http://localhost:4200/prezius-order/');
      expect(data.preziusReportingServiceBaseUrl).toEqual('http://localhost:4206/prezius-reporting/');
      expect(data.preziusApplicationServiceBaseUrl).toEqual('http://localhost:4297/prezius-application/');
      expect(data.preziusMatchmakingServiceBaseUrl).toEqual('http://localhost:4221/prezius-matchmaking/');
      expect(data.preziusRegisterServiceBaseUrl).toEqual('http://localhost:4290/prezius-register/');
      expect(data.preziusAuditServiceBaseUrl).toEqual('http://localhost:4265/prezius-audit/');
      done();
    });

    const request: TestRequest = httpTestingController.expectOne(
      `${appEnvironment.BACKEND_SERVICE_API}api/ui/service-urls`
    );
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
