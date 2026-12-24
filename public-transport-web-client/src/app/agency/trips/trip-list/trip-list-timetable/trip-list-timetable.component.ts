import {Component, OnInit, ChangeDetectionStrategy} from '@angular/core';
import {DatePipe} from "@angular/common";
import {ActivatedRoute, Data} from "@angular/router";
import {map} from "rxjs";
import {MatTabsModule} from "@angular/material/tabs";
import {TranslocoPipe, TranslocoService} from "@jsverse/transloco";
import {HttpErrorResponse} from "@angular/common/http";
import {TagModule} from "primeng/tag";
import {
    BrigadeTimetableVariant,
    CalendarItemBody,
    CalendarService,
    ErrorResponse,
    GetActiveCalendarsResponse,
    RouteStopTimetable,
    RouteStopTimetableService,
    RouteStops,
    TripMode
} from "../../../../generated/public-transport-api";
import {buildStopSequence, StopSequenceItem} from "./stop-sequence";
import {LoginService} from "../../../../auth/login.service";
import {NotificationService} from "../../../../shared/notification.service";
import {getRouteParam} from "../trip-list.resolver";
import {TimetableBoardComponent} from "../../../brigade/brigade-scheduler/brigade-timetable-modal/timetable-board/timetable-board.component";

export interface TimetableDirectionTab {
    label: string;
    tripMode: TripMode;
}

@Component({
    selector: 'app-trip-list-timetable',
    templateUrl: './trip-list-timetable.component.html',
    styleUrl: './trip-list-timetable.component.scss',
    standalone: true,
    changeDetection: ChangeDetectionStrategy.Eager,
    imports: [TimetableBoardComponent, MatTabsModule, TranslocoPipe, DatePipe, TagModule]
})
export class TripListTimetableComponent implements OnInit {
    public readonly tabs: TimetableDirectionTab[] = [
        {label: 'FRONT', tripMode: TripMode.Front},
        {label: 'BACK', tripMode: TripMode.Back}
    ];
    public activeTab = this.tabs[0];
    public frontStops: StopSequenceItem[] = [];
    public backStops: StopSequenceItem[] = [];
    public selectedStop: StopSequenceItem | null = null;
    public selectedDirection: string | null = null;
    public timetable: RouteStopTimetable | null = null;
    public timetableVariant: BrigadeTimetableVariant = {departures: []};
    public loading = false;
    public downloadingPdf = false;
    public activeCalendars: GetActiveCalendarsResponse | null = null;
    public readonly today = new Date();

    public get activeStops(): StopSequenceItem[] {
        return this.activeTab.tripMode === TripMode.Front ? this.frontStops : this.backStops;
    }

    public get activeCalendarItems(): CalendarItemBody[] {
        return this.activeCalendars?.active ?? [];
    }

    public get nearestCalendarItems(): CalendarItemBody[] {
        return this.activeCalendars?.nearest ?? [];
    }

    public get showingNearestCalendar(): boolean {
        return this.activeCalendarItems.length === 0 && this.nearestCalendarItems.length > 0;
    }

    public get displayedCalendarItems(): CalendarItemBody[] {
        if (this.activeCalendarItems.length > 0) {
            return this.activeCalendarItems;
        }
        const nearest = this.nearestCalendarItems[0];
        return nearest ? [nearest] : [];
    }

    constructor(
        private route: ActivatedRoute,
        private loginService: LoginService,
        private routeStopTimetableService: RouteStopTimetableService,
        private calendarService: CalendarService,
        private notificationService: NotificationService,
        private translocoService: TranslocoService
    ) {
    }

    ngOnInit(): void {
        this.loadActiveCalendars();
        this.route.data.pipe(map((data: Data) => data['response'] as RouteStops)).subscribe(response => {
            this.frontStops = buildStopSequence(response?.front);
            this.backStops = buildStopSequence(response?.back);

            if (this.activeTab.tripMode === TripMode.Front && this.frontStops.length > 0) {
                this.loadStopTimetable(this.frontStops[0]);
            }
        });
    }

    private loadActiveCalendars(): void {
        this.calendarService.getActiveCalendars(this.loginService.getInstance()).subscribe({
            next: (response: GetActiveCalendarsResponse) => {
                this.activeCalendars = response;
            },
            error: (response: HttpErrorResponse): void => {
                const payload: ErrorResponse = response.error;
                this.activeCalendars = {active: [], nearest: []};
                this.notificationService.showError(`${payload?.errorCode ?? response.status} ${payload?.message ?? response.message}`);
            }
        });
    }

    public daysUntilStartText(startDate?: string): string {
        return this.formatDays(this.daysUntil(startDate));
    }

    public daysSinceStartText(startDate?: string): string {
        return this.formatDays(Math.max(0, -this.daysUntil(startDate)));
    }

    public daysUntilEndText(endDate?: string): string {
        return this.formatDays(Math.max(0, this.daysUntil(endDate)));
    }

    public selectTab(tab: TimetableDirectionTab): void {
        if (this.activeTab.tripMode === tab.tripMode) {
            return;
        }
        this.activeTab = tab;
        this.selectedStop = null;
        this.selectedDirection = null;
        this.loading = false;
        this.downloadingPdf = false;

        if (this.activeStops.length > 0) {
            this.loadStopTimetable(this.activeStops[0]);
        }
    }

    public isSelected(stop: StopSequenceItem): boolean {
        return this.selectedStop?.stopId === stop.stopId && this.selectedDirection === this.activeTab.label;
    }

    public loadStopTimetable(stop: StopSequenceItem): void {
        this.selectedStop = stop;
        this.selectedDirection = this.activeTab.label;
        this.loading = true;

        this.routeStopTimetableService.getRouteStopTimetable(
            this.loginService.getInstance(),
            getRouteParam(this.route.snapshot, 'routeCode')!,
            String(stop.stopId),
            this.activeTab.tripMode
        ).subscribe({
            next: response => {
                this.timetable = response as RouteStopTimetable;
                this.timetableVariant = {departures: this.timetable.departures ?? []};
                this.loading = false;
            },
            error: () => {
                this.timetable = {departures: []};
                this.timetableVariant = {departures: []};
                this.loading = false;
            }
        });
    }

    public downloadPdf(): void {
        if (!this.selectedStop || this.downloadingPdf) {
            return;
        }
        this.downloadingPdf = true;
        this.routeStopTimetableService.getRouteStopTimetable(
            this.loginService.getInstance(),
            getRouteParam(this.route.snapshot, 'routeCode')!,
            String(this.selectedStop.stopId),
            this.activeTab.tripMode,
            'body',
            false,
            {httpHeaderAccept: 'application/pdf'}
        ).subscribe({
            next: response => {
                const blob = response instanceof Blob
                    ? response
                    : new Blob([response as BlobPart], {type: 'application/pdf'});
                const objectUrl = URL.createObjectURL(blob);
                const link = document.createElement('a');
                link.href = objectUrl;
                link.download = `rozklad-${this.selectedStop?.stopId}-${this.activeTab.tripMode}.pdf`;
                link.click();
                URL.revokeObjectURL(objectUrl);
                this.downloadingPdf = false;
            },
            error: () => {
                this.downloadingPdf = false;
            }
        });
    }

    private formatDays(days: number): string {
        return days === 1
            ? this.translocoService.translate('agency.trip.timetable.oneDay')
            : this.translocoService.translate('agency.trip.timetable.days', {count: days});
    }

    private daysUntil(date?: string): number {
        if (!date) {
            return 0;
        }
        const target = new Date(date);
        const today = new Date();
        target.setHours(0, 0, 0, 0);
        today.setHours(0, 0, 0, 0);
        return Math.round((target.getTime() - today.getTime()) / 86_400_000);
    }
}
