import {ChangeDetectionStrategy, Component} from '@angular/core';
import {HttpErrorResponse} from '@angular/common/http';
import {FormBuilder, ReactiveFormsModule, Validators} from '@angular/forms';
import {ActivatedRoute, RouterLink} from '@angular/router';
import {TranslocoPipe, TranslocoService} from '@jsverse/transloco';
import {ButtonDirective} from 'primeng/button';
import {Fluid} from 'primeng/fluid';
import {Message} from 'primeng/message';
import {Password} from 'primeng/password';
import {ErrorResponse, RegistrationService} from '../../generated/public-transport-api';
import {NotificationService} from '../../shared/notification.service';
import {AuthBrandComponent} from '../auth-brand.component';
import {passwordPolicy} from './register-password.validator';

@Component({
    selector: 'app-register-password',
    imports: [
        ReactiveFormsModule,
        RouterLink,
        AuthBrandComponent,
        TranslocoPipe,
        ButtonDirective,
        Fluid,
        Message,
        Password
    ],
    templateUrl: './register-password.component.html',
    styleUrl: './register.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true
})
export class RegisterPasswordComponent {

    public readonly token: string;
    public saving = false;
    public submitted = false;
    public created = false;
    public readonly form;

    constructor(
        route: ActivatedRoute,
        formBuilder: FormBuilder,
        private registrationService: RegistrationService,
        private notificationService: NotificationService,
        private transloco: TranslocoService
    ) {
        this.token = route.snapshot.queryParamMap.get('token') ?? '';
        this.form = formBuilder.nonNullable.group({
            password: ['', [Validators.required, passwordPolicy()]],
            repeatedPassword: ['', Validators.required]
        });
    }

    public save(): void {
        this.submitted = true;
        this.form.markAllAsTouched();
        if (!this.token || this.form.invalid || this.mismatch()) {
            this.notificationService.showError(this.transloco.translate('register.invalid'));
            return;
        }
        if (this.saving) {
            return;
        }
        this.saving = true;
        this.registrationService.setRegisterAccountPassword({
            token: this.token,
            password: this.form.controls.password.value,
            repeatedPassword: this.form.controls.repeatedPassword.value
        }).subscribe({
            next: status => {
                this.saving = false;
                if (!status) {
                    this.notificationService.showError(this.transloco.translate('register.password.failed'));
                    return;
                }
                this.created = true;
            },
            error: (response: HttpErrorResponse) => {
                this.saving = false;
                this.notificationService.showError(this.passwordError(response));
            },
            complete: () => {
                if (!this.created && this.saving) {
                    this.saving = false;
                    this.notificationService.showError(this.transloco.translate('register.password.failed'));
                }
            }
        });
    }

    public invalid(controlName: 'password' | 'repeatedPassword'): boolean {
        return this.submitted && this.form.controls[controlName].invalid;
    }

    public mismatch(): boolean {
        const password = this.form.controls.password.value;
        const repeated = this.form.controls.repeatedPassword.value;
        return this.submitted && !!repeated && password !== repeated;
    }

    private passwordError(response: HttpErrorResponse): string {
        const payload = response.error as ErrorResponse | undefined;
        if (payload?.errorCode === 'ERROR:202611221640') {
            return this.transloco.translate('register.password.taken');
        }
        if (payload?.errorCode === 'ERROR:202611281249') {
            return this.transloco.translate('register.password.agencyExists');
        }
        if (payload?.errorCode === 'ERROR:202611272330' || payload?.errorCode === 'ERROR:202611272331') {
            return this.transloco.translate('register.confirm.invalid');
        }
        return this.transloco.translate('register.password.failed');
    }
}
