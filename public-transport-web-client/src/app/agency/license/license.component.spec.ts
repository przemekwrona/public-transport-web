import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {LicensePlanDetails} from '../../generated/public-transport-api';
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

    beforeEach(async () => {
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
                useValue: {snapshot: {data: {plans: {plans: [starter]}}}}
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
    });
});
