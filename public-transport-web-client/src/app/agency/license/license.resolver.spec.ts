import {TestBed} from '@angular/core/testing';
import {ActivatedRouteSnapshot, RouterStateSnapshot} from '@angular/router';
import {firstValueFrom, Observable, of} from 'rxjs';
import {LicensePlansResponse, LicenseService} from '../../generated/public-transport-api';
import {activeLicensePlansResolver} from './license.resolver';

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
});
