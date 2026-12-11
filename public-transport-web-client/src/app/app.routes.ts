import {Routes} from '@angular/router';
import {LandingComponent} from "./landing/landing.component";
import {TransportComponent} from "./transport/transport.component";
import {AgencyComponent} from "./agency/agency.component";
import {StopsDbComponent} from "./agency/stops-db/stops-db.component";
import {RouteListComponent} from "./agency/routes/route-list/route-list.component";
import {SigninComponent} from "./auth/signin/signin.component";
import {RegisterComponent} from "./auth/register/register.component";
import {RegisterConfirmComponent} from "./auth/register/register-confirm.component";
import {RegisterPasswordComponent} from "./auth/register/register-password.component";
import {CreateRouteComponent} from "./agency/routes/create-route/create-route.component";
import {RoutesResolver} from "./agency/routes/routes.resolver";
import {TripListComponent} from "./agency/trips/trip-list/trip-list.component";
import {TripEditorComponent} from "./agency/trips/trip-editor/trip-editor.component";
import {TripMapComponent} from "./agency/trips/trip-map/trip-map.component";
import {GoogleMapsComponent} from "./agency/google-maps/google-maps.component";
import {TripEditorComponentMode} from "./agency/trips/trip-editor/trip-editor-component-mode";
import {tripsResolver} from "./agency/trips/trip-list/trip-list.resolver";
import {tripListChildRoutes} from "./agency/trips/trip-list/trip-list.routes";
import {tripEditorResolver} from "./agency/trips/trip-editor/trip-editor.resolver";
import {BrigadeEditorComponent} from "./agency/brigade/brigade-editor/brigade-editor.component";
import {CalendarsEditorComponent} from "./agency/calendars/calendar-editor/calendars-editor.component";
import {BrigadeListComponent} from "./agency/brigade/brigade-list/brigade-list.component";
import {brigadeGetAllResolver} from "./agency/brigade/brigade-list/brigade-get-all.resolver";
import {BrigadeEditorComponentMode} from "./agency/brigade/brigade-editor/brigade-editor-component-mode";
import {brigadeResolver} from "./agency/brigade/brigade-editor/brigade.resolver";
import {CalendarListComponent} from "./agency/calendars/calendar-list/calendar-list.component";
import {getAllCalendarsResolver} from "./agency/calendars/calendar-list/get-all-calendars.resolver";
import {calendarResolver} from "./agency/calendars/calendar-editor/calendar.resolver";
import {CalendarEditorComponentMode} from "./agency/calendars/calendar-editor/calendar-editor-component-mode";
import {brigadeGetAllCalendarsResolver} from "./agency/brigade/brigade-editor/brigade-get-all-calendars.resolver";
import {googleAgreementsResolver} from "./agency/google-maps/google-agreements.resolver";
import {ProfileListComponent} from "./agency/profile/profile-list/profile-list.component";
import {agenciesResolver} from "./agency/profile/profile-list/agencies.resolver";
import {ProfileDetailsComponent} from "./agency/profile/profile-details/profile-details.component";
import {profileDetailsResolver} from "./agency/profile/profile-details/profile-details.resolver";
import {CreateProfileComponent} from "./agency/profile/create-profile/create-profile.component";
import {centerPointResolver} from "./agency/stops-db/center-point.resolver";
import {UserListComponent} from "./agency/user/user-list/user-list.component";
import {usersResolver} from "./agency/user/user-list/users.resolver";
import {CreateUserComponent} from "./agency/user/create-user/create-user.component";
import {TimetableListComponent} from "./agency/timetable/timetable-list/timetable-list.component";
import {agencyDetailsResolver} from "./agency/agency-details.resolver";
import {
    TimetableEditorComponent,
    TimetableEditorComponentMode
} from "./agency/timetable/create-timetable/timetable-editor.component";
import {routesInGeneratedTimetableResolver} from "./agency/timetable/create-timetable/routes.resolver";
import {generatedTimetablesResolver} from "./agency/timetable/timetables.resolver";
import {timetableEditorResolver} from "./agency/timetable/create-timetable/timetable-editor.resolver";
import {calendarEmptyResolver} from "./agency/calendars/calendar-editor/calendar-empty.resolver";
import {TimetableWizardComponent} from "./agency/brigade/timetable-wizard/timetable-wizard.component";
import {defaultRouteResolver} from "./agency/brigade/timetable-wizard/default-route.resolver";
import {DocumentationComponent} from "./documentation/documentation.component";
import {AgencyStopListComponent} from "./agency/agency-stops/agency-stop-list.component";
import {agencyStopsResolver} from "./agency/agency-stops/agency-stops.resolver";
import {AccountComponent} from "./agency/account/account.component";
import {LoginEventsComponent} from "./agency/login-events/login-events.component";
import {LicenseComponent} from "./agency/license/license.component";
import {activeLicensePlansResolver, agencyLicenseResolver} from "./agency/license/license.resolver";

export const routes: Routes = [
    {path: '', redirectTo: 'company', pathMatch: 'full'},

    {path: 'company', component: LandingComponent},
    {path: 'signin', component: SigninComponent},
    {path: 'register/confirm', component: RegisterConfirmComponent},
    {path: 'register/password', component: RegisterPasswordComponent},
    {path: 'register', component: RegisterComponent},
    {path: 'planner', component: TransportComponent},
    {
        path: '',
        component: AgencyComponent,
        resolve: {agencyDetails: agencyDetailsResolver},
        children: [
            {
                path: 'agency', children: [
                    {path: 'account', component: AccountComponent, resolve: { }},
                    {path: 'license', component: LicenseComponent, resolve: { plans: activeLicensePlansResolver, license: agencyLicenseResolver }},
                    {path: 'profile', component: ProfileDetailsComponent, resolve: { agencyDetails: profileDetailsResolver }},
                    {path: 'stops', component: StopsDbComponent, resolve: { centerPoint: centerPointResolver }},
                    {path: 'stops/used', component: AgencyStopListComponent, resolve: { stops: agencyStopsResolver }},
                    {path: 'routes', component: RouteListComponent, resolve: { routes: RoutesResolver }},
                    {path: 'routes/create', component: CreateRouteComponent},
                    {path: 'routes/:routeCode', resolve: { routeDetails: tripsResolver }, children: [
                        {path: 'trips/create', component: TripEditorComponent, resolve: { trip: tripEditorResolver }, data: { mode: TripEditorComponentMode.CREATE }},
                        {path: 'trips/:tripCode/edit', component: TripEditorComponent,  resolve: { trip: tripEditorResolver }, data: { mode: TripEditorComponentMode.EDIT }},
                        {path: 'trips/:tripCode/map', component: TripMapComponent, resolve: { trip: tripEditorResolver }, data: { mode: TripEditorComponentMode.EDIT }},
                        {path: 'trips', component: TripListComponent, children: tripListChildRoutes},
                    ]},
                    {path: 'timetables', component: TimetableListComponent, resolve: { timetables: generatedTimetablesResolver }},
                    {path: 'timetables/create', component: TimetableEditorComponent, resolve: { calendars: brigadeGetAllCalendarsResolver, routes: routesInGeneratedTimetableResolver }, data: { mode: TimetableEditorComponentMode.CREATE }},
                    {path: 'timetables/edit', component: TimetableEditorComponent, resolve: { calendars: brigadeGetAllCalendarsResolver, routes: routesInGeneratedTimetableResolver, timetableGenerator: timetableEditorResolver }, data: { mode: TimetableEditorComponentMode.EDIT }},
                    {path: 'brigades', component: BrigadeListComponent, resolve: { brigades: brigadeGetAllResolver }, data: { mode: BrigadeEditorComponentMode.EDIT }},
                    {path: 'brigades/create', component: BrigadeEditorComponent, resolve: { calendars: brigadeGetAllCalendarsResolver }, data: { mode: BrigadeEditorComponentMode.CREATE }},
                    {path: 'calendars', component: CalendarListComponent, resolve: { calendars: getAllCalendarsResolver }},
                    {path: 'calendars/create', component: CalendarsEditorComponent, data: {mode: CalendarEditorComponentMode.CREATE}, resolve: { calendar: calendarEmptyResolver}},
                    {path: 'calendars/edit', component: CalendarsEditorComponent, data: {mode: CalendarEditorComponentMode.EDIT}, resolve: { calendar: calendarResolver }},
                    {path: 'calendars/:calendarCode/symbol/create', component: CalendarsEditorComponent, data: {mode: CalendarEditorComponentMode.CREATE}, resolve: { calendar: calendarEmptyResolver}},
                    {path: 'calendars/:calendarCode/symbol/:calendarSymbol/edit', component: CalendarsEditorComponent, data: {mode: CalendarEditorComponentMode.EDIT}, resolve: { calendar: calendarResolver }},
                    {path: 'brigades/:brigadeCode/edit', component: BrigadeEditorComponent, resolve: { calendars: brigadeGetAllCalendarsResolver, brigade: brigadeResolver }, data: { mode: BrigadeEditorComponentMode.EDIT }},
                    {path: 'brigades/:brigadeCode/symbol/:calendarSymbol/timetable', component: TimetableWizardComponent, resolve: { calendars: brigadeGetAllCalendarsResolver, routes: routesInGeneratedTimetableResolver, brigade: brigadeResolver, defaultRoute: defaultRouteResolver }, data: { mode: TimetableEditorComponentMode.GENERATE }},
                    {path: 'google/maps', component: GoogleMapsComponent, resolve: { googleAgreements: googleAgreementsResolver }}
                ]
            },
            {
                path: 'admin/agency', children: [
                    {path: 'profiles', component: ProfileListComponent, resolve: {agencies: agenciesResolver}},
                    {path: 'create', component: CreateProfileComponent }
                ]
            },
            {
                path: 'admin', children: [
                    {path: 'users', component: UserListComponent, resolve: {users: usersResolver}},
                    {path: 'users/create', component: CreateUserComponent},
                    {path: 'login-events', component: LoginEventsComponent}
                ]
            }
        ]
    },
    {
        path: 'documentation', component: DocumentationComponent
    },
    {path: 'info', component: LandingComponent},
];
