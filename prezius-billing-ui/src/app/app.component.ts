import { Component, OnInit, ViewEncapsulation, inject } from '@angular/core';
import { QdAuthConfigFull, QdAuthenticationService, QdClaims, QdConfigService } from '@quadrel-enterprise-ui/auth';
import {
  QdDialogAuthSessionEndService,
  QdShellConfig,
  QdShellNavigationConfig,
  QdShellServiceNavigationEnvironment,
  QdShellModule,
  QdNotificationsModule
} from '@quadrel-enterprise-ui/framework';
import { Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { combineLatestWith, map, Observable, startWith } from 'rxjs';
import { ServiceUrlsResponseDto } from './modules/openapi';
import { BROWSER_WINDOW } from './services/browser-window';
import { ServiceUrlsService } from './services/service-urls.service';
import { AppState } from './shared/store/reducers/app.reducer';
import { featureFlagsSelector } from './shared/store/selectors/feature-flags.selector';
import { AsyncPipe } from '@angular/common';

@Component({
  selector: 'app-root',
  templateUrl: './app.component.html',
  encapsulation: ViewEncapsulation.None,
  imports: [QdShellModule, QdNotificationsModule, AsyncPipe]
})
export class AppComponent implements OnInit {
  private readonly sessionEndService = inject(QdDialogAuthSessionEndService);
  private readonly authenticationService = inject(QdAuthenticationService);
  private readonly configService = inject(QdConfigService);
  private readonly router = inject(Router);
  private readonly serviceUrlsService = inject(ServiceUrlsService);
  private readonly browserWindow = inject(BROWSER_WINDOW);
  private readonly store = inject<Store<AppState>>(Store);

  shellConfig$: Observable<QdShellConfig>;

  private publicLinks: QdShellNavigationConfig[] = [
    {
      i18n: 'i18n.navigation.orders',
      handler: (): void => {
        this.serviceUrlsService
          .getServiceUrls()
          .subscribe(
            ({ preziusOrderServiceBaseUrl }) => (this.browserWindow.location.href = preziusOrderServiceBaseUrl)
          );
      },
      icon: 'cube'
    },
    {
      i18n: 'i18n.navigation.invoices',
      handler: () => {
        this.router.navigate(['invoices']);
      },
      icon: 'fileText',
      isCurrent: true
    }
  ];

  private restrictedLinks: QdShellNavigationConfig[] = [
    {
      i18n: 'i18n.navigation.protocols',
      handler: (): void => {
        this.serviceUrlsService
          .getServiceUrls()
          .subscribe(
            ({ preziusAnalysisServiceBaseUrl }) => (this.browserWindow.location.href = preziusAnalysisServiceBaseUrl)
          );
      },
      icon: 'task'
    },
    {
      i18n: 'i18n.navigation.reporting',
      handler: (): void => {
        this.serviceUrlsService.getServiceUrls().subscribe(({ preziusReportingServiceBaseUrl }) => {
          this.browserWindow.location.href = preziusReportingServiceBaseUrl;
        });
      },
      icon: 'analytics'
    }
  ];

  ngOnInit(): void {
    this.setShellConfig();
    this.authenticationService.registerBeforeSessionLogoutHandler(this.sessionEndService.getLogoutHandler());
  }

  private setShellConfig(): void {
    this.shellConfig$ = this.authenticationService.getClaims().pipe(
      startWith(null),
      combineLatestWith(this.configService.config$, this.store.select(featureFlagsSelector)),
      map(
        ([claims, config, featureFlags]: [
          QdClaims | null,
          QdAuthConfigFull,
          { [key: string]: boolean }
        ]): QdShellConfig => {
          return {
            title: { i18n: 'i18n.application.title' },
            isInternal: false,
            serviceNavigation: {
              languageList: ['de', 'fr', 'it', 'en'],
              isInfoActive: false,
              showLanguages: true,
              showNotifications: true,
              showEportalServices: true,
              showProfile: true,
              pamsEnvironment: config.pamsEnvironment as QdShellServiceNavigationEnvironment,
              pamsAppId: 'APP05778'
            },
            navigation: featureFlags['PREZIUS_3_0']
              ? this.createNavigation(claims?.bproles ?? {}, claims?.userroles ?? [])
              : claims?.userroles?.length
                ? [...this.publicLinks, ...this.restrictedLinks]
                : [...this.publicLinks],
            isFooterSticky: true,
            copyrightInfo: {
              i18n: 'i18n.application.organization.name',
              showYear: true
            }
          };
        }
      )
    );
  }

  private createNavigation(bpRoles: { [bpId: string]: string[] }, userroles: string[]): QdShellNavigationConfig[] {
    const isGP = Object.keys(bpRoles).length > 0;
    const isEMK = userroles.length > 0;
    const allRoles = [...userroles, ...Object.values(bpRoles).flat()];
    const hasRole = (role: string): boolean => allRoles.some(r => r.includes(role));

    const entries: Array<[boolean, QdShellNavigationConfig]> = [
      [
        true,
        {
          i18n: 'i18n.navigation.preziusInfo',
          icon: 'circleInfo',
          handler: this.serviceUrlHandler('preziusRegisterServiceBaseUrl')
        }
      ],
      [
        hasRole('marklicence-application') || hasRole('agreement-application') || hasRole('application'),
        {
          i18n: 'i18n.navigation.application',
          icon: 'licenseDraft',
          handler: this.serviceUrlHandler('preziusApplicationServiceBaseUrl')
        }
      ],
      [
        isEMK && hasRole('bpmatching'),
        {
          i18n: 'i18n.navigation.matchmaking',
          icon: 'circleArrow',
          handler: this.serviceUrlHandler('preziusMatchmakingServiceBaseUrl')
        }
      ],
      [
        (isGP || isEMK) && hasRole('billing'),
        {
          i18n: 'i18n.navigation.invoices',
          icon: 'fileText',
          handler: (): void => {
            this.router.navigate(['invoices']);
          },
          isCurrent: true
        }
      ],
      [
        isEMK && hasRole('reporting'),
        {
          i18n: 'i18n.navigation.reporting',
          icon: 'analytics',
          handler: this.serviceUrlHandler('preziusReportingServiceBaseUrl')
        }
      ],
      [
        (isGP || isEMK) && hasRole('order'),
        { i18n: 'i18n.navigation.orders', icon: 'cube', handler: this.serviceUrlHandler('preziusOrderServiceBaseUrl') }
      ],
      [
        isEMK && hasRole('analysis'),
        {
          i18n: 'i18n.navigation.protocols',
          icon: 'task',
          handler: this.serviceUrlHandler('preziusAnalysisServiceBaseUrl')
        }
      ],
      [
        hasRole('auditcase'),
        {
          i18n: 'i18n.navigation.audit',
          icon: 'eye',
          handler: this.serviceUrlHandler('preziusAuditServiceBaseUrl')
        }
      ]
    ];

    return entries
      .filter(([visible]: [boolean, QdShellNavigationConfig]) => visible)
      .map(([, item]: [boolean, QdShellNavigationConfig]) => item);
  }

  private serviceUrlHandler(urlKey: keyof ServiceUrlsResponseDto): () => void {
    return (): void => {
      this.serviceUrlsService.getServiceUrls().subscribe((urls: ServiceUrlsResponseDto) => {
        this.browserWindow.location.href = urls[urlKey];
      });
    };
  }
}
