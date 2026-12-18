import {DatePipe, DecimalPipe, NgTemplateOutlet} from '@angular/common';
import {HttpErrorResponse} from '@angular/common/http';
import {ChangeDetectionStrategy, Component, OnInit} from '@angular/core';
import {ActivatedRoute} from '@angular/router';
import {TranslocoPipe, TranslocoService} from '@jsverse/transloco';
import {switchMap, throwError} from 'rxjs';
import {AgencyLicense, AgencyLicenseResponse, LicensePlanDetails, LicensePlansResponse, LicenseService, Status} from '../../generated/public-transport-api';
import {LoginService} from '../../auth/login.service';
import {NotificationService} from '../../shared/notification.service';
import {LicenseBilling, LicenseBillingComponent} from './license-billing/license-billing.component';

@Component({
    selector: 'app-license',
    imports: [TranslocoPipe, DecimalPipe, DatePipe, NgTemplateOutlet, LicenseBillingComponent],
    templateUrl: './license.component.html',
    styleUrl: './license.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class LicenseComponent implements OnInit {

    public plans: LicensePlanDetails[] = [];
    public assigned: AgencyLicense | null = null;
    public assigning = false;
    private readonly billingByPlan = new Map<number, LicenseBilling>();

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
        const agency = this.loginService.getInstance();
        this.assigning = true;
        this.licenseService.assignStarterLicense(agency, {
            plan: plan.plan,
            period: plan.periodInMonths
        }).pipe(
            switchMap((status: Status) => status.status === Status.StatusEnum.Success
                ? this.licenseService.getAgencyLicense(agency)
                : throwError(() => status))
        ).subscribe({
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

    public billingFor(plan: {licensePlanId?: number}): LicenseBilling {
        return plan.licensePlanId == null ? 'monthly' : this.billingByPlan.get(plan.licensePlanId) ?? 'monthly';
    }

    public setBilling(plan: {licensePlanId?: number}, billing: LicenseBilling): void {
        if (plan.licensePlanId != null) {
            this.billingByPlan.set(plan.licensePlanId, billing);
        }
    }

    public priceAmount(plan: {priceMonthly?: number; priceYearly?: number}, billing: LicenseBilling = 'monthly'): number {
        if (this.free(plan) || billing === 'monthly') {
            return plan.priceMonthly ?? 0;
        }
        return plan.priceYearly ?? 0;
    }

    public currencySuffix(code?: string): string {
        return code === 'PLN' ? 'zł' : (code ?? '');
    }

    public planTitle(plan: {plan?: string; licenseName?: string; planName?: string}): string {
        if (this.starter(plan)) {
            return this.transloco.translate('agency.license.plan.starter');
        }
        return plan.licenseName || plan.planName || '';
    }

    public planTagline(plan: {plan?: string; licenseName?: string; planName?: string}): string | null {
        if (this.starter(plan)) {
            return this.transloco.translate('agency.license.plan.starter.tagline');
        }
        if (this.basic(plan)) {
            return this.transloco.translate('agency.license.plan.basic.tagline');
        }
        if (this.business(plan)) {
            return this.transloco.translate('agency.license.plan.business.tagline');
        }
        return null;
    }

    public showsBilling(plan: {plan?: string; licenseName?: string; planName?: string}): boolean {
        return !this.starter(plan) && !this.business(plan);
    }

    public business(plan: {plan?: string; licenseName?: string; planName?: string}): boolean {
        return plan.plan === 'ENTERPRISE'
            || plan.licenseName === 'Plan Biznesowy'
            || plan.planName === 'Plan Biznesowy'
            || plan.licenseName === 'Enterprise Plan'
            || plan.planName === 'Enterprise Plan';
    }

    private starter(plan: {plan?: string; licenseName?: string; planName?: string}): boolean {
        return plan.plan === 'STARTER' || plan.licenseName === 'Starter Plan' || plan.planName === 'Starter Plan';
    }

    private basic(plan: {plan?: string; licenseName?: string; planName?: string}): boolean {
        return plan.plan === 'BASIC'
            || plan.licenseName === 'Basic Plan'
            || plan.planName === 'Basic Plan'
            || plan.licenseName === 'Plan Podstawowy'
            || plan.planName === 'Plan Podstawowy';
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
            this.limit('routes', plan.maxRoutes),
            this.limit('trips', plan.maxTrips),
            this.limit('calendars', plan.maxCalendars),
            this.limit('brigades', plan.maxBrigades)
        ].filter(limit => limit.count != null && limit.count >= 0);
    }

    public limitText(name: 'routes' | 'trips' | 'calendars' | 'brigades', count: number): string {
        return this.transloco.translate(`agency.license.limits.${name}.${this.nounForm(count)}`, {count});
    }

    private limit(name: 'routes' | 'trips' | 'calendars' | 'brigades', count: number | undefined): {key: string; count: number | undefined} {
        return {key: `agency.license.limits.${name}.${this.nounForm(count ?? 0)}`, count};
    }

    private nounForm(count: number): 'one' | 'few' | 'many' {
        if (this.transloco.getActiveLang() !== 'pl') {
            return count === 1 ? 'one' : 'many';
        }
        const mod10 = Math.abs(count) % 10;
        const mod100 = Math.abs(count) % 100;
        if (mod10 === 1 && mod100 !== 11) {
            return 'one';
        }
        if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14)) {
            return 'few';
        }
        return 'many';
    }

}
