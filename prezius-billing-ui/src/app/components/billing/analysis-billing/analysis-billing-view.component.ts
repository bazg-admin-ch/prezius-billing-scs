import { Component, OnInit, inject } from '@angular/core';
import { combineLatest, filter, map, mergeMap, Observable, shareReplay, switchMap, take, zip } from 'rxjs';
import { formatCurrency } from '../../../shared/formatCurrency';
import {
  QdDialogConfig,
  QdDialogService,
  QdDialogSize,
  QdPageConfig,
  QdPageTabConfig,
  QdSectionConfig,
  QdTableDataRow,
  QdPageTabsConfig,
  QdTableConfig,
  QdPageModule,
  QdSectionModule,
  QdPageTabsComponent,
  QdPageTabComponent,
  QdTableModule
} from '@quadrel-enterprise-ui/framework';
import { UntypedFormGroup, ReactiveFormsModule } from '@angular/forms';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { QrScanDialogComponent, QrScanDialogResult } from '../../../qr-scan-dialog/qr-scan-dialog.component';
import { Router } from '@angular/router';
import { TranslateService } from '@ngx-translate/core';
import { AnalysisBillingService } from '../../../services/analysis-billing.service';
import { GetAnalysisBillingResponseDto } from '../../../modules/openapi';
import { AnalysisFeesFormComponent } from '../analysis-fees-form/analysis-fees-form.component';
import { AnalysisPositionFeesFormComponent } from '../analysis-position-fees-form/analysis-position-fees-form.component';
import { AsyncPipe } from '@angular/common';

@Component({
  selector: 'app-analysis-billings',
  templateUrl: './analysis-billing-view.component.html',
  imports: [
    QdPageModule,
    QdSectionModule,
    QdPageTabsComponent,
    QdPageTabComponent,
    ReactiveFormsModule,
    QdTableModule,
    AsyncPipe
  ]
})
export class AnalysisBillingViewComponent implements OnInit {
  private readonly billingService = inject(AnalysisBillingService);
  private readonly authorizationService = inject(QdAuthorizationService);
  private readonly dialogService = inject(QdDialogService);
  private readonly translateService = inject(TranslateService);
  private readonly router = inject(Router);

  billing$ = this.billingService.billing$.pipe(
    filter((b): b is GetAnalysisBillingResponseDto => !!b),
    shareReplay({ bufferSize: 1, refCount: true })
  );
  analysisBilling$: Observable<GetAnalysisBillingResponseDto>;
  snapshot: boolean = false;

  ngOnInit() {
    this.analysisBilling$ = this.billingService.billing$;
    this.analysisBilling$.subscribe((billing: GetAnalysisBillingResponseDto) => {
      this.snapshot = billing.snapshot;
    });
  }

  private recapLabelTranslations$: Observable<any> = this.billingService.billing$.pipe(
    mergeMap((billing: GetAnalysisBillingResponseDto): Observable<[string]> =>
      this.translateService.stream(
        [
          'i18n.prezius.billing.billings.recap_table.label.totalNoVat',
          'i18n.prezius.billing.billings.recap_table.label.vatAmount',
          'i18n.prezius.billing.billings.recap_table.label.vatSubjectAmount',
          'i18n.prezius.billing.billings.recap_table.label.totalWithVat'
        ],
        {
          vatPercent: billing.vat.vatPercent
        }
      )
    )
  );

  public formGroup = new UntypedFormGroup({});
  public hasUpdateRole$ = this.authorizationService.hasRole({
    resource: 'billing',
    operation: 'update'
  });

  public metalsToString(metals: GetAnalysisBillingResponseDto.MetalsEnum[]): string {
    const metalAbbreviations: Record<string, string> = {
      GOLD: 'Au',
      SILVER: 'Ag',
      PLATINUM: 'Pt',
      PALLADIUM: 'Pd'
    };
    return metals.map(metal => metalAbbreviations[metal] || metal).join(', ') || '-';
  }

  public positionBillingTableConfig: QdTableConfig<any> = {
    columns: [
      {
        column: 'positionNumber',
        type: 'integer'
      },
      {
        column: 'analysisType',
        type: 'text',
        options: {
          isTranslated: true
        }
      },
      {
        column: 'metals',
        type: 'text'
      },
      {
        column: 'analysisOption',
        type: 'text',
        options: {
          isTranslated: true
        }
      },
      {
        column: 'clientReference',
        type: 'text'
      },
      {
        column: 'description',
        type: 'text'
      },
      {
        column: 'price',
        type: 'text'
      }
    ],
    secondaryActions: [
      {
        type: 'edit',
        isDisabled: () => !this.snapshot,
        handler: data => this.openEditAnalysisPositionFeeDialog(data.rowData)
      }
    ],
    mainColumn: 'analysisType',
    i18ns: 'i18n.prezius.billing.billings.analysis_position_table',
    columnMapping: {
      lg: 11,
      xl: 11,
      xxl: 11
    }
  };
  positionBillingTableData$: Observable<any> = zip(this.billingService.billing$).pipe(
    map(([billing]) => {
      return billing.billingPositions.map(position => ({
        positionId: position.positionId,
        positionNumber: position.positionNumber,
        analysisType: billing.analysisType,
        metals: this.metalsToString(billing.metals),
        analysisOption: billing.analysisOption,
        clientReference: billing.clientReference?.length > 0 ? billing.clientReference : '-',
        description: position.description,
        price: formatCurrency(position.price),
        overridePrice: position.overridePrice
      }));
    })
  );

  public additionalFeesTableConfig: QdTableConfig<string> = {
    columns: [
      {
        column: 'label',
        type: 'text',
        options: {
          isTranslated: true
        }
      },
      {
        column: 'price',
        type: 'text'
      }
    ],
    i18ns: 'i18n.prezius.billing.billings.additional_fees_table'
  };

  additionalFeesTableData$: Observable<QdTableDataRow<string>[]> = this.billingService.billing$.pipe(
    map((billing: GetAnalysisBillingResponseDto) => {
      return [
        { label: 'packing_fee', price: formatCurrency(billing.packingFee.totalPrice) },
        { label: 'shipping_fee', price: formatCurrency(billing.shippingFee) }
      ];
    })
  );

  public summaryTableConfig: QdTableConfig<string> = {
    columns: [
      {
        column: 'label',
        type: 'text'
      },
      {
        column: 'price',
        type: 'text'
      }
    ],
    i18ns: 'i18n.prezius.billing.billings.recap_table'
  };

  tabsConfig: QdPageTabsConfig = {};

  tabConfig: QdPageTabConfig = {
    label: { i18n: 'i18n.prezius.billing.billings.tab_title' }
  };
  pageConfig$: Observable<QdPageConfig> = this.billingService.billing$.pipe(
    filter((b): b is GetAnalysisBillingResponseDto => !!b),
    switchMap(billing =>
      this.translateService
        .stream('i18n.prezius.billing.billings.demand', { orderBusinessId: billing.orderBusinessId })
        .pipe(
          map((title): QdPageConfig => ({
            title: { i18n: title },
            pageType: 'custom'
          }))
        )
    )
  );
  analysisPositionConfig: QdSectionConfig = {
    title: { i18n: 'i18n.prezius.billing.billings.analysis_position_table.title' },
    actions: [
      {
        type: 'qrScan',
        label: { i18n: '' },
        icon: 'barcodeScan',
        handler: () => this.openQrScanDialog()
      }
    ]
  };

  additionalFeesConfig$: Observable<QdSectionConfig> = combineLatest([
    this.hasUpdateRole$,
    this.billingService.billing$
  ]).pipe(
    map(([hasRole, billing]) => ({
      title: { i18n: 'i18n.prezius.billing.billings.additional_fees_table.title' },
      actions:
        hasRole && !!billing?.snapshot
          ? [
              {
                type: 'edit',
                label: { i18n: 'i18n.prezius.billing.action.edit' },
                handler: () => this.openFeesDialog()
              }
            ]
          : []
    }))
  );

  billingsRecapConfig$: Observable<QdSectionConfig> = this.billingService.billing$.pipe(
    map(billing => ({
      title: { i18n: 'i18n.prezius.billing.billings.recap_table.title' },
      actions: billing?.costsSummaryDocumentDeeplink
        ? [
            {
              label: { i18n: '' },
              icon: 'file',
              handler: () => this.openCostsSummaryDocument()
            }
          ]
        : []
    }))
  );

  summaryTableData$: Observable<QdTableDataRow<string>[]> = combineLatest([
    this.billingService.billing$,
    this.recapLabelTranslations$
  ]).pipe(
    map(([billing, translations]) => {
      return [
        {
          label: translations['i18n.prezius.billing.billings.recap_table.label.totalNoVat'],
          price: formatCurrency(billing.totalCostNoVat)
        },
        {
          label: translations['i18n.prezius.billing.billings.recap_table.label.vatSubjectAmount'],
          price: formatCurrency(billing.vat.vatSubjectAmount)
        },
        {
          label: translations['i18n.prezius.billing.billings.recap_table.label.vatAmount'],
          price: formatCurrency(billing.vat.vatAmount)
        },
        {
          label: translations['i18n.prezius.billing.billings.recap_table.label.totalWithVat'],
          price: formatCurrency(billing.totalCostWithVat)
        }
      ];
    })
  );

  openFeesDialog() {
    this.billing$.pipe(take(1)).subscribe(billing => {
      const config: QdDialogConfig = {
        title: { i18n: 'i18n.prezius.billing.form.title' },
        dialogSize: QdDialogSize.Default,
        hideCloseHeaderButton: false,
        data: {
          updateFormData: { packingFeeHours: billing.packingFee.hours },
          orderId: billing.orderId
        }
      };
      this.dialogService.open(AnalysisFeesFormComponent, config);
    });
  }

  openCostsSummaryDocument() {
    this.billing$.pipe(take(1)).subscribe(billing => {
      if (billing.costsSummaryDocumentDeeplink) {
        window.open(billing.costsSummaryDocumentDeeplink, '_blank');
      }
    });
  }

  openQrScanDialog() {
    const config: QdDialogConfig = {
      title: { i18n: 'i18n.prezius.billing.qrScanDialog.title' },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false
    };

    this.dialogService.open(QrScanDialogComponent, config).closed.subscribe((res: QrScanDialogResult | string) => {
      if (!res || typeof res === 'string') return;

      this.billing$.pipe(take(1)).subscribe(billing => {
        if (billing.orderBusinessId !== res.orderBusinessId) {
          this.router.navigate(['views/analysis-billings'], {
            queryParams: { 'order-business-id': res.orderBusinessId }
          });
        }
      });
    });
  }

  public openEditAnalysisPositionFeeDialog(rowData: any): void {
    console.log(rowData);
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.prezius.billing.position-fee-form.title'
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false,
      data: {
        positionId: rowData.positionId,
        overridePrice: rowData.overridePrice
      }
    };

    this.dialogService.open(AnalysisPositionFeesFormComponent, config);
  }
}
