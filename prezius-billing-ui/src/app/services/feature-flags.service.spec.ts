import { TestBed } from '@angular/core/testing';
import { HttpClientTestingModule, HttpTestingController } from '@angular/common/http/testing';
import { FeatureFlagsService } from './feature-flags.service';
import { BASE_PATH, EndpointsForFeaturesService } from '../modules/openapi';
import { backendServiceEndpointWithoutTrailingSlash } from '../../environments/environment';

describe('FeatureFlagsService', () => {
  let service: FeatureFlagsService;
  let httpTestingController: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [HttpClientTestingModule],
      providers: [
        FeatureFlagsService,
        EndpointsForFeaturesService,
        { provide: BASE_PATH, useValue: backendServiceEndpointWithoutTrailingSlash }
      ]
    });
    service = TestBed.inject(FeatureFlagsService);
    httpTestingController = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpTestingController.verify();
  });

  it('should be created', () => {
    expect(service).toBeTruthy();
  });

  it('should fetch feature flags successfully', done => {
    const mockFlags = {
      FEATURE_A: true,
      FEATURE_B: false,
      FEATURE_C: true
    };

    service.getFeatureFlags().subscribe(flags => {
      expect(flags).toEqual(mockFlags);
      expect(flags.FEATURE_A).toBe(true);
      expect(flags.FEATURE_B).toBe(false);
      expect(flags.FEATURE_C).toBe(true);
      done();
    });

    const req = httpTestingController.expectOne(`${backendServiceEndpointWithoutTrailingSlash}/api/ui/features`);
    expect(req.request.method).toBe('GET');
    req.flush(mockFlags);
  });

  it('should handle empty feature flags response', done => {
    const mockFlags = {};

    service.getFeatureFlags().subscribe(flags => {
      expect(flags).toEqual(mockFlags);
      expect(Object.keys(flags).length).toBe(0);
      done();
    });

    const req = httpTestingController.expectOne(`${backendServiceEndpointWithoutTrailingSlash}/api/ui/features`);
    req.flush(mockFlags);
  });
});
