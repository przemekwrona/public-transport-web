import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {of} from 'rxjs';
import {AgencyLicense, LicensePlanDetails, LicenseService, Status} from '../../generated/public-transport-api';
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

    const business: LicensePlanDetails = {
        licensePlanId: 3,
        licenseName: 'Plan Biznesowy',
        plan: 'ENTERPRISE',
        priceMonthly: -1,
        priceYearly: -1,
        discount: 0,
        currencyCode: 'PLN',
        periodInMonths: 12,
        maxRoutes: -1,
        maxTrips: -1,
        maxCalendars: -1,
        maxBrigades: -1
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
        plans: {plans: [starter, basic, business]},
        license: {}
    };

    const assignStarterLicense = jasmine.createSpy('assignStarterLicense').and.returnValue(of({status: Status.StatusEnum.Success}));
    const getAgencyLicense = jasmine.createSpy('getAgencyLicense').and.returnValue(of({license: assigned}));
    const showSuccess = jasmine.createSpy('showSuccess');

    beforeEach(async () => {
        routeData.license = {};
        assignStarterLicense.calls.reset();
        getAgencyLicense.calls.reset();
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
                            'agency.license.plan.basic.tagline': 'Idealny dla lokalnych przewoźników',
                            'agency.license.plan.business.tagline': 'Kiedy potrzebujesz większych limitów',
                            'agency.license.plan.business.quote': 'Wycena odbywa się indywidualnie z klientem.',
                            'agency.license.plan.business.limits': 'Jeżeli potrzebujesz większych limitów,',
                            'agency.license.plan.business.contact': 'skontaktuj się z nami.',
                            'agency.license.assign.success': 'Plan Starter został przypisany.',
                            'agency.license.assign.failed': 'Nie udało się przypisać planu Starter.',
                            'agency.license.price.monthly': 'miesięcznie',
                            'agency.license.price.yearly': 'rocznie',
                            'agency.license.price.net': 'netto (nie zawiera VAT)',
                            'agency.license.discount': 'rabat {{count}}%',
                            'agency.license.billing.monthly': 'Miesięcznie',
                            'agency.license.billing.yearly': 'Rocznie',
                            'agency.license.billing.save': 'Oszczędź {{count}}%',
                            'agency.license.current': 'Twój plan',
                            'agency.license.limits.routes.one': '{{count}} linia autobusowa',
                            'agency.license.limits.routes.few': '{{count}} linie autobusowe',
                            'agency.license.limits.routes.many': '{{count}} linii autobusowych',
                            'agency.license.limits.trips.one': '{{count}} wariant trasy dla każdej linii',
                            'agency.license.limits.trips.few': '{{count}} warianty trasy dla każdej linii',
                            'agency.license.limits.trips.many': '{{count}} wariantów trasy dla każdej linii',
                            'agency.license.limits.calendars.one': '{{count}} kalendarz',
                            'agency.license.limits.calendars.few': '{{count}} kalendarze',
                            'agency.license.limits.calendars.many': '{{count}} kalendarzy',
                            'agency.license.limits.brigades.one': '{{count}} brygada',
                            'agency.license.limits.brigades.few': '{{count}} brygady',
                            'agency.license.limits.brigades.many': '{{count}} brygad'
                        }
                    },
                    translocoConfig: {availableLangs: ['pl'], defaultLang: 'pl'}
                })
            ],
            providers: [
                {provide: ActivatedRoute, useValue: {snapshot: {data: routeData}}},
                {provide: LicenseService, useValue: {assignStarterLicense, getAgencyLicense}},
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
        expect(text).toContain('Idealny dla lokalnych przewoźników');
        expect(text).toContain('PLN');
        expect(text).toContain('netto (nie zawiera VAT)');
        expect(text).toContain('0 zł');
        expect(text).toContain('49 zł');
        expect(text).toContain('Bezpłatnie na 6 mies.');
        expect(text).toContain('Oszczędź 20%');
        expect(text).toContain('5 linii autobusowych');
        expect(text).toContain('4 warianty trasy dla każdej linii');
        expect(text).toContain('3 kalendarze');
        expect(text).toContain('5 brygad');
        expect(text).toContain('Nie masz obecnie żadnej przypisanej licencji.');
        expect(text).toContain('Wybierz Darmowy Plan');
    });

    it('declines the limit labels', () => {
        const component = fixture.componentInstance;

        expect(component.limitText('routes', 1)).toBe('1 linia autobusowa');
        expect(component.limitText('routes', 2)).toBe('2 linie autobusowe');
        expect(component.limitText('routes', 5)).toBe('5 linii autobusowych');
        expect(component.limitText('routes', 12)).toBe('12 linii autobusowych');
        expect(component.limitText('routes', 22)).toBe('22 linie autobusowe');
        expect(component.limitText('trips', 1)).toBe('1 wariant trasy dla każdej linii');
        expect(component.limitText('trips', 4)).toBe('4 warianty trasy dla każdej linii');
        expect(component.limitText('calendars', 1)).toBe('1 kalendarz');
        expect(component.limitText('calendars', 3)).toBe('3 kalendarze');
        expect(component.limitText('calendars', 5)).toBe('5 kalendarzy');
        expect(component.limitText('brigades', 1)).toBe('1 brygada');
        expect(component.limitText('brigades', 2)).toBe('2 brygady');
        expect(component.limitText('brigades', 5)).toBe('5 brygad');
    });

    it('shows the yearly price only on the plan whose billing was switched', () => {
        const cards = Array.from(fixture.nativeElement.querySelectorAll('article') as NodeListOf<HTMLElement>);
        const basic = cards.find(card => card.textContent?.includes('Basic Plan')) as HTMLElement;
        const starter = cards.find(card => card.textContent?.includes('Plan Startowy')) as HTMLElement;
        const yearly = Array.from(basic.querySelectorAll('button'))
            .find(button => button.textContent?.includes('Rocznie')) as HTMLButtonElement;

        yearly.click();
        fixture.detectChanges();

        expect(basic.textContent).toContain('470 zł');
        expect(basic.textContent).toContain('rocznie');
        expect(starter.textContent).toContain('0 zł');
        expect(starter.textContent).toContain('Bezpłatnie na 6 mies.');
        expect(starter.textContent).not.toContain('Miesięcznie');
        expect(starter.textContent).not.toContain('Rocznie');
    });

    it('explains that the business plan is priced individually', () => {
        const cards = Array.from(fixture.nativeElement.querySelectorAll('article') as NodeListOf<HTMLElement>);
        const businessCard = cards.find(card => card.textContent?.includes('Plan Biznesowy')) as HTMLElement;

        expect(businessCard.textContent).toContain('Kiedy potrzebujesz większych limitów');
        expect(businessCard.textContent).toContain('Wycena odbywa się indywidualnie z klientem.');
        expect(businessCard.textContent).toContain('Jeżeli potrzebujesz większych limitów,');
        expect(businessCard.textContent).toContain('skontaktuj się z nami.');
        expect(businessCard.textContent).not.toContain('Miesięcznie');
        expect(businessCard.textContent).not.toContain('-1');
        expect(businessCard.querySelector('a')?.getAttribute('href')).toBe('mailto:biuro@nastepnastacja.pl');
    });

    it('assigns the starter plan when it is clicked', () => {
        const button = Array.from(fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>)
            .find(candidate => candidate.textContent?.includes('Wybierz Darmowy Plan')) as HTMLButtonElement;
        button.click();
        fixture.detectChanges();

        expect(assignStarterLicense).toHaveBeenCalledWith('NEXTSTOP', {plan: 'STARTER', period: 6});
        expect(getAgencyLicense).toHaveBeenCalledWith('NEXTSTOP');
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
