import { Routes } from '@angular/router';
import { QdApplicationRoleFilter, QdAuthorizationGuard } from '@quadrel-enterprise-ui/auth';
import { HallmarkingBillingViewComponent } from '../../components/billing/hallmarking-billing/hallmarking-billing-view.component';
import { HallmarkingBillingResolverService } from '../../services/hallmarking-billing-resolver.service';
import { OrdersRedirectGuard } from '../../orders-redirect-guard';
import { InvoicesComponent } from '../../components/invoices/invoices.component';
import { ControlOfficesResolverService } from '../../services/control-offices-resolver.service';
import { BusinessPartnerResolverService } from '../../services/businesspartner-resolver.service';
import { NoAccessComponent } from '../../no-access/no-access.component';
import { AnalysisBillingViewComponent } from '../../components/billing/analysis-billing/analysis-billing-view.component';
import { AnalysisBillingResolverService } from '../../services/analysis-billing-resolver.service';
import { LayoutComponent } from '../../components/layout/layout.component';

export const routes: Routes = [
  {
    path: '',
    redirectTo: 'views/invoices',
    pathMatch: 'full'
  },
  {
    path: 'orders',
    canActivate: [OrdersRedirectGuard],
    component: OrdersRedirectGuard
  },
  {
    path: 'views',
    component: LayoutComponent,
    canActivate: [QdAuthorizationGuard],
    data: {
      roleFilter: [QdApplicationRoleFilter.hasRole({ system: 'prezius', resource: 'billing', operation: 'read' })]
    },
    children: [
      {
        path: 'billings',
        component: HallmarkingBillingViewComponent,
        resolve: {
          billings: HallmarkingBillingResolverService
        },
        canLoad: [QdAuthorizationGuard],
        runGuardsAndResolvers: 'always',
        data: {
          name: 'billings',
          description: '',
          isInternal: false,
          pageLevel: 'detail',
          previousHref: 'orders'
        }
      },
      {
        path: 'hallmarking-billings',
        component: HallmarkingBillingViewComponent,
        resolve: {
          billings: HallmarkingBillingResolverService
        },
        canLoad: [QdAuthorizationGuard],
        runGuardsAndResolvers: 'always',
        data: {
          name: 'billings',
          description: '',
          isInternal: false,
          pageLevel: 'detail',
          previousHref: 'orders'
        }
      },
      {
        path: 'analysis-billings',
        component: AnalysisBillingViewComponent,
        resolve: {
          billings: AnalysisBillingResolverService
        },
        canLoad: [QdAuthorizationGuard],
        runGuardsAndResolvers: 'always',
        data: {
          name: 'billings',
          description: '',
          isInternal: false,
          pageLevel: 'detail',
          previousHref: 'orders'
        }
      },
      {
        path: 'invoices',
        component: InvoicesComponent,
        resolve: {
          businessPartners: BusinessPartnerResolverService,
          offices: ControlOfficesResolverService
        },
        canLoad: [QdAuthorizationGuard],
        runGuardsAndResolvers: 'always',
        data: {
          name: 'invoices',
          isHome: true,
          description: '',
          isInternal: false,
          pageLevel: 'detail',
          previousHref: 'orders'
        }
      }
    ]
  },
  {
    path: 'Forbidden',
    component: NoAccessComponent
  },
  {
    path: '**',
    redirectTo: 'views/billings'
  }
];
