import {DatePipe, DecimalPipe} from '@angular/common';
import {ChangeDetectionStrategy, Component, OnInit} from '@angular/core';
import {ActivatedRoute} from '@angular/router';
import {TranslocoPipe} from '@jsverse/transloco';
import {AgencyLicense, AgencyLicenseResponse, LicensePlanDetails, LicensePlansResponse} from '../../generated/public-transport-api';

@Component({
    selector: 'app-license',
    imports: [TranslocoPipe, DecimalPipe, DatePipe],
    templateUrl: './license.component.html',
    styleUrl: './license.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class LicenseComponent implements OnInit {

    public plans: LicensePlanDetails[] = [];
    public assigned: AgencyLicense | null = null;

    constructor(private route: ActivatedRoute) {
    }

    ngOnInit(): void {
        const response = this.route.snapshot.data['plans'] as LicensePlansResponse | undefined;
        const license = this.route.snapshot.data['license'] as AgencyLicenseResponse | undefined;
        this.plans = response?.plans ?? [];
        this.assigned = this.current(license?.license);
    }

    private current(license: AgencyLicense | undefined): AgencyLicense | null {
        if (!license) {
            return null;
        }
        const now = Date.now();
        const started = !license.startAt || new Date(license.startAt).getTime() <= now;
        const open = !license.expiredAt || new Date(license.expiredAt).getTime() > now;
        return started && open ? license : null;
    }

    public free(plan: {price?: number}): boolean {
        return (plan.price ?? 0) === 0;
    }

    public limits(plan: {maxRoutes?: number; maxTrips?: number; maxCalendars?: number; maxBrigades?: number}): {key: string; count: number | undefined}[] {
        return [
            {key: 'agency.license.limits.routes', count: plan.maxRoutes},
            {key: 'agency.license.limits.trips', count: plan.maxTrips},
            {key: 'agency.license.limits.calendars', count: plan.maxCalendars},
            {key: 'agency.license.limits.brigades', count: plan.maxBrigades}
        ];
    }

}
