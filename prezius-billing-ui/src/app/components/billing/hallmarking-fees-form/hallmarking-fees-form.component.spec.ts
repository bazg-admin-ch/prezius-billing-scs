import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA } from '@angular/core';
import { TranslateNoOpLoader, TranslateLoader, TranslateModule } from '@ngx-translate/core';
import { HallmarkingFeesFormComponent } from './hallmarking-fees-form.component';
import { HallmarkingBillingService } from '../../../services/hallmarking-billing.service';
import { DialogRef } from '@angular/cdk/dialog';
import { QdFormBuilder } from '@quadrel-enterprise-ui/framework';
import { of } from 'rxjs';
import { HallmarkingFeeUpdateRequestDto } from '../../../modules/openapi';

describe('HallmarkingFeesFormComponent', () => {
  let component: HallmarkingFeesFormComponent;
  let fixture: ComponentFixture<HallmarkingFeesFormComponent>;
  let mockBillingService: jest.Mocked<Partial<HallmarkingBillingService>>;
  let mockDialogRef: jest.Mocked<Partial<DialogRef<any>>>;

  const mockFees: HallmarkingFeeUpdateRequestDto = {
    onSiteControlHallmarkingFeeHours: 3.0,
    onSiteTransferFeeHours: 2.0,
    transferFixedPrice: false,
    packingFeeHours: 1.5,
    additionalContractFee: 5.0
  };

  const orderId = 'd0a38069-1e17-4429-b751-77ee66fc06ab';

  beforeEach(async () => {
    mockBillingService = {
      updateBilling: jest.fn().mockReturnValue(of(undefined)),
      fetchBillingByOrderId: jest.fn().mockReturnValue(of({}))
    };

    mockDialogRef = {
      close: jest.fn(),
      config: {
        data: {
          preziusFeesUpdateFormData: mockFees,
          orderId: orderId
        }
      }
    };

    await TestBed.configureTestingModule({
      imports: [
        HallmarkingFeesFormComponent,
        TranslateModule.forRoot({
          loader: { provide: TranslateLoader, useClass: TranslateNoOpLoader }
        })
      ],
      providers: [
        { provide: HallmarkingBillingService, useValue: mockBillingService },
        { provide: DialogRef, useValue: mockDialogRef },
        QdFormBuilder
      ],
      schemas: [CUSTOM_ELEMENTS_SCHEMA, NO_ERRORS_SCHEMA]
    }).compileComponents();

    fixture = TestBed.createComponent(HallmarkingFeesFormComponent);
    component = fixture.componentInstance;
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('should initialize form with dialog data', () => {
    component.ngOnInit();

    expect(component.form).toBeDefined();
    expect(component.form.get('onSiteControlHallmarkingFee')?.value).toBe(3.0);
    expect(component.form.get('onSiteTransferFee')?.value).toBe(2.0);
    expect(component.form.get('packingFee')?.value).toBe(1.5);
    expect(component.form.get('additionalContractFee')?.value).toBe(5.0);
    expect(component.form.get('transferFee')?.value).toEqual([]);
  });

  it('should initialize form with transferFee activated when true', () => {
    mockDialogRef.config.data.preziusFeesUpdateFormData.transferFixedPrice = true;
    component.ngOnInit();

    expect(component.form.get('transferFee')?.value).toEqual(['activated']);
  });

  it('should submit form and update billing', () => {
    component.ngOnInit();
    component.form.get('onSiteControlHallmarkingFee')?.setValue(4.5);
    component.form.get('transferFee')?.setValue(['activated']);

    component.submitForm();

    expect(mockBillingService.updateBilling).toHaveBeenCalledWith({
      onSiteControlHallmarkingFeeHours: 4.5,
      onSiteTransferFeeHours: 2.0,
      transferFixedPrice: true,
      packingFeeHours: 1.5,
      additionalContractFee: 5.0
    });
    expect(mockBillingService.fetchBillingByOrderId).toHaveBeenCalled();
    expect(mockDialogRef.close).toHaveBeenCalled();
  });

  it('should close dialog', () => {
    component.closeDialog();
    expect(mockDialogRef.close).toHaveBeenCalled();
  });
});
