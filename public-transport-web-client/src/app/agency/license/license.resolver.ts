import {ResolveFn} from '@angular/router';
import {inject} from '@angular/core';
import {Observable} from 'rxjs';
import {AgencyLicenseResponse, LicensePlansResponse, LicenseService} from '../../generated/public-transport-api';
import {LoginService} from '../../auth/login.service';

export const activeLicensePlansResolver: ResolveFn<LicensePlansResponse> = (): Observable<LicensePlansResponse> => {
    return inject(LicenseService).getActiveLicensePlans();
};

export const agencyLicenseResolver: ResolveFn<AgencyLicenseResponse> = (): Observable<AgencyLicenseResponse> => {
    const licenseService = inject(LicenseService);
    const loginService = inject(LoginService);
    return licenseService.getAgencyLicense(loginService.getInstance());
};
