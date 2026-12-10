import {ComponentFixture, fakeAsync, TestBed, tick} from '@angular/core/testing';
import {HttpErrorResponse} from '@angular/common/http';
import {provideNoopAnimations} from '@angular/platform-browser/animations';
import {provideRouter} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {RecaptchaLoaderService} from 'ng-recaptcha-2';
import {of, throwError} from 'rxjs';
import {RegistrationService} from '../../generated/public-transport-api';
import {NotificationService} from '../../shared/notification.service';
import {RegisterComponent} from './register.component';

describe('RegisterComponent', () => {
    let component: RegisterComponent;
    let fixture: ComponentFixture<RegisterComponent>;
    let registerAccount: jasmine.Spy;
    let showError: jasmine.Spy;
    let captchaReset: jasmine.Spy;

    beforeEach(async () => {
        registerAccount = jasmine.createSpy('registerAccount').and.returnValue(of({status: 'CREATED'}));
        showError = jasmine.createSpy('showError');
        captchaReset = jasmine.createSpy('reset');

        TestBed.overrideComponent(RegisterComponent, {
            add: {
                providers: [{
                    provide: RecaptchaLoaderService,
                    useValue: {
                        ready: of({
                            render: () => 1,
                            reset: captchaReset,
                            getResponse: () => 'captcha-token'
                        })
                    }
                }]
            }
        });

        await TestBed.configureTestingModule({
            imports: [
                RegisterComponent,
                TranslocoTestingModule.forRoot({
                    langs: {
                        pl: {
                            'register.invalid': 'Uzupełnij formularz',
                            'register.email.taken': 'Konto z tym adresem email już istnieje',
                            'register.pending': 'Potwierdzenie już czeka',
                            'register.failed': 'Nie udało się zarejestrować konta',
                            'register.captcha.required': 'Potwierdź, że nie jesteś robotem',
                            'register.captcha.failed': 'Weryfikacja captcha nie powiodła się. Spróbuj ponownie.',
                            'register.header': 'Rejestracja',
                            'register.subtitle': 'Podaj dane',
                            'register.entityName.label': 'Nazwa podmiotu',
                            'register.entityName.placeholder': 'Nazwa',
                            'register.entityName.required': 'Podaj nazwę',
                            'register.entityName.maxLength': 'Za długa nazwa',
                            'register.taxNumber.label': 'Numer podatkowy',
                            'register.taxNumber.placeholder': 'NIP',
                            'register.taxNumber.required': 'Podaj numer',
                            'register.taxNumber.invalid': 'Niepoprawny numer',
                            'register.email.label': 'Email',
                            'register.email.placeholder': 'Email',
                            'register.email.required': 'Podaj email',
                            'register.email.invalid': 'Niepoprawny email',
                            'register.busLineCount.label': 'Liczba linii autobusowych',
                            'register.busLineCount.required': 'Podaj liczbę linii',
                            'register.busLineCount.invalid': 'Podaj liczbę',
                            'register.submit': 'Zarejestruj się',
                            'register.signin': 'Zaloguj się',
                            'register.back': 'Wróć',
                            'register.success.title': 'Sprawdź skrzynkę',
                            'register.success.body': 'Wysłaliśmy prośbę',
                            'register.success.signin': 'Przejdź do logowania'
                        }
                    },
                    translocoConfig: {availableLangs: ['pl'], defaultLang: 'pl'}
                })
            ],
            providers: [
                provideNoopAnimations(),
                provideRouter([]),
                {provide: RegistrationService, useValue: {registerAccount}},
                {provide: NotificationService, useValue: {showError, showSuccess: () => undefined}}
            ]
        }).compileComponents();

        fixture = TestBed.createComponent(RegisterComponent);
        component = fixture.componentInstance;
        fixture.detectChanges();
        await fixture.whenStable();
    });

    it('does not send the claim when the number of bus lines is missing', () => {
        component.form.setValue({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: null,
            website: '',
            captcha: null
        });

        component.register();

        expect(registerAccount).not.toHaveBeenCalled();
        expect(showError).toHaveBeenCalled();
        expect(component.registered).toBeFalse();
    });

    it('does not send the claim when captcha is missing', () => {
        component.form.setValue({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captcha: null
        });

        component.register();

        expect(registerAccount).not.toHaveBeenCalled();
        expect(showError).toHaveBeenCalledWith('Potwierdź, że nie jesteś robotem');
        expect(component.registered).toBeFalse();
    });

    it('sends the claim and shows the confirmation notice', () => {
        component.form.setValue({
            entityName: '  Gmina Przykład  ',
            countryCode: 'PL',
            taxNumber: '1234567890',
            email: '  Biuro@Gmina.pl ',
            phoneDialCode: '48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captcha: null
        });
        component.form.controls.captcha.setValue('captcha-token');

        component.register();

        expect(registerAccount).toHaveBeenCalledWith({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captchaToken: 'captcha-token'
        });
        expect(component.registered).toBeTrue();
        expect(component.confirmationTime).toBe('10:00');
    });

    it('counts the confirmation link down', fakeAsync(() => {
        component.form.setValue({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captcha: null
        });
        component.form.controls.captcha.setValue('captcha-token');

        component.register();
        tick(1000);

        expect(component.confirmationTime).toBe('09:59');
        fixture.destroy();
    }));

    it('explains that the email is already registered', () => {
        registerAccount.and.returnValue(throwError(() => new HttpErrorResponse({
            status: 400,
            error: {errorCode: 'ERROR:202611221640', message: 'taken'}
        })));
        component.form.setValue({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captcha: null
        });
        component.form.controls.captcha.setValue('captcha-token');

        component.register();

        expect(showError).toHaveBeenCalledWith('Konto z tym adresem email już istnieje');
        expect(captchaReset).toHaveBeenCalled();
        expect(component.registered).toBeFalse();
    });

    it('explains that captcha was rejected', () => {
        registerAccount.and.returnValue(throwError(() => new HttpErrorResponse({
            status: 400,
            error: {errorCode: 'ERROR:202612092333', message: 'rejected'}
        })));
        component.form.setValue({
            entityName: 'Gmina Przykład',
            countryCode: 'pl',
            taxNumber: '1234567890',
            email: 'biuro@gmina.pl',
            phoneDialCode: '+48',
            phone: '123456789',
            busLineCount: 12,
            website: '',
            captcha: null
        });
        component.form.controls.captcha.setValue('captcha-token');

        component.register();

        expect(showError).toHaveBeenCalledWith('Weryfikacja captcha nie powiodła się. Spróbuj ponownie.');
        expect(component.registered).toBeFalse();
    });
});
