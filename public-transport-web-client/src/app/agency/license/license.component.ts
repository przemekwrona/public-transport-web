import {DecimalPipe} from '@angular/common';
import {ChangeDetectionStrategy, Component, OnInit} from '@angular/core';
import {ActivatedRoute} from '@angular/router';
import {TranslocoPipe} from '@jsverse/transloco';
import {LicensePlanDetails, LicensePlansResponse} from '../../generated/public-transport-api';

@Component({
    selector: 'app-license',
    imports: [TranslocoPipe, DecimalPipe],
    templateUrl: './license.component.html',
    styleUrl: './license.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class LicenseComponent implements OnInit {

    public plans: LicensePlanDetails[] = [];

    constructor(private route: ActivatedRoute) {
    }

    ngOnInit(): void {
        const response = this.route.snapshot.data['plans'] as LicensePlansResponse | undefined;
        this.plans = response?.plans ?? [];
    }

    public free(plan: LicensePlanDetails): boolean {
        return (plan.price ?? 0) === 0;
    }

    public limits(plan: LicensePlanDetails): {key: string; count: number | undefined}[] {
        return [
            {key: 'agency.license.limits.routes', count: plan.maxRoutes},
            {key: 'agency.license.limits.trips', count: plan.maxTrips},
            {key: 'agency.license.limits.calendars', count: plan.maxCalendars},
            {key: 'agency.license.limits.brigades', count: plan.maxBrigades}
        ];
    }

}
