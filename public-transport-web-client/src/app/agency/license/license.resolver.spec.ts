import {TestBed} from '@angular/core/testing';
import {ActivatedRouteSnapshot, RouterStateSnapshot} from '@angular/router';
import {firstValueFrom, Observable, of} from 'rxjs';
import {AgencyLicenseResponse, LicensePlansResponse, LicenseService} from '../../generated/public-transport-api';
import {LoginService} from '../../auth/login.service';
import {activeLicensePlansResolver, agencyLicenseResolver} from './license.resolver';

describe('activeLicensePlansResolver', () => {
    it('loads the active license plans', async () => {
        const response: LicensePlansResponse = {plans: [{licenseName: 'Starter Plan'}]};
        const getActiveLicensePlans = jasmine.createSpy('getActiveLicensePlans').and.returnValue(of(response));

        TestBed.configureTestingModule({
            providers: [{provide: LicenseService, useValue: {getActiveLicensePlans}}]
        });

        const resolved = TestBed.runInInjectionContext(() =>
            activeLicensePlansResolver({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
        ) as Observable<LicensePlansResponse>;

        await expectAsync(firstValueFrom(resolved)).toBeResolvedTo(response);
        expect(getActiveLicensePlans).toHaveBeenCalled();
    });

    it('loads the license assigned to the agency', async () => {
        const response: AgencyLicenseResponse = {license: {planName: 'Starter Plan'}};
        const getAgencyLicense = jasmine.createSpy('getAgencyLicense').and.returnValue(of(response));

        TestBed.configureTestingModule({
            providers: [
                {provide: LicenseService, useValue: {getAgencyLicense}},
                {provide: LoginService, useValue: {getInstance: () => 'NEXTSTOP'}}
            ]
        });

        const resolved = TestBed.runInInjectionContext(() =>
            agencyLicenseResolver({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)
        ) as Observable<AgencyLicenseResponse>;

        await expectAsync(firstValueFrom(resolved)).toBeResolvedTo(response);
        expect(getAgencyLicense).toHaveBeenCalledWith('NEXTSTOP');
    });
});
