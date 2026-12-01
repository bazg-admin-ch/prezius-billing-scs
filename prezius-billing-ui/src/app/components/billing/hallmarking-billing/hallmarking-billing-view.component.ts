import { Component, OnInit, inject } from '@angular/core';
import { combineLatest, filter, map, mergeMap, Observable, switchMap, zip } from 'rxjs';
import { HallmarkingBillingService } from '../../../services/hallmarking-billing.service';
import { formatCurrency } from '../../../shared/formatCurrency';
import { HallmarkingFeesFormComponent } from '../hallmarking-fees-form/hallmarking-fees-form.component';
import {
  QdDialogConfig,
  QdDialogService,
  QdDialogSize,
  QdPageConfig,
  QdPageTabConfig,
  QdPageTabsConfig,
  QdSectionConfig,
  QdTableConfig,
  QdTableDataRow,
  QdPageModule,
  QdSectionModule,
  QdPageTabsComponent,
  QdPageTabComponent,
  QdTableModule
} from '@quadrel-enterprise-ui/framework';
import { GetHallmarkingBillingResponseDto } from '../../../modules/openapi';
import { UntypedFormGroup, ReactiveFormsModule } from '@angular/forms';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { QrScanDialogComponent, QrScanDialogResult } from '../../../qr-scan-dialog/qr-scan-dialog.component';
import { Router } from '@angular/router';
import { TranslateService } from '@ngx-translate/core';
import { AsyncPipe } from '@angular/common';

@Component({
  selector: 'app-billings',
  templateUrl: './hallmarking-billing-view.component.html',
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
export class HallmarkingBillingViewComponent implements OnInit {
  private billingService = inject(HallmarkingBillingService);
  private authorizationService = inject(QdAuthorizationService);
  private dialogService = inject(QdDialogService);
  private translateService = inject(TranslateService);
  private router = inject(Router);

  ngOnInit() {
    this.billingService.billing$.subscribe((billing: GetHallmarkingBillingResponseDto) => {
      this.resolvedBilling = billing;
      this.canModifyFee = this.resolvedBilling.snapshot;
    });
  }

  private recapLabelTranslations$: Observable<any> = this.billingService.billing$.pipe(
    mergeMap((billing: GetHallmarkingBillingResponseDto): Observable<[string]> =>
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
  public resolvedBilling: GetHallmarkingBillingResponseDto = null;
  public hasUpdateRole$ = this.authorizationService.hasRole({
    resource: 'billing',
    operation: 'update'
  });
  public canModifyFee = false;

  public metalsToString(au: boolean, ag: boolean, pd: boolean, pt: boolean) {
    const metalsNames = [];
    if (au) metalsNames.push('Au');
    if (ag) metalsNames.push('Ag');
    if (pd) metalsNames.push('Pd');
    if (pt) metalsNames.push('Pt');
    return metalsNames.join(', ') || '-';
  }

  public positionBillingTableConfig: QdTableConfig<any> = {
    columns: [
      {
        column: 'positionNumber',
        type: 'integer'
      },
      {
        column: 'category',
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
        column: 'fineness',
        type: 'text'
      },
      {
        column: 'hallmarkingMethod',
        type: 'text',
        options: {
          isTranslated: true
        }
      },
      {
        column: 'goodsType',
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
        column: 'batchCount',
        type: 'integer'
      },
      {
        column: 'pieceCount',
        type: 'integer'
      },
      {
        column: 'pricePerPiece',
        type: 'text'
      },
      {
        column: 'price',
        type: 'text'
      }
    ],
    mainColumn: 'category',
    i18ns: 'i18n.prezius.billing.billings.hallmarking_position_table',
    columnMapping: {
      lg: 11,
      xl: 11,
      xxl: 11
    }
  };
  positionBillingTableData = zip(this.billingService.billing$).pipe(
    map(([billing]) => {
      return billing.billingPositions.map(position => ({
        positionNumber: position.positionNumber,
        category: position.category,
        metals: this.metalsToString(position.gold, position.silver, position.palladium, position.platinum),
        batchCount: position.batchCount,
        fineness: position.fineness?.length > 0 ? position.fineness : '-',
        clientReference: position.clientReference?.length > 0 ? position.clientReference : '-',
        pieceCount: position.pieceCount,
        hallmarkingMethod: position.hallmarkingMethod,
        goodsType: position.goodsType,
        pricePerPiece: formatCurrency(position.pricePerPiece),
        price: formatCurrency(position.price)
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
    map((billing: GetHallmarkingBillingResponseDto) => {
      return [
        { label: 'acceptance_fee', price: formatCurrency(billing.acceptanceFee) },
        { label: 'on_site_transfer_fee', price: formatCurrency(billing.onSiteTransferFee.totalPrice) },
        { label: 'transfer_fee', price: formatCurrency(billing.transferFee) },
        { label: 'on_site_control_fee', price: formatCurrency(billing.onSiteControlHallmarkingFee.totalPrice) },
        { label: 'complaint_fee', price: formatCurrency(billing.complaintControlFee.totalPrice) },
        { label: 'packing_fee', price: formatCurrency(billing.packingFee.totalPrice) },
        { label: 'shipping_fee', price: formatCurrency(billing.shippingFee) },
        { label: 'additional_contract_fee', price: formatCurrency(billing.additionalContractFee) }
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

  public openFeesDialog() {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.prezius.billing.form.title'
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false,
      data: {
        preziusFeesUpdateFormData: {
          additionalContractFee: this.resolvedBilling.additionalContractFee,
          complaintControlFeeHours: this.resolvedBilling.complaintControlFee.hours,
          onSiteControlHallmarkingFeeHours: this.resolvedBilling.onSiteControlHallmarkingFee.hours,
          onSiteTransferFeeHours: this.resolvedBilling.onSiteTransferFee.hours,
          packingFeeHours: this.resolvedBilling.packingFee.hours,
          transferFixedPrice: this.resolvedBilling.transferFee > 0
        },
        orderBusinessId: this.resolvedBilling.orderBusinessId
      }
    };
    this.dialogService.open(HallmarkingFeesFormComponent, config);
  }
  tabsConfig: QdPageTabsConfig = {};

  tabConfig: QdPageTabConfig = {
    label: { i18n: 'i18n.prezius.billing.billings.tab_title' }
  };
  pageConfig$: Observable<QdPageConfig> = this.billingService.billing$.pipe(
    filter((b): b is GetHallmarkingBillingResponseDto => !!b),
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

  hallmarkingPositionConfig: QdSectionConfig = {
    title: { i18n: 'i18n.prezius.billing.billings.hallmarking_position_table.title' },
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

  openCostsSummaryDocument() {
    window.open(this.resolvedBilling.costsSummaryDocumentDeeplink, '_blank');
  }

  openQrScanDialog() {
    const config: QdDialogConfig = {
      title: {
        i18n: 'i18n.prezius.billing.qrScanDialog.title'
      },
      dialogSize: QdDialogSize.Default,
      hideCloseHeaderButton: false
    };
    this.dialogService
      .open(QrScanDialogComponent, config)
      .closed.subscribe((dialogResult: QrScanDialogResult | string) => {
        if (!dialogResult || typeof dialogResult === 'string') {
          return;
        }

        if (this.resolvedBilling.orderBusinessId != dialogResult.orderBusinessId) {
          this.router.navigate(['views/billings'], {
            queryParams: {
              'order-id': dialogResult.orderBusinessId,
              'order-business-id': dialogResult.orderBusinessId
            }
          });
        }
      });
  }
}
