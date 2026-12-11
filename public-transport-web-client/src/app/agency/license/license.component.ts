import {DatePipe, DecimalPipe, NgTemplateOutlet} from '@angular/common';
import {HttpErrorResponse} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, OnInit} from '@angular/core';
import {ActivatedRoute} from '@angular/router';
import {TranslocoPipe, TranslocoService} from '@jsverse/transloco';
import {AgencyLicense, AgencyLicenseResponse, LicensePlanDetails, LicensePlansResponse, LicenseService} from '../../generated/public-transport-api';
import {LoginService} from '../../auth/login.service';
import {NotificationService} from '../../shared/notification.service';

@Component({
    selector: 'app-license',
    imports: [TranslocoPipe, DecimalPipe, DatePipe, NgTemplateOutlet],
    templateUrl: './license.component.html',
    styleUrl: './license.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class LicenseComponent implements OnInit {

    public plans: LicensePlanDetails[] = [];
    public assigned: AgencyLicense | null = null;
    public assigning = false;

    constructor(
        private route: ActivatedRoute,
        private licenseService: LicenseService,
        private loginService: LoginService,
        private notificationService: NotificationService,
        private transloco: TranslocoService
    ) {
    }

    public get visiblePlans(): LicensePlanDetails[] {
        return this.plans.filter(plan => this.assigned == null || plan.plan !== 'STARTER');
    }

    public canAssign(plan: LicensePlanDetails): boolean {
        return this.assigned == null && plan.plan === 'STARTER';
    }

    public assignStarter(): void {
        if (this.assigned || this.assigning) {
            return;
        }
        this.assigning = true;
        this.licenseService.assignStarterLicense(this.loginService.getInstance()).subscribe({
            next: (response: AgencyLicenseResponse) => {
                this.assigning = false;
                this.assigned = this.current(response.license);
                this.notificationService.showSuccess(this.transloco.translate('agency.license.assign.success'));
            },
            error: (_response: HttpErrorResponse) => {
                this.assigning = false;
                this.notificationService.showError(this.transloco.translate('agency.license.assign.failed'));
            }
        });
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
