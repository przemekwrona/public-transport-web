import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {of} from 'rxjs';
import {AgencyLicense, LicensePlanDetails, LicenseService} from '../../generated/public-transport-api';
import {LoginService} from '../../auth/login.service';
import {NotificationService} from '../../shared/notification.service';
import {LicenseComponent} from './license.component';

describe('LicenseComponent', () => {
    let fixture: ComponentFixture<LicenseComponent>;

    const starter: LicensePlanDetails = {
        licensePlanId: 1,
        licenseName: 'Starter Plan',
        plan: 'STARTER',
        priceMonthly: 0,
        priceYearly: 0,
        discount: 0,
        currencyCode: 'PLN',
        periodInMonths: 6,
        maxRoutes: 5,
        maxTrips: 4,
        maxCalendars: 3,
        maxBrigades: 5
    };

    const basic: LicensePlanDetails = {
        licensePlanId: 2,
        licenseName: 'Basic Plan',
        plan: 'BASIC',
        priceMonthly: 49,
        priceYearly: 470,
        discount: 20,
        currencyCode: 'PLN',
        periodInMonths: 1,
        maxRoutes: 20,
        maxTrips: 10,
        maxCalendars: 8,
        maxBrigades: 12
    };

    const assigned: AgencyLicense = {
        planName: 'Starter Plan',
        priceMonthly: 0,
        priceYearly: 0,
        discount: 0,
        currencyCode: 'PLN',
        startAt: '2026-12-11T00:00:00',
        expiredAt: '2027-06-11T00:00:00',
        maxRoutes: 5,
        maxTrips: 4,
        maxCalendars: 3,
        maxBrigades: 5
    };

    const routeData: {plans: {plans: LicensePlanDetails[]}; license: {license?: AgencyLicense}} = {
        plans: {plans: [starter, basic]},
        license: {}
    };

    const assignStarterLicense = jasmine.createSpy('assignStarterLicense').and.returnValue(of({license: assigned}));
    const showSuccess = jasmine.createSpy('showSuccess');

    beforeEach(async () => {
        routeData.license = {};
        assignStarterLicense.calls.reset();
        showSuccess.calls.reset();
        await TestBed.configureTestingModule({
            imports: [
                LicenseComponent,
                TranslocoTestingModule.forRoot({
                    langs: {
                        pl: {
                            'agency.license.title': 'Plany',
                            'agency.license.subtitle': 'Aktywne plany licencji',
                            'agency.license.empty': 'Nie ma teraz aktywnych planów.',
                            'agency.license.period': 'na {{count}} mies.',
                            'agency.license.period.free': 'Bezpłatnie na {{count}} mies.',
                            'agency.license.assigned.title': 'Twoja licencja',
                            'agency.license.assigned.empty': 'Nie masz obecnie żadnej przypisanej licencji.',
                            'agency.license.assigned.range': 'od {{start}} do {{end}}',
                            'agency.license.assigned.days.today': 'Kończy się dzisiaj',
                            'agency.license.assigned.days.one': 'Został {{count}} dzień do końca',
                            'agency.license.assigned.days.few': 'Zostały {{count}} dni do końca',
                            'agency.license.assigned.days.many': 'Zostało {{count}} dni do końca',
                            'agency.license.assign.starter': 'Wybierz Darmowy Plan',
                            'agency.license.plan.starter': 'Plan Startowy',
                            'agency.license.plan.starter.tagline': 'Dobry na sam początek',
                            'agency.license.assign.success': 'Plan Starter został przypisany.',
                            'agency.license.assign.failed': 'Nie udało się przypisać planu Starter.',
                            'agency.license.price.monthly': 'miesięcznie',
                            'agency.license.price.yearly': 'rocznie',
                            'agency.license.discount': 'rabat {{count}}%',
                            'agency.license.billing.monthly': 'Miesięcznie',
                            'agency.license.billing.yearly': 'Rocznie',
                            'agency.license.billing.save': 'Oszczędzasz {{count}}%',
                            'agency.license.current': 'Twój plan',
                            'agency.license.limits.routes': 'Do {{count}} linii',
                            'agency.license.limits.trips': 'Do {{count}} kursów',
                            'agency.license.limits.calendars': 'Do {{count}} kalendarzy',
                            'agency.license.limits.brigades': 'Do {{count}} brygad'
                        }
                    },
                    translocoConfig: {availableLangs: ['pl'], defaultLang: 'pl'}
                })
            ],
            providers: [
                {provide: ActivatedRoute, useValue: {snapshot: {data: routeData}}},
                {provide: LicenseService, useValue: {assignStarterLicense}},
                {provide: LoginService, useValue: {getInstance: () => 'NEXTSTOP'}},
                {provide: NotificationService, useValue: {showSuccess, showError: () => undefined}}
            ]
        }).compileComponents();

        fixture = TestBed.createComponent(LicenseComponent);
        fixture.detectChanges();
    });

    it('shows the active plan from the resolver', () => {
        const text = fixture.nativeElement.textContent as string;

        expect(text).toContain('Plany');
        expect(text).toContain('Plan Startowy');
        expect(text).toContain('Dobry na sam początek');
        expect(text).toContain('PLN');
        expect(text).toContain('0 zł');
        expect(text).toContain('49 zł');
        expect(text).toContain('Bezpłatnie na 6 mies.');
        expect(text).toContain('Oszczędzasz 20%');
        expect(text).toContain('Do 5 linii');
        expect(text).toContain('Do 4 kursów');
        expect(text).toContain('Do 3 kalendarzy');
        expect(text).toContain('Do 5 brygad');
        expect(text).toContain('Nie masz obecnie żadnej przypisanej licencji.');
        expect(text).toContain('Wybierz Darmowy Plan');
    });

    it('shows the yearly price after the billing switch', () => {
        const yearly = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>)
            .find(button => button.textContent?.includes('Rocznie'));
        yearly?.click();
        fixture.detectChanges();

        expect(fixture.nativeElement.textContent).toContain('470 zł');
    });

    it('assigns the starter plan when it is clicked', () => {
        const button = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>)
            .find(candidate => candidate.textContent?.includes('Wybierz Darmowy Plan')) as HTMLButtonElement;
        button.click();
        fixture.detectChanges();

        expect(assignStarterLicense).toHaveBeenCalledWith('NEXTSTOP', {plan: 'STARTER', period: 6});
        expect(showSuccess).toHaveBeenCalled();
        expect(fixture.nativeElement.textContent).not.toContain('Wybierz Darmowy Plan');
        expect(fixture.nativeElement.textContent).toContain('Basic Plan');
    });

    it('hides the starter plan when the agency already has a license', () => {
        routeData.license = {license: assigned};
        fixture = TestBed.createComponent(LicenseComponent);
        fixture.detectChanges();
        const text = fixture.nativeElement.textContent as string;

        expect(text).toContain('Twoja licencja');
        expect(text).toContain('od 2026-12-11 do 2027-06-11');
        expect(text).toContain(fixture.componentInstance.daysLabel(assigned.expiredAt) ?? '');
        expect(text).toContain('Basic Plan');
        expect(text).not.toContain('Wybierz Darmowy Plan');
        expect(text).not.toContain('Nie masz obecnie żadnej przypisanej licencji.');
    });
});
