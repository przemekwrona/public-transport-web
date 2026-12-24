import {ComponentFixture, TestBed} from '@angular/core/testing';
import {ActivatedRoute} from '@angular/router';
import {of} from 'rxjs';
import {provideNoopAnimations} from '@angular/platform-browser/animations';

import {TripListTimetableComponent} from './trip-list-timetable.component';
import {LoginService} from '../../../../auth/login.service';
import {NotificationService} from '../../../../shared/notification.service';
import {TranslocoService} from '@jsverse/transloco';
import {CalendarService, RouteStopTimetableService, TripMode} from '../../../../generated/public-transport-api';

describe('TripListTimetableComponent', () => {
    let component: TripListTimetableComponent;
    let fixture: ComponentFixture<TripListTimetableComponent>;

    beforeEach(async () => {
        await TestBed.configureTestingModule({
            imports: [TripListTimetableComponent],
            providers: [
                provideNoopAnimations(),
                {
                    provide: ActivatedRoute,
                    useValue: {
                        snapshot: {paramMap: {get: () => 'R1'}, parent: null},
                        data: of({
                            response: {
                                front: {
                                    spineStopIds: [1],
                                    nodes: [{stopId: 1, name: 'Front Stop'}],
                                    branches: []
                                },
                                back: {
                                    spineStopIds: [2],
                                    nodes: [{stopId: 2, name: 'Back Stop'}],
                                    branches: []
                                }
                            }
                        })
                    }
                },
                {provide: LoginService, useValue: {getInstance: () => 'agency'}},
                {provide: RouteStopTimetableService, useValue: {getRouteStopTimetable: () => of({departures: []})}},
                {provide: CalendarService, useValue: {getActiveCalendars: () => of({
                    active: [{
                        calendarItemId: {code: '0001'},
                        calendarName: '2026-09-01--2026-12-31',
                        startDate: '2026-09-01',
                        endDate: '2026-12-31',
                        symbols: [{designation: 'D'}]
                    }],
                    nearest: [{
                        calendarItemId: {code: '0002'},
                        calendarName: '2027-01-01--2027-06-30',
                        startDate: '2027-01-01',
                        endDate: '2027-06-30',
                        symbols: []
                    }]
                })}},
                {provide: NotificationService, useValue: {showError: () => undefined}},
                {provide: TranslocoService, useValue: {translate: (key: string) => key}}
            ]
        }).compileComponents();

        fixture = TestBed.createComponent(TripListTimetableComponent);
        component = fixture.componentInstance;
        fixture.detectChanges();
    });

    it('should create', () => {
        expect(component).toBeTruthy();
    });

    it('renders FRONT and BACK tabs and selects FRONT by default', () => {
        const labels = Array.from(fixture.nativeElement.querySelectorAll('a[mat-tab-link]'))
            .map((link: HTMLElement) => link.textContent?.trim());

        expect(labels).toEqual(['FRONT', 'BACK']);
        expect(component.activeTab.tripMode).toBe(TripMode.Front);
        expect(fixture.nativeElement.textContent).toContain('Front Stop');
        expect(fixture.nativeElement.textContent).not.toContain('Back Stop');
    });

    it('switches to BACK stops when the BACK tab is selected', () => {
        component.selectTab(component.tabs[1]);
        fixture.detectChanges();

        expect(component.activeTab.tripMode).toBe(TripMode.Back);
        expect(fixture.nativeElement.textContent).toContain('Back Stop');
        expect(fixture.nativeElement.textContent).not.toContain('Front Stop');
    });

    it('loads active calendars and renders only the active date range', () => {
        expect(component.activeCalendarItems[0].calendarName).toBe('2026-09-01--2026-12-31');
        expect(component.displayedCalendarItems.map(item => item.calendarItemId?.code)).toEqual(['0001']);
        expect(fixture.nativeElement.textContent).toContain('01.09.26 - 31.12.26');
        expect(fixture.nativeElement.textContent).toMatch(/01\.09\.26 - 31\.12\.26\s+#0001/);
        expect(fixture.nativeElement.textContent).toContain('agency.trip.timetable.activeSince');
        expect(fixture.nativeElement.textContent).toContain('agency.trip.timetable.remaining');
        expect(fixture.nativeElement.textContent).toContain('agency.trip.timetable.todayActiveCalendarsHint');
        expect(fixture.nativeElement.textContent).toContain('D');
        expect(fixture.nativeElement.textContent).not.toContain('01.01.27 - 30.06.27');
        expect(fixture.nativeElement.textContent).not.toContain('#0002');
        expect(fixture.nativeElement.textContent).not.toContain('"calendarName"');
    });

    it('shows the nearest calendar when there is no active calendar', () => {
        component.activeCalendars = {
            active: [],
            nearest: [{
                calendarItemId: {code: '0002'},
                calendarName: '2027-01-01--2027-06-30',
                startDate: '2027-01-01',
                endDate: '2027-06-30',
                symbols: []
            }, {
                calendarItemId: {code: '0003'},
                calendarName: '2027-07-01--2027-12-31',
                startDate: '2027-07-01',
                endDate: '2027-12-31',
                symbols: []
            }]
        };
        fixture.detectChanges();

        expect(component.showingNearestCalendar).toBeTrue();
        expect(component.displayedCalendarItems.map(item => item.calendarItemId?.code)).toEqual(['0002']);
        expect(fixture.nativeElement.textContent).toContain('01.01.27 - 30.06.27');
        expect(fixture.nativeElement.textContent).toMatch(/01\.01\.27 - 30\.06\.27\s+#0002/);
        expect(fixture.nativeElement.textContent).not.toContain('#0003');
        expect(fixture.nativeElement.textContent).not.toContain('01.09.26 - 31.12.26');
    });
});
