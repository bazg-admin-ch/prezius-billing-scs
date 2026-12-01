import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { AnalysisFeesFormComponent } from './analysis-fees-form.component';
import { AnalysisBillingService } from '../../../services/analysis-billing.service';
import { DialogRef } from '@angular/cdk/dialog';
import { QdFormBuilder } from '@quadrel-enterprise-ui/framework';
import { of } from 'rxjs';
import { UpdateAnalysisFeeRequestBodyUiRestDto } from '../../../modules/openapi';

describe('AnalysisFeesFormComponent', () => {
  let component: AnalysisFeesFormComponent;
  let fixture: ComponentFixture<AnalysisFeesFormComponent>;
  let mockBillingService: jest.Mocked<Partial<AnalysisBillingService>>;
  let mockDialogRef: jest.Mocked<Partial<DialogRef<any>>>;

  const mockFees: UpdateAnalysisFeeRequestBodyUiRestDto = {
    packingFeeHours: 3.0
  };

  const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';

  beforeEach(async () => {
    mockBillingService = {
      updateFees: jest.fn().mockReturnValue(of({})),
      fetchBillingByOrderId: jest.fn().mockReturnValue(of({}))
    };

    mockDialogRef = {
      close: jest.fn(),
      config: {
        data: {
          updateFormData: mockFees,
          orderId: orderId
        }
      }
    };

    await TestBed.configureTestingModule({
      imports: [
        AnalysisFeesFormComponent,
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: AnalysisBillingService, useValue: mockBillingService },
        { provide: DialogRef, useValue: mockDialogRef },
        QdFormBuilder
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();

    fixture = TestBed.createComponent(AnalysisFeesFormComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize form with dialog data', () => {
    component.ngOnInit();

    expect(component.form).toBeDefined();
    expect(component.form.get('packingFee')?.value).toBe(3.0);
  });

  it('should submit form and update billing', () => {
    component.ngOnInit();
    component.form.get('packingFee')?.setValue(4.5);

    component.submitForm();

    expect(mockBillingService.updateFees).toHaveBeenCalledWith(orderId, { packingFeeHours: 4.5 });
    expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
    expect(mockDialogRef.close).toHaveBeenCalled();
  });

  it('should close dialog', () => {
    component.closeDialog();
    expect(mockDialogRef.close).toHaveBeenCalled();
  });
});
