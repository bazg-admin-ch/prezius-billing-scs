import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideMockStore } from '@ngrx/store/testing';
import { StoreModule } from '@ngrx/store';
import { QD_FILE_MANAGER_TOKEN } from '@quadrel-enterprise-ui/framework';
import { HttpClientModule } from '@angular/common/http';
import { AnalysisBillingService } from '../../../services/analysis-billing.service';
import { QdAuthorizationService } from '@quadrel-enterprise-ui/auth';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule, TranslatePipe } from '@ngx-translate/core';
import { mockAnalysisBillingService, mockAuthorizationService } from '../../../test/service-mocks';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { of, Subject } from 'rxjs';
import { DialogRef } from '@angular/cdk/dialog';
import { AnalysisPositionFeesFormComponent } from './analysis-position-fees-form.component';

describe('AnalysisSeriesDetailComponent', (): void => {
  let component: AnalysisPositionFeesFormComponent;
  let fixture: ComponentFixture<AnalysisPositionFeesFormComponent>;
  let analysisBillingService: AnalysisBillingService;
  let dialogRef: DialogRef<{ orderId: string; positionId: string }>;
  const initialOrderId = '615a157f-7a97-494a-8c82-0edd2a53178a';
  const initialPositionId = '3040381f-66ff-4736-9073-e8489c8cef3b';
  const initialOverridePrice = 456;

  beforeEach(async (): Promise<void> => {
    const mockDialogRef: Partial<DialogRef<string>> = {
      closed: of('some-result'),
      keydownEvents: new Subject<KeyboardEvent>(),
      config: {
        data: {
          orderId: initialOrderId,
          positionId: initialPositionId,
          overridePrice: initialOverridePrice
        }
      }
    };
    await TestBed.configureTestingModule({
      imports: [
        AnalysisPositionFeesFormComponent,
        HttpClientModule,
        StoreModule.forRoot({}),
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: QdAuthorizationService, useValue: mockAuthorizationService },
        { provide: DialogRef, useValue: mockDialogRef },
        { provide: AnalysisBillingService, useValue: mockAnalysisBillingService },
        TranslatePipe,
        provideMockStore({ initialState: { qdUiTable: {}, qdUiFilter: {}, qdUiSearch: {} } }),
        { provide: QD_FILE_MANAGER_TOKEN, useValue: {} }
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();
    analysisBillingService = TestBed.inject(AnalysisBillingService);
    dialogRef = TestBed.inject(DialogRef);
  });

  beforeEach((): void => {
    fixture = TestBed.createComponent(AnalysisPositionFeesFormComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  describe('ngOnInit', (): void => {
    it('when overridePrice has value, then initialize data', (): void => {
      expect(component.orderId).toBe(initialOrderId);
      expect(component.positionId).toBe(initialPositionId);
      expect(component.overridePrice).toBe(initialOverridePrice);
      expect(component.form.value.overridePrice).toBe(initialOverridePrice);
    });

    it('when overridePrice has value, then initialize data', (): void => {
      dialogRef.config.data.overridePrice = undefined;
      component.ngOnInit();

      expect(component.orderId).toBe(initialOrderId);
      expect(component.positionId).toBe(initialPositionId);
      expect(component.overridePrice).toBeUndefined();
      expect(component.form.value.overridePrice).toBeNull();
    });
  });

  describe('submitForm', (): void => {
    it('when overridePrice is set, then call updatePositionFees', (): void => {
      const a = parseFloat(component.form.get('overridePrice')?.value);
      analysisBillingService.updatePositionFees = jest.fn().mockReturnValue(of({}));
      dialogRef.close = jest.fn();

      component.submitForm();

      expect(analysisBillingService.updatePositionFees).toHaveBeenCalledWith(initialPositionId, initialOverridePrice);
      expect(dialogRef.close).toHaveBeenCalled();
    });
  });
});
