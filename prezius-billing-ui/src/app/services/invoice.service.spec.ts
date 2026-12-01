import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { readJsonFile } from '../test/test-utils';
import { InvoicesService } from './invoices.service';
import { SearchInvoiceResponseItemDto, SearchInvoicesService } from '../modules/openapi';

describe('InvoicesService', (): void => {
  let serviceUnderTest: InvoicesService;
  let httpTestingController: HttpTestingController;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [InvoicesService, SearchInvoicesService]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  beforeEach(inject([InvoicesService], (invoiceService: InvoicesService): void => {
    serviceUnderTest = invoiceService;
  }));

  it('when called fetchInvoices() then call correct endpoint and return response', done => {
    serviceUnderTest.setCurrentFilter('filter=test');
    const mockResponse = readJsonFile('response/search_invoices.json');

    serviceUnderTest.fetchInvoices().subscribe((responseList: SearchInvoiceResponseItemDto[]) => {
      expect(responseList).toHaveLength(2);
      expect(responseList[0].id).toBe('6404249e-9022-4b8a-87f3-f70d674798f7');
      expect(responseList[0].businessId).toBe('240726-PMIS-09-575706');
      expect(responseList[0].businessPartner).toBe('Marlène Francine Bouverot');
      expect(responseList[0].intermediaryBusinessPartner).toBe('Intermediary Company');
      expect(responseList[0].office).toBe('CDFC');
      expect(responseList[0].creationDate).toBe('2024-07-26');
      expect(responseList[0].totalCostsWithVat).toBe(61);
      expect(responseList[0].billableKind).toBe('ORDER');
      expect(responseList[0].invoiceDocumentDeeplink).toBe('https://chartera-output.ch/invoice/123');

      expect(responseList[0].items).toHaveLength(2);
      expect(responseList[0].items?.[0].id).toBe('8ff8579d-f53d-48a6-80ca-8dccff4f68d6');
      expect(responseList[0].items?.[0].billableBusinessId).toBe('240724-PMHM-09-334052');
      expect(responseList[0].items?.[0].billableId).toBe('4af56438-2238-4628-9ccb-3087a05550dc');
      expect(responseList[0].items?.[0].totalCostsWithVat).toBe(29);
      expect(responseList[0].items?.[0].billingType).toBe('HALLMARKING_ORDER');
      expect(responseList[0].items?.[1].billableId).toBe('dc1eb57e-725c-4dd8-b201-8791b48620dd');
      expect(responseList[0].items?.[1].billableBusinessId).toBe('240724-PMAN-05-884059');
      expect(responseList[0].items?.[1].billingType).toBe('ANALYSIS_ORDER');
      expect(responseList[1].id).toBe('a0a0d02d-06b5-484d-8014-9035635af9b7');
      expect(responseList[1].intermediaryBusinessPartner).toBeNull();
      expect(responseList[1].invoiceDocumentDeeplink).toBe('https://chartera-output.ch/invoice/456');
      expect(responseList[1].totalCostsWithVat).toBe(131.5);

      done();
    });

    // The generated service makes the call with query parameters
    const request = httpTestingController.expectOne(
      req => req.url.includes('/ui-api/invoices') && req.method === 'GET'
    );
    expect(request.request.method).toBe('GET');
    request.flush(mockResponse);
    httpTestingController.verify();
  });
});
