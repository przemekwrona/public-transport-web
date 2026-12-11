import {ResolveFn} from '@angular/router';
import {inject} from '@angular/core';
import {Observable} from 'rxjs';
import {LicensePlansResponse, LicenseService} from '../../generated/public-transport-api';

export const activeLicensePlansResolver: ResolveFn<LicensePlansResponse> = (): Observable<LicensePlansResponse> => {
    return inject(LicenseService).getActiveLicensePlans();
};
