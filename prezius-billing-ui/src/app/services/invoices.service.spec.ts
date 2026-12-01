import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { inject, TestBed } from '@angular/core/testing';
import { readJsonFile } from '../test/test-utils';
import { InvoicesService } from './invoices.service';
import { SearchInvoiceResponseItemDto, SearchInvoicesService } from '../modules/openapi';
import { of } from 'rxjs';

describe('InvoicesService', (): void => {
  let serviceUnderTest: InvoicesService;
  let httpTestingController: HttpTestingController;
  let searchInvoicesService: SearchInvoicesService;

  beforeEach((): void => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [InvoicesService, SearchInvoicesService]
    });
    httpTestingController = TestBed.inject(HttpTestingController);
    searchInvoicesService = TestBed.inject(SearchInvoicesService);
  });

  beforeEach(inject([InvoicesService], (invoiceService: InvoicesService): void => {
    serviceUnderTest = invoiceService;
  }));

  afterEach(() => {
    httpTestingController.verify();
  });

  describe('invoice$ observable', () => {
    it('should return observable of invoices', done => {
      serviceUnderTest.invoice$.subscribe((invoices: SearchInvoiceResponseItemDto[]) => {
        expect(invoices).toEqual([]);
        done();
      });
    });
  });

  describe('setCurrentFilter', () => {
    it('should set the current filter', () => {
      const filterString = 'filter=officeName$CFEC';
      serviceUnderTest.setCurrentFilter(filterString);
      expect((serviceUnderTest as any).currentFilter).toBe(filterString);
    });

    it('should update current filter when called multiple times', () => {
      serviceUnderTest.setCurrentFilter('filter=first');
      serviceUnderTest.setCurrentFilter('filter=second');
      expect((serviceUnderTest as any).currentFilter).toBe('filter=second');
    });

    it('should handle empty string filter', () => {
      serviceUnderTest.setCurrentFilter('');
      expect((serviceUnderTest as any).currentFilter).toBe('');
    });
  });

  describe('fetchInvoices', () => {
    it('when called with filter then fetch invoices and return response', done => {
      serviceUnderTest.setCurrentFilter('filter=officeName$CFEC&search=240726');
      const mockResponse = readJsonFile('response/search_invoices.json');

      jest.spyOn(searchInvoicesService, 'searchInvoices').mockReturnValue(of(mockResponse));

      serviceUnderTest.fetchInvoices().subscribe((responseList: SearchInvoiceResponseItemDto[]) => {
        expect(responseList).toHaveLength(2);
        expect(responseList[0].id).toBe('6404249e-9022-4b8a-87f3-f70d674798f7');
        expect(responseList[0].businessId).toBe('240726-PMIS-09-575706');
        done();
      });
    });

    it('when called without filter then return existing invoice$ observable', done => {
      serviceUnderTest.setCurrentFilter('');

      serviceUnderTest.fetchInvoices().subscribe((invoices: SearchInvoiceResponseItemDto[]) => {
        expect(invoices).toEqual([]);
        done();
      });
    });

    it('when fetched invoices then update invoice$ subject', done => {
      serviceUnderTest.setCurrentFilter('filter=officeName$CFEC');
      const mockResponse = readJsonFile('response/search_invoices.json');

      jest.spyOn(searchInvoicesService, 'searchInvoices').mockReturnValue(of(mockResponse));

      serviceUnderTest.fetchInvoices().subscribe(() => {
        serviceUnderTest.invoice$.subscribe((invoices: SearchInvoiceResponseItemDto[]) => {
          expect(invoices).toHaveLength(2);
          done();
        });
      });
    });

    it('when filter has only filter param then pass only filter to service', done => {
      serviceUnderTest.setCurrentFilter('filter=officeName$CFEC');
      const mockResponse = readJsonFile('response/search_invoices.json');

      const searchInvoicesSpy = jest.spyOn(searchInvoicesService, 'searchInvoices').mockReturnValue(of(mockResponse));

      serviceUnderTest.fetchInvoices().subscribe(() => {
        expect(searchInvoicesSpy).toHaveBeenCalledWith('officeName$CFEC', undefined, 'body');
        done();
      });
    });

    it('when filter has only search param then pass only search to service', done => {
      serviceUnderTest.setCurrentFilter('search=240726');
      const mockResponse = readJsonFile('response/search_invoices.json');

      const searchInvoicesSpy = jest.spyOn(searchInvoicesService, 'searchInvoices').mockReturnValue(of(mockResponse));

      serviceUnderTest.fetchInvoices().subscribe(() => {
        expect(searchInvoicesSpy).toHaveBeenCalledWith(undefined, '240726', 'body');
        done();
      });
    });

    it('when filter has both filter and search params then pass both to service', done => {
      serviceUnderTest.setCurrentFilter('filter=officeName$CFEC&search=240726');
      const mockResponse = readJsonFile('response/search_invoices.json');

      const searchInvoicesSpy = jest.spyOn(searchInvoicesService, 'searchInvoices').mockReturnValue(of(mockResponse));

      serviceUnderTest.fetchInvoices().subscribe(() => {
        expect(searchInvoicesSpy).toHaveBeenCalledWith('officeName$CFEC', '240726', 'body');
        done();
      });
    });
  });

  describe('downloadCsv', () => {
    it('should call httpClient.get with correct URL and responseType', () => {
      const filterData = 'filter=officeName$CFEC';
      const expectedUrl = 'http://localhost:8084/prezius-billing/ui-api/invoices/report?filter=officeName$CFEC';

      serviceUnderTest.downloadCsv(filterData);

      const req = httpTestingController.expectOne(expectedUrl);
      expect(req.request.method).toBe('GET');
      expect(req.request.responseType).toBe('arraybuffer');
      req.flush(new ArrayBuffer(0));
    });

    it('should call downloadFile when response is received', () => {
      const filterData = 'filter=officeName$CFEC';
      const mockArrayBuffer = new ArrayBuffer(8);
      const downloadFileSpy = jest.spyOn(serviceUnderTest, 'downloadFile').mockImplementation(() => {});

      serviceUnderTest.downloadCsv(filterData);

      const req = httpTestingController.expectOne(req => req.url.includes('/ui-api/invoices/report'));
      req.flush(mockArrayBuffer);

      expect(downloadFileSpy).toHaveBeenCalledWith(mockArrayBuffer, 'application/csv');
    });

    it('should handle empty filter data', () => {
      const expectedUrl = 'http://localhost:8084/prezius-billing/ui-api/invoices/report?';

      serviceUnderTest.downloadCsv('');

      const req = httpTestingController.expectOne(expectedUrl);
      expect(req.request.method).toBe('GET');
      req.flush(new ArrayBuffer(0));
    });

    it('should use default empty string when no filter provided', () => {
      const expectedUrl = 'http://localhost:8084/prezius-billing/ui-api/invoices/report?';

      serviceUnderTest.downloadCsv();

      const req = httpTestingController.expectOne(expectedUrl);
      expect(req.request.method).toBe('GET');
      req.flush(new ArrayBuffer(0));
    });
  });

  describe('downloadFile', () => {
    let createElementSpy: jest.SpyInstance;
    let appendChildSpy: jest.SpyInstance;
    let clickSpy: jest.Mock;
    let removeSpy: jest.Mock;

    beforeEach(() => {
      clickSpy = jest.fn();
      removeSpy = jest.fn();
      const mockElement = {
        style: {},
        href: '',
        download: '',
        click: clickSpy,
        remove: removeSpy
      };

      createElementSpy = jest.spyOn(document, 'createElement').mockReturnValue(mockElement as any);
      appendChildSpy = jest.spyOn(document.body, 'appendChild').mockImplementation(() => mockElement as any);

      // Mock both URL methods
      global.URL.createObjectURL = jest.fn().mockReturnValue('blob:mock-url');
      global.URL.revokeObjectURL = jest.fn();
    });

    afterEach(() => {
      createElementSpy.mockRestore();
      appendChildSpy.mockRestore();
    });

    it('should create download link and trigger download', () => {
      const mockData = new ArrayBuffer(8);
      const type = 'application/csv';

      serviceUnderTest.downloadFile(mockData, type);

      expect(createElementSpy).toHaveBeenCalledWith('a');
      expect(appendChildSpy).toHaveBeenCalled();
      expect(clickSpy).toHaveBeenCalled();
      expect(removeSpy).toHaveBeenCalled();
    });

    it('should set correct file name', () => {
      const mockData = new ArrayBuffer(8);
      const type = 'application/csv';

      serviceUnderTest.downloadFile(mockData, type);

      const mockElement = createElementSpy.mock.results[0]?.value;
      expect(mockElement?.download).toBe('report.wdx');
    });

    it('should hide the element', () => {
      const mockData = new ArrayBuffer(8);
      const type = 'application/csv';

      serviceUnderTest.downloadFile(mockData, type);

      const mockElement = createElementSpy.mock.results[0]?.value;
      expect(mockElement?.style.display).toBe('none');
    });

    it('should revoke object URL after download', () => {
      const mockData = new ArrayBuffer(8);
      const type = 'application/csv';

      serviceUnderTest.downloadFile(mockData, type);

      expect(global.URL.revokeObjectURL).toHaveBeenCalled();
    });
  });
});
