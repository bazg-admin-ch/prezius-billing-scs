import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { BehaviorSubject, Observable, tap } from 'rxjs';
import { InvoiceService, SearchInvoiceResponseItemDto, SearchInvoicesService } from '../modules/openapi';
import { appEnvironment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class InvoicesService {
  private searchInvoicesService = inject(SearchInvoicesService);
  private invoiceService = inject(InvoiceService);
  private httpClient = inject(HttpClient);

  private invoice = new BehaviorSubject<SearchInvoiceResponseItemDto[]>([]);
  private currentFilter: string = '';

  get invoice$() {
    return this.invoice.asObservable();
  }

  setCurrentFilter(currentFilter: string) {
    this.currentFilter = currentFilter;
  }

  fetchInvoices(): Observable<SearchInvoiceResponseItemDto[]> {
    if (this.currentFilter) {
      const params = new URLSearchParams(this.currentFilter);
      const filter = params.get('filter') || undefined;
      const search = params.get('search') || undefined;

      return this.searchInvoicesService.searchInvoices(filter, search, 'body').pipe(
        tap(invoices => {
          this.invoice.next(invoices);
        })
      );
    }
    return this.invoice$;
  }

  cancelInvoice(invoiceId: string): Observable<void> {
    return this.invoiceService.cancelInvoice(invoiceId);
  }

  downloadCsv(filterData: string = '') {
    this.httpClient
      .get(`${appEnvironment.BACKEND_SERVICE_API}ui-api/invoices/report?${filterData}`, {
        responseType: 'arraybuffer'
      })
      .subscribe(response => this.downloadFile(response, 'application/csv'));
  }

  downloadFile(data: any, type: string) {
    const fileName = 'report.wdx';
    const element = document.createElement('a');
    document.body.appendChild(element);
    element.style.display = 'none';
    const blob = new Blob([data], { type: type });
    const url = window.URL.createObjectURL(blob);
    element.href = url;
    element.download = fileName;
    element.click();
    window.URL.revokeObjectURL(url);
    element.remove();
  }
}
