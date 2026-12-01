import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { BusinessPartnerService } from './businesspartner.service';
import { readJsonFile } from '../test/test-utils';
import { appEnvironment, backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';
import { BASE_PATH, BusinessPartnerAPIService } from '../modules/openapi';

describe('BusinessPartnerService', (): void => {
  let service: BusinessPartnerService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        BusinessPartnerService,
        BusinessPartnerAPIService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([BusinessPartnerService], (businesspartnerService: BusinessPartnerService): void => {
    service = businesspartnerService;
  }));

  it('when called fetchBusinessPartners() then call correct endpoint and return response', done => {
    const mockResponse = readJsonFile('response/get-business-partners.json');
    service.fetchBusinessPartners().subscribe(data => {
      expect(mockResponse[0].id === data[0].id).toBeTruthy();
      expect(mockResponse[0].name === data[0].name).toBeTruthy();
      done();
    });

    const request = httpTestingController.expectOne(`${appEnvironment.BACKEND_SERVICE_API}api/ui/businesspartners`);
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
