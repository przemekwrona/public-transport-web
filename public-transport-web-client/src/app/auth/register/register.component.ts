import {ChangeDetectionStrategy, Component, DestroyRef, ViewChild} from '@angular/core';
import {HttpErrorResponse} from '@angular/common/http';
import {NgTemplateOutlet} from '@angular/common';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';
import {FormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {TranslocoPipe, TranslocoService} from '@jsverse/transloco';
import {RECAPTCHA_LOADER_OPTIONS, RecaptchaComponent, RecaptchaFormsModule, RecaptchaLoaderService, RecaptchaModule} from 'ng-recaptcha-2';
import {ButtonDirective} from 'primeng/button';
import {Fluid} from 'primeng/fluid';
import {InputText} from 'primeng/inputtext';
import {Message} from 'primeng/message';
import {Select} from 'primeng/select';
import {environment} from '../../../environments/environment';
import {ErrorResponse, RegisterAccountClaimRequest, RegistrationService} from '../../generated/public-transport-api';
import {NotificationService} from '../../shared/notification.service';
import {AuthBrandComponent} from '../auth-brand.component';
import {emailAddress, requiredText, taxNumberValidator} from './register-password.validator';

const MAX_ENTITY_NAME_LENGTH = 255;
const CONFIRMATION_SECONDS = 10 * 60;

@Component({
    selector: 'app-register',
    imports: [
        ReactiveFormsModule,
        RouterLink,
        AuthBrandComponent,
        NgTemplateOutlet,
        TranslocoPipe,
        ButtonDirective,
        Fluid,
        InputText,
        Message,
        Select,
        RecaptchaModule,
        RecaptchaFormsModule
    ],
    templateUrl: './register.component.html',
    styleUrl: './register.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true,
    providers: [
        {
            provide: RECAPTCHA_LOADER_OPTIONS,
            useFactory: (transloco: TranslocoService) => ({
                onBeforeLoad(url: URL) {
                    url.searchParams.set('hl', transloco.getActiveLang() === 'en' ? 'en' : 'pl');
                    return {url};
                }
            }),
            deps: [TranslocoService]
        },
        RecaptchaLoaderService
    ]
})
export class RegisterComponent {

    public saving = false;
    public submitted = false;
    public registered = false;
    public confirmationSeconds = CONFIRMATION_SECONDS;
    public readonly siteKey = environment.recaptchaSiteKey;
    public readonly countries = [{code: 'pl', label: 'PL'}];
    public readonly dialCodes = [{code: '+48', label: '+48'}];
    public readonly form;
    @ViewChild('captcha')
    private captcha?: RecaptchaComponent;
    private confirmationEndsAt = 0;
    private confirmationTimer: ReturnType<typeof setInterval> | null = null;

    constructor(
        formBuilder: FormBuilder,
        private registrationService: RegistrationService,
        private notificationService: NotificationService,
        private transloco: TranslocoService,
        destroyRef: DestroyRef
    ) {
        this.form = formBuilder.group({
            entityName: ['', [requiredText(), Validators.maxLength(MAX_ENTITY_NAME_LENGTH)]],
            countryCode: ['pl', Validators.required],
            taxNumber: ['', [requiredText(), taxNumberValidator()]],
            email: ['', [requiredText(), emailAddress(), Validators.maxLength(254)]],
            phoneDialCode: ['+48', Validators.required],
            phone: ['', [requiredText(), Validators.pattern(/^[0-9]{6,15}$/)]],
            busLineCount: [null, [Validators.required, Validators.min(0), Validators.max(9999), Validators.pattern(/^\d+$/)]],
            website: [''],
            captcha: [null as string | null, Validators.required]
        });
        this.form.controls.countryCode.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => {
            this.form.controls.taxNumber.updateValueAndValidity();
        });
        destroyRef.onDestroy(() => this.stopConfirmationCountdown());
    }

    public get confirmationTime(): string {
        const minutes = Math.floor(this.confirmationSeconds / 60);
        const seconds = this.confirmationSeconds % 60;
        return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
    }

    public register(): void {
        this.submitted = true;
        this.form.markAllAsTouched();
        if (this.form.invalid) {
            const message = this.captchaMissing() && this.detailsValid()
                ? 'register.captcha.required'
                : 'register.invalid';
            this.notificationService.showError(this.transloco.translate(message));
            return;
        }
        if (this.saving) {
            return;
        }
        const request: RegisterAccountClaimRequest = {
            entityName: this.form.controls.entityName.value?.trim() ?? '',
            countryCode: (this.form.controls.countryCode.value ?? 'pl').trim().toLowerCase(),
            taxNumber: (this.form.controls.taxNumber.value ?? '').replace(/\s+/g, ''),
            email: this.form.controls.email.value?.trim().toLowerCase() ?? '',
            phoneDialCode: this.dialCode(this.form.controls.phoneDialCode.value),
            phone: (this.form.controls.phone.value ?? '').replace(/\s+/g, ''),
            busLineCount: Number(this.form.controls.busLineCount.value),
            website: this.form.controls.website.value ?? '',
            captchaToken: this.form.controls.captcha.value ?? ''
        };
        this.saving = true;
        this.registrationService.registerAccount(request).subscribe({
            next: () => {
                this.saving = false;
                this.startConfirmationCountdown();
                this.registered = true;
            },
            error: (response: HttpErrorResponse) => {
                this.saving = false;
                this.resetCaptcha();
                this.notificationService.showError(this.registrationError(response));
            }
        });
    }

    private startConfirmationCountdown(): void {
        this.stopConfirmationCountdown();
        this.confirmationEndsAt = Date.now() + CONFIRMATION_SECONDS * 1000;
        this.confirmationSeconds = CONFIRMATION_SECONDS;
        this.confirmationTimer = setInterval(() => {
            const remaining = Math.max(0, Math.ceil((this.confirmationEndsAt - Date.now()) / 1000));
            this.confirmationSeconds = remaining;
            if (remaining === 0) {
                this.stopConfirmationCountdown();
            }
        }, 1000);
    }

    private stopConfirmationCountdown(): void {
        if (this.confirmationTimer !== null) {
            clearInterval(this.confirmationTimer);
            this.confirmationTimer = null;
        }
    }

    public captchaMissing(): boolean {
        return this.submitted && this.form.controls.captcha.invalid;
    }

    public invalid(controlName: 'entityName' | 'countryCode' | 'taxNumber' | 'email' | 'phoneDialCode' | 'phone' | 'busLineCount'): boolean {
        const control = this.form.controls[controlName];
        return this.submitted && control.invalid;
    }

    public hasError(controlName: 'entityName' | 'countryCode' | 'taxNumber' | 'email' | 'phoneDialCode' | 'phone' | 'busLineCount', errorName: string): boolean {
        return this.invalid(controlName) && !!this.form.controls[controlName].errors?.[errorName];
    }

    private dialCode(value: string | null): string {
        const dialCode = (value ?? '').trim().replace(/\s+/g, '');
        if (!dialCode) {
            return '';
        }
        return dialCode.startsWith('+') ? dialCode : `+${dialCode}`;
    }

    private registrationError(response: HttpErrorResponse): string {
        const payload = response.error as ErrorResponse | undefined;
        if (payload?.errorCode === 'ERROR:202611221640') {
            return this.transloco.translate('register.email.taken');
        }
        if (payload?.errorCode === 'ERROR:202611221641' || payload?.errorCode === 'ERROR:202611221642') {
            return this.transloco.translate('register.pending');
        }
        if (payload?.errorCode === 'ERROR:202612092333') {
            return this.transloco.translate('register.captcha.failed');
        }
        return this.transloco.translate('register.failed');
    }

    private detailsValid(): boolean {
        return this.form.controls.entityName.valid
            && this.form.controls.countryCode.valid
            && this.form.controls.taxNumber.valid
            && this.form.controls.email.valid
            && this.form.controls.phoneDialCode.valid
            && this.form.controls.phone.valid
            && this.form.controls.busLineCount.valid;
    }

    private resetCaptcha(): void {
        this.captcha?.reset();
        this.form.controls.captcha.setValue(null);
    }
}
