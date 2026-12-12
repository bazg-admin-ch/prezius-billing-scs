import { Component, OnInit, inject } from '@angular/core';
import { catchError, combineLatest, EMPTY, map, Observable, of, shareReplay, startWith, switchMap, take } from 'rxjs';
import { formatDate, AsyncPipe } from '@angular/common';

import { InvoicesService } from '../../services/invoices.service';
import { ControlOfficeService } from '../../services/control-office.service';
import { BusinessPartnerService } from '../../services/businesspartner.service';
import { FeatureFlagsService } from '../../services/feature-flags.service';

import {
  QdDialogConfig,
  QdDialogService,
  QdDialogSize,
  QdFilterCategory,
  QdFilterConfigData,
  QdFilterPostBodyCategory,
  QdFilterPostBodyData,
  QdPageConfig,
  QdSectionConfig,
  QdTreeConfig,
  QdTreeData,
  QdTreeDataRow,
  QdPageModule,
  QdSectionModule,
  QdFilterModule,
  QdButtonModule,
  QdTreeModule
} from '@quadrel-enterprise-ui/framework';
import {
  BusinessPartnerUiRestDto,
  CountriesService,
  InvoiceItemDto,
  SearchInvoiceResponseItemDto
} from '../../modules/openapi';
import { serviceBaseURLs } from '../../../environments/environment';
import { formatCurrency } from '../../shared/formatCurrency';
import { BillingType } from '../../models/BillingType';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { ManualInvoiceFormComponent, ManualInvoiceFormData } from './manual-invoice-form/manual-invoice-form.component';
import {
  ExternalInvoiceFormComponent,
  ExternalInvoiceFormData
} from './external-invoice-form/external-invoice-form.component';
import { CorrectionConfirmationDialogComponent } from './correction-confirmation-dialog/correction-confirmation-dialog.component';
import {
  CorrectManualInvoiceDialogComponent,
  CorrectManualInvoiceDialogData,
  CorrectManualInvoiceDialogResult
} from './correct-manual-invoice-dialog/correct-manual-invoice-dialog.component';
import { TranslatePipe } from '@ngx-translate/core';
import { BROWSER_WINDOW } from '../../services/browser-window';

type treeHeaders =
  | 'invoice'
  | 'businessPartner'
  | 'intermediaryBusinessPartner'
  | 'office'
  | 'service'
  | 'date'
  | 'totalCostWithVat'
  | 'status'
  | 'statusEnum'
  | 'correctionStatus'
  | 'correctionStatusEnum'
  | 'document'
  | 'invoiceId'
  | 'invoiceVersion'
  | 'billableKind';

const STATUS_I18N_PREFIX = 'i18n.prezius.billing.invoices.table.status.';
const CORRECTION_STATUS_I18N_PREFIX = 'i18n.prezius.billing.invoices.table.correctionStatus.';
const CORRECTION_IN_PROGRESS_LABEL = `${CORRECTION_STATUS_I18N_PREFIX}IN_PROGRESS`;
const CORRECTION_CORRECTED_LABEL = `${CORRECTION_STATUS_I18N_PREFIX}CORRECTED`;

@Component({
  selector: 'app-invoices',
  templateUrl: './invoices.component.html',
  imports: [QdPageModule, QdSectionModule, QdFilterModule, QdButtonModule, QdTreeModule, AsyncPipe, TranslatePipe]
})
export class InvoicesComponent implements OnInit {
  private readonly invoiceService = inject(InvoicesService);
  private readonly controlOfficeService = inject(ControlOfficeService);
  private readonly businessPartnerService = inject(BusinessPartnerService);
  private readonly authorizationService = inject(QdAuthorizationService);
  private readonly featureFlagsService = inject(FeatureFlagsService);
  private readonly dialogService = inject(QdDialogService);
  private readonly countriesService = inject(CountriesService);
  private readonly browserWindow = inject(BROWSER_WINDOW);

  private businessPartners: BusinessPartnerUiRestDto[] = [];
  private currentFilter: string = '';

  treeData$: Observable<QdTreeData<treeHeaders>>;
  documentLinkMap: Map<string, string> = new Map<string, string>();
  disableExportCsvButton: boolean = true;

  private readonly featureFlags$: Observable<{ [key: string]: boolean }> = this.featureFlagsService
    .getFeatureFlags()
    .pipe(
      catchError((): Observable<{ [key: string]: boolean }> => of({})),
      shareReplay({ bufferSize: 1, refCount: true })
    );

  private readonly correctionFeatureEnabled$: Observable<boolean> = this.featureFlags$.pipe(
    map((flags: { [key: string]: boolean }): boolean => !!flags['DFEA_4475_CORRECTION_OF_BILLINGS'])
  );

  private readonly manualInvoiceFeatureEnabled$: Observable<boolean> = this.featureFlags$.pipe(
    map(
      (flags: { [key: string]: boolean }): boolean =>
        !!flags['DFEA_4475_CORRECTION_OF_BILLINGS'] && !!flags['DFEA_4857_EXTERNAL_INVOICE_AND_PARTIAL_CORRECTION']
    )
  );

  readonly showManualInvoiceButton$: Observable<boolean> = combineLatest([
    this.authorizationService.hasRoleForAllPartners({ resource: 'billing', operation: 'update' }),
    this.correctionFeatureEnabled$
  ]).pipe(map(([hasBillingUpdateRole, featureEnabled]) => hasBillingUpdateRole && featureEnabled));

  readonly pageConfig$: Observable<QdPageConfig> = combineLatest([
    this.showManualInvoiceButton$.pipe(startWith(false as boolean)),
    this.manualInvoiceFeatureEnabled$.pipe(startWith(false as boolean))
  ]).pipe(
    map(([showButton, featureEnabled]: [boolean, boolean]): QdPageConfig => ({
      title: { i18n: 'i18n.prezius.billing.invoices.title' },
      pageType: 'overview',
      customActionsLabel: featureEnabled ? { i18n: 'i18n.prezius.billing.invoices.actions' } : undefined,
      pageTypeConfig: {
        customActions: showButton
          ? [
              {
                label: {
                  i18n: featureEnabled
                    ? 'i18n.prezius.billing.manual_invoice.record'
                    : 'i18n.prezius.billing.manual_invoice.add_button'
                },
                handler: () => this.openManualInvoiceDialog()
              },
              ...(featureEnabled
                ? [
                    {
                      label: { i18n: 'i18n.prezius.billing.external_invoice.record' },
                      handler: () => this.openExternalInvoiceDialog()
                    }
                  ]
                : [])
            ]
          : []
      }
    }))
  );

  get isControlOffice(): boolean {
    return this.controlOfficeService.isControlOffice;
  }
  get isBazgOffice(): boolean {
    return this.controlOfficeService.isBazgOffice;
  }
  get isNeOnlyUser(): boolean {
    return this.controlOfficeService.isNeOnlyUser;
  }
  get isNeOnlyReadUser(): boolean {
    return this.controlOfficeService.isNeOnlyReadUser;
  }
  get isNeOnlyCorrectUser(): boolean {
    return this.controlOfficeService.isNeOnlyCorrectUser;
  }
  get isCdfcOffice(): boolean {
    return this.controlOfficeService.isCdfcOffice;
  }

  sectionConfig: QdSectionConfig = {
    search: {
      uid: 'invoices-search'
    },
    filter: { uid: 'invoices-filter', categories: [] }
  };

  private readonly canCancelInvoices$: Observable<boolean> = this.authorizationService.hasRoleForAllPartners({
    resource: 'billing',
    operation: 'correct'
  });

  readonly treeConfig$: Observable<QdTreeConfig<treeHeaders>> = combineLatest([
    this.correctionFeatureEnabled$,
    this.manualInvoiceFeatureEnabled$,
    this.canCancelInvoices$
  ]).pipe(
    map(([correctionEnabled, manualInvoiceEnabled, canCancel]: [boolean, boolean, boolean]) =>
      this.buildTreeConfig(correctionEnabled, manualInvoiceEnabled, canCancel)
    )
  );

  ngOnInit(): void {
    this.businessPartnerService.businessPartners$.subscribe(businessPartners => {
      this.businessPartners = businessPartners;
    });

    this.setTreeData();
  }

  private getInitialFilterDate(daysInThePast: number = 0): string {
    const date: Date = new Date();
    date.setDate(date.getDate() - daysInThePast);
    date.setUTCHours(0, date.getTimezoneOffset(), 0, 0);
    return date.toISOString();
  }

  get officeFilterItems() {
    if (!this.isControlOffice || (this.isBazgOffice && this.isCdfcOffice)) {
      return this.controlOfficeService.controlOffices$.value.map((office: string) => ({
        item: office,
        i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice.' + office
      }));
    }

    if (this.isBazgOffice) {
      return this.controlOfficeService.controlOffices$.value
        .filter((office: string): boolean => office != 'CDFC')
        .map((office: string) => ({
          item: office,
          i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice.' + office
        }));
    }

    return this.controlOfficeService.controlOffices$.value
      .filter((office: string) => office == 'CDFC')
      .map(office => ({
        item: office,
        i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice.' + office
      }));
  }

  get businessPartnerFilterItems() {
    return this.businessPartners.map(businessPartner => {
      return { item: businessPartner.id, i18n: businessPartner.name };
    });
  }

  readonly filterData$: Observable<QdFilterConfigData> = this.manualInvoiceFeatureEnabled$.pipe(
    map((featureEnabled: boolean): QdFilterConfigData => this.buildFilterData(featureEnabled))
  );

  private buildFilterData(featureEnabled: boolean): QdFilterConfigData {
    const categories: QdFilterCategory[] = [
      {
        type: 'singleSelect',
        category: 'officeName',
        i18n: 'i18n.prezius.billing.invoices.table.filter.controlOffice',
        items: this.officeFilterItems,
        filter: true
      } as QdFilterCategory,
      {
        type: 'singleSelect',
        category: 'billableKind',
        i18n: 'i18n.prezius.billing.invoices.table.filter.service',
        items: [
          { item: 'ORDER', i18n: 'i18n.prezius.billing.invoices.table.filter.service.order' },
          { item: 'APPLICATION', i18n: 'i18n.prezius.billing.invoices.table.filter.service.application' },
          ...(featureEnabled
            ? [{ item: 'MANUAL', i18n: 'i18n.prezius.billing.invoices.table.filter.service.manual' }]
            : [])
        ],
        filter: true
      } as QdFilterCategory,
      {
        type: 'dateRange',
        category: 'creationDate',
        i18n: 'i18n.prezius.billing.invoices.table.filter.date',
        items: this.isControlOffice
          ? [
              {
                item: this.getInitialFilterDate(30),
                active: true
              },
              {
                item: this.getInitialFilterDate(),
                active: true
              }
            ]
          : [{}, {}]
      } as QdFilterCategory,
      this.isControlOffice
        ? ({
            type: 'singleSelect',
            filter: true,
            category: 'businessPartner',
            i18n: 'i18n.prezius.billing.invoices.table.filter.businessPartner',
            items: this.businessPartnerFilterItems
          } as QdFilterCategory)
        : undefined,
      this.isControlOffice
        ? ({
            type: 'singleSelect',
            filter: true,
            category: 'intermediaryBusinessPartner',
            i18n: 'i18n.prezius.billing.invoices.table.filter.intermediaryBusinessPartner',
            items: this.businessPartnerFilterItems
          } as QdFilterCategory)
        : undefined
    ].filter((c: QdFilterCategory): boolean => !!c);

    return {
      outputLegacyQueryStringFormat: false,
      categories: categories,
      emitOutputsInitially: true
    };
  }

  public filter(queryStringOutput: string): void {
    this.currentFilter = queryStringOutput;
    this.invoiceService.setCurrentFilter(queryStringOutput);
    this.invoiceService.fetchInvoices().subscribe();
  }

  public search(searchQueryStringOutput: string): void {
    this.invoiceService.setCurrentFilter(searchQueryStringOutput);
    this.invoiceService.fetchInvoices().subscribe();
  }

  public exportCsv() {
    this.invoiceService.downloadCsv(this.currentFilter);
  }

  public disableButton(filter: QdFilterPostBodyData): void {
    this.disableExportCsvButton = !filter.categories.find(
      (cat: QdFilterPostBodyCategory): boolean => cat.category === 'creationDate'
    )?.items[1];
  }

  public openManualInvoiceDialog(): void {
    this.manualInvoiceFeatureEnabled$.pipe(take(1)).subscribe((featureEnabled: boolean): void => {
      const data: ManualInvoiceFormData = {
        businessPartners: this.businessPartners,
        controlOffices: this.controlOfficeService.controlOffices$.value,
        isNeOnlyUser: this.isNeOnlyUser,
        isControlOfficeEnabled: featureEnabled
      };
      const config: QdDialogConfig = {
        title: {
          i18n: featureEnabled
            ? 'i18n.prezius.billing.manual_invoice.record'
            : 'i18n.prezius.billing.manual_invoice.title'
        },
        dialogSize: QdDialogSize.Default,
        data
      };
      this.dialogService.open(ManualInvoiceFormComponent, config);
    });
  }

  public openExternalInvoiceDialog(): void {
    this.countriesService
      .getCountries()
      .pipe(take(1))
      .subscribe((countries: string[]): void => {
        const data: ExternalInvoiceFormData = {
          countries,
          controlOffices: this.controlOfficeService.controlOffices$.value,
          isNeOnlyUser: this.isNeOnlyUser
        };
        const config: QdDialogConfig = {
          title: { i18n: 'i18n.prezius.billing.external_invoice.record' },
          dialogSize: QdDialogSize.Default,
          data
        };
        this.dialogService.open(ExternalInvoiceFormComponent, config);
      });
  }

  private openCorrectionConfirmationDialog(invoiceId: string): void {
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.invoices.correction_confirmation_dialog.title' },
      dialogSize: QdDialogSize.Small
    };
    this.dialogService
      .open(CorrectionConfirmationDialogComponent, config)
      .closed.pipe(
        take(1),
        switchMap(result => ((result as any)?.confirmed ? this.invoiceService.cancelInvoice(invoiceId) : EMPTY))
      )
      .subscribe(() => {
        this.invoiceService.fetchInvoices().subscribe();
      });
  }

  public openCorrectInvoiceDialog(invoiceId: string): void {
    const data: CorrectManualInvoiceDialogData = {
      invoiceId,
      isNeOnlyUser: this.isNeOnlyCorrectUser
    };
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.manual_invoice.correction.title' },
      dialogSize: QdDialogSize.Default,
      data
    };
    this.dialogService
      .open(CorrectManualInvoiceDialogComponent, config)
      .closed.pipe(take(1))
      .subscribe((result: CorrectManualInvoiceDialogResult | undefined): void => {
        if (result?.success) {
          this.invoiceService.fetchInvoices().subscribe();
        }
      });
  }

  private setTreeData(): void {
    this.treeData$ = combineLatest([this.invoiceService.invoice$, this.correctionFeatureEnabled$]).pipe(
      map(([invoices, featureEnabled]) =>
        invoices.map(invoice => {
          const invoiceDocumentLink: string = this.generateInvoiceDocumentLink(invoice);
          this.documentLinkMap.set(invoice.id, invoiceDocumentLink);
          const serviceLabel = this.getServiceLabel(invoice.billableKind);

          // For APPLICATION invoices, don't show nested rows with billing details links
          const nestedRows =
            invoice.billableKind === 'APPLICATION'
              ? []
              : invoice.items.map(item => {
                  const itemDocumentLink: string = this.generateInvoiceItemDocumentLink(item, invoice, featureEnabled);
                  this.documentLinkMap.set(item.billableId, itemDocumentLink);
                  return {
                    invoice: item.billableBusinessId,
                    totalCostWithVat: formatCurrency(item.totalCostsWithVat),
                    document: item.billableId
                  };
                });

          return {
            invoice: invoice.businessId,
            invoiceId: invoice.id,
            invoiceVersion: invoice.invoiceVersion,
            billableKind: invoice.billableKind,
            businessPartner: invoice.businessPartner,
            intermediaryBusinessPartner: invoice.intermediaryBusinessPartner ? invoice.intermediaryBusinessPartner : '',
            office: invoice.office,
            service: serviceLabel,
            date: formatDate(invoice.creationDate, 'dd.MM.yyyy', 'en'),
            totalCostWithVat: formatCurrency(invoice.totalCostsWithVat),
            status: this.getStatusLabel(invoice.status),
            statusEnum: invoice.status,
            correctionStatus: this.getCorrectionStatusLabel(invoice.correctionStatus),
            correctionStatusEnum: invoice.correctionStatus,
            document: this.generateDisplayedInvoiceDocumentId(invoice),
            nestedRows: nestedRows
          };
        })
      )
    );
  }

  private buildTreeConfig(
    featureEnabled: boolean,
    manualInvoiceFeatureEnabled: boolean,
    canCancelInvoices: boolean
  ): QdTreeConfig<treeHeaders> {
    const columns: QdTreeConfig<treeHeaders>['columns'] = [
      { column: 'invoice', type: 'tree' },
      { column: 'businessPartner', type: 'text' },
      { column: 'intermediaryBusinessPartner', type: 'text' },
      { column: 'office', type: 'text', options: { isTranslated: true } },
      { column: 'service', type: 'text', options: { isTranslated: true } },
      { column: 'date', type: 'text' },
      { column: 'totalCostWithVat', type: 'text' },
      { column: 'status', type: 'text', options: { isTranslated: true } },
      { column: 'correctionStatus', type: 'text', options: { isTranslated: true } },
      {
        column: 'document',
        type: 'link',
        options: { handler: (value: any): void => this.openDocumentLinkInNewTab(value) }
      }
    ];
    return {
      columns: columns.filter(
        col =>
          (featureEnabled || col.column !== 'status') &&
          (manualInvoiceFeatureEnabled || col.column !== 'correctionStatus')
      ),
      i18ns: 'i18n.prezius.billing.invoices.table.header',
      secondaryActions:
        featureEnabled && canCancelInvoices
          ? [
              ...(manualInvoiceFeatureEnabled
                ? [
                    {
                      type: 'edit',
                      isHidden: row => this.isEditActionHidden(row),
                      handler: data => this.openCorrectInvoiceDialog(String(data.rowData.invoiceId))
                    }
                  ]
                : []),
              {
                type: 'cancel',
                isHidden: row => this.isCancelActionHidden(row),
                handler: data => this.openCorrectionConfirmationDialog(String(data.rowData.invoiceId))
              }
            ]
          : undefined
    };
  }

  private isCancelActionHidden(row: QdTreeDataRow<treeHeaders>): boolean {
    const status: SearchInvoiceResponseItemDto.StatusEnum | undefined =
      (row.statusEnum as SearchInvoiceResponseItemDto.StatusEnum | undefined) ??
      (row.status as SearchInvoiceResponseItemDto.StatusEnum | undefined);
    const correctionStatus: SearchInvoiceResponseItemDto.CorrectionStatusEnum | undefined =
      (row.correctionStatusEnum as SearchInvoiceResponseItemDto.CorrectionStatusEnum | undefined) ??
      (row.correctionStatus as SearchInvoiceResponseItemDto.CorrectionStatusEnum | undefined);
    return (
      row.billableKind !== SearchInvoiceResponseItemDto.BillableKindEnum.Manual ||
      status === SearchInvoiceResponseItemDto.StatusEnum.Requested ||
      status === SearchInvoiceResponseItemDto.StatusEnum.Canceled ||
      correctionStatus === SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested ||
      correctionStatus === SearchInvoiceResponseItemDto.CorrectionStatusEnum.Rejected
    );
  }

  private isEditActionHidden(row: QdTreeDataRow<treeHeaders>): boolean {
    const status: SearchInvoiceResponseItemDto.StatusEnum | undefined =
      (row.statusEnum as SearchInvoiceResponseItemDto.StatusEnum | undefined) ??
      (row.status as SearchInvoiceResponseItemDto.StatusEnum | undefined);
    return this.isCancelActionHidden(row) || status === SearchInvoiceResponseItemDto.StatusEnum.Rejected;
  }

  private getServiceLabel(billableKind?: 'APPLICATION' | 'ORDER' | 'MANUAL' | 'REGISTRATION'): string {
    if (billableKind === 'APPLICATION') {
      return 'i18n.prezius.billing.invoices.table.service.application';
    }
    if (billableKind === 'MANUAL') {
      return 'i18n.prezius.billing.invoices.table.service.manual';
    }
    return 'i18n.prezius.billing.invoices.table.service.order';
  }

  private getStatusLabel(status?: SearchInvoiceResponseItemDto.StatusEnum): string {
    const knownStatuses = new Set<SearchInvoiceResponseItemDto.StatusEnum>([
      SearchInvoiceResponseItemDto.StatusEnum.Requested,
      SearchInvoiceResponseItemDto.StatusEnum.Rejected,
      SearchInvoiceResponseItemDto.StatusEnum.SalesOrderCreated,
      SearchInvoiceResponseItemDto.StatusEnum.Paid,
      SearchInvoiceResponseItemDto.StatusEnum.Canceled
    ]);
    if (!status || !knownStatuses.has(status)) return '';
    return `${STATUS_I18N_PREFIX}${status}`;
  }

  private getCorrectionStatusLabel(
    correctionStatus?: SearchInvoiceResponseItemDto.CorrectionStatusEnum
  ): string | undefined {
    if (
      correctionStatus === SearchInvoiceResponseItemDto.CorrectionStatusEnum.Requested ||
      correctionStatus === SearchInvoiceResponseItemDto.CorrectionStatusEnum.Rejected
    ) {
      return CORRECTION_IN_PROGRESS_LABEL;
    }
    if (correctionStatus === SearchInvoiceResponseItemDto.CorrectionStatusEnum.SalesOrderCreated) {
      return CORRECTION_CORRECTED_LABEL;
    }
    return undefined;
  }

  private generateDisplayedInvoiceDocumentId(invoice: SearchInvoiceResponseItemDto): string {
    const invoiceDocumentIdForBazg: string = invoice.invoiceDocumentDeeplink ? invoice.id || '' : '';
    const invoiceDocumentIdForNe: string = invoice.office === 'CDFC' ? invoice.id || '' : '';
    return invoice.office === 'CDFC' ? invoiceDocumentIdForNe : invoiceDocumentIdForBazg;
  }

  private generateInvoiceDocumentLink(invoice: SearchInvoiceResponseItemDto): string {
    // Link to prezius-input for the CDFC office employees (so that they can upload/manage the invoice there).
    // Otherwise, link to Chartera.
    return invoice.office === 'CDFC' && (this.isControlOffice || !invoice.invoiceDocumentDeeplink)
      ? `${serviceBaseURLs.input}views/invoice-inputs?correlation-id=${invoice.id}`
      : invoice.invoiceDocumentDeeplink || '';
  }

  private generateInvoiceItemDocumentLink(
    invoiceItem: InvoiceItemDto,
    invoice: SearchInvoiceResponseItemDto,
    featureEnabled: boolean
  ): string {
    if (invoice.billableKind === 'MANUAL') {
      if (!featureEnabled) {
        return invoiceItem.billingType === BillingType.HALLMARKING_ORDER
          ? `${serviceBaseURLs.billing}views/hallmarking-billings?order-id=${invoiceItem.billableId}`
          : `${serviceBaseURLs.billing}views/analysis-billings?order-id=${invoiceItem.billableId}`;
      }
      return `${serviceBaseURLs.input}views/invoice-inputs?correlation-id=${invoice.id}`;
    }
    return invoiceItem.billingType === BillingType.HALLMARKING_ORDER
      ? `${serviceBaseURLs.billing}views/hallmarking-billings?order-id=${invoiceItem.billableId}`
      : `${serviceBaseURLs.billing}views/analysis-billings?order-id=${invoiceItem.billableId}`;
  }

  openDocumentLinkInNewTab(value: any): void {
    const encodedHref = this.browserWindow.location.href.replaceAll('|', '%7C');
    const backUrl: string = encodeURIComponent(btoa(encodedHref));
    const documentId: string = String(value.selectedValue);
    const documentLink: string | undefined = this.documentLinkMap.get(documentId);
    if (!documentLink) {
      return;
    }
    window.open(`${documentLink}&back=${backUrl}`, '_blank');
  }
}
