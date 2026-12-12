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
    public billing: 'monthly' | 'yearly' = 'monthly';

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

    public assignStarter(plan: LicensePlanDetails): void {
        if (this.assigned || this.assigning || !plan.plan || plan.periodInMonths == null) {
            return;
        }
        this.assigning = true;
        this.licenseService.assignStarterLicense(this.loginService.getInstance(), {
            plan: plan.plan,
            period: plan.periodInMonths
        }).subscribe({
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

    public free(plan: {priceMonthly?: number}): boolean {
        return (plan.priceMonthly ?? 0) === 0;
    }

    public priceAmount(plan: {priceMonthly?: number; priceYearly?: number}): number {
        if (this.free(plan) || this.billing === 'monthly') {
            return plan.priceMonthly ?? 0;
        }
        return plan.priceYearly ?? 0;
    }

    public currencySuffix(code?: string): string {
        return code === 'PLN' ? 'zł' : (code ?? '');
    }

    public get savings(): number | null {
        const discount = Math.max(0, ...this.visiblePlans.map(plan => plan.discount ?? 0));
        return discount > 0 ? discount : null;
    }

    public planTitle(plan: {plan?: string; licenseName?: string; planName?: string}): string {
        if (this.starter(plan)) {
            return this.transloco.translate('agency.license.plan.starter');
        }
        return plan.licenseName || plan.planName || '';
    }

    public planTagline(plan: {plan?: string; licenseName?: string; planName?: string}): string | null {
        return this.starter(plan) ? this.transloco.translate('agency.license.plan.starter.tagline') : null;
    }

    private starter(plan: {plan?: string; licenseName?: string; planName?: string}): boolean {
        return plan.plan === 'STARTER' || plan.licenseName === 'Starter Plan' || plan.planName === 'Starter Plan';
    }

    public daysRemaining(expiredAt?: string): number | null {
        if (!expiredAt) {
            return null;
        }
        const end = new Date(expiredAt);
        if (Number.isNaN(end.getTime())) {
            return null;
        }
        const today = new Date();
        const endDay = Date.UTC(end.getFullYear(), end.getMonth(), end.getDate());
        const todayDay = Date.UTC(today.getFullYear(), today.getMonth(), today.getDate());
        return Math.max(0, Math.round((endDay - todayDay) / 86_400_000));
    }

    public daysLabel(expiredAt?: string): string | null {
        const days = this.daysRemaining(expiredAt);
        if (days == null) {
            return null;
        }
        if (days === 0) {
            return this.transloco.translate('agency.license.assigned.days.today');
        }
        const form = this.transloco.getActiveLang() === 'pl' ? this.polishDayForm(days) : days === 1 ? 'one' : 'many';
        return this.transloco.translate(`agency.license.assigned.days.${form}`, {count: days});
    }

    private polishDayForm(days: number): 'one' | 'few' | 'many' {
        if (days == 1) {
            return 'one'
        }
        if (days > 1) {
            return 'many'
        }
        return 'many';
    }

    public isCurrent(plan: LicensePlanDetails): boolean {
        if (!this.assigned) {
            return false;
        }
        if (this.assigned.plan && plan.plan) {
            return this.assigned.plan === plan.plan;
        }
        return this.assigned.planName != null && this.assigned.planName === plan.licenseName;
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
