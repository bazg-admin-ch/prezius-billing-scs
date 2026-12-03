import { InjectionToken } from '@angular/core';

export interface BrowserWindow {
  readonly location: {
    href: string;
  };
}

export const BROWSER_WINDOW = new InjectionToken<BrowserWindow>('BROWSER_WINDOW', {
  providedIn: 'root',
  factory: (): BrowserWindow => window
});
