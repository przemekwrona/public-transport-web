import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {AgencyLicense, LicensePlanDetails} from '../../generated/public-transport-api';
import {LicenseComponent} from './license.component';

describe('LicenseComponent', () => {
    let fixture: ComponentFixture<LicenseComponent>;

    const starter: LicensePlanDetails = {
        licensePlanId: 1,
        licenseName: 'Starter Plan',
        price: 0,
        currencyCode: 'PLN',
        periodInMonths: 6,
        maxRoutes: 5,
        maxTrips: 4,
        maxCalendars: 3,
        maxBrigades: 5
    };

    const assigned: AgencyLicense = {
        planName: 'Starter Plan',
        price: 0,
        currencyCode: 'PLN',
        startAt: '2026-12-11T00:00:00',
        expiredAt: '2027-06-11T00:00:00',
        maxRoutes: 5,
        maxTrips: 4,
        maxCalendars: 3,
        maxBrigades: 5
    };

    const routeData: {plans: {plans: LicensePlanDetails[]}; license: {license?: AgencyLicense}} = {
        plans: {plans: [starter]},
        license: {}
    };

    beforeEach(async () => {
        routeData.license = {};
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
                            'agency.license.limits.routes': 'Do {{count}} linii',
                            'agency.license.limits.trips': 'Do {{count}} kursów',
                            'agency.license.limits.calendars': 'Do {{count}} kalendarzy',
                            'agency.license.limits.brigades': 'Do {{count}} brygad'
                        }
                    },
                    translocoConfig: {availableLangs: ['pl'], defaultLang: 'pl'}
                })
            ],
            providers: [{
                provide: ActivatedRoute,
                useValue: {snapshot: {data: routeData}}
            }]
        }).compileComponents();

        fixture = TestBed.createComponent(LicenseComponent);
        fixture.detectChanges();
    });

    it('shows the active plan from the resolver', () => {
        const text = fixture.nativeElement.textContent as string;

        expect(text).toContain('Plany');
        expect(text).toContain('Starter Plan');
        expect(text).toContain('PLN');
        expect(text).toContain('Bezpłatnie na 6 mies.');
        expect(text).toContain('Do 5 linii');
        expect(text).toContain('Do 4 kursów');
        expect(text).toContain('Do 3 kalendarzy');
        expect(text).toContain('Do 5 brygad');
        expect(text).toContain('Nie masz obecnie żadnej przypisanej licencji.');
    });

    it('shows the license assigned to the agency', () => {
        routeData.license = {license: assigned};
        fixture = TestBed.createComponent(LicenseComponent);
        fixture.detectChanges();
        const text = fixture.nativeElement.textContent as string;

        expect(text).toContain('Twoja licencja');
        expect(text).toContain('od 2026-12-11 do 2027-06-11');
        expect(text).not.toContain('Nie masz obecnie żadnej przypisanej licencji.');
    });
});
