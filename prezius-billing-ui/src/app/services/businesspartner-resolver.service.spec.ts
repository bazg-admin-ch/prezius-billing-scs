import { TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { BusinessPartnerResolverService } from './businesspartner-resolver.service';
import { BusinessPartnerService } from './businesspartner.service';
import { BusinessPartnerUiRestDto } from '../modules/openapi';

describe('BusinessPartnerResolverService', () => {
  let resolver: BusinessPartnerResolverService;
  let mockBusinessPartnerService: jest.Mocked<Partial<BusinessPartnerService>>;

  const mockBusinessPartners: BusinessPartnerUiRestDto[] = [
    { id: '123', name: 'Partner 1' } as BusinessPartnerUiRestDto,
    { id: '456', name: 'Partner 2' } as BusinessPartnerUiRestDto
  ];

  beforeEach(() => {
    mockBusinessPartnerService = {
      fetchBusinessPartners: jest.fn().mockReturnValue(of(mockBusinessPartners))
    };

    TestBed.configureTestingModule({
      providers: [
        BusinessPartnerResolverService,
        { provide: BusinessPartnerService, useValue: mockBusinessPartnerService }
      ]
    });

    resolver = TestBed.inject(BusinessPartnerResolverService);
  });

  it('should be created', () => {
    expect(resolver).toBeTruthy();
  });

  it('should resolve business partners', done => {
    resolver.resolve().subscribe(result => {
      expect(result).toEqual(mockBusinessPartners);
      expect(mockBusinessPartnerService.fetchBusinessPartners).toHaveBeenCalled();
      done();
    });
  });
});
