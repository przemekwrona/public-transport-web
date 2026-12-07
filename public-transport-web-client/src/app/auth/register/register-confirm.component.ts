import {ChangeDetectionStrategy, Component, DestroyRef} from '@angular/core';
import {takeUntilDestroyed} from '@angular/core/rxjs-interop';
import {ActivatedRoute, Router, RouterLink} from '@angular/router';
import {TranslocoPipe} from '@jsverse/transloco';
import {RegistrationService} from '../../generated/public-transport-api';
import {AuthBrandComponent} from '../auth-brand.component';

@Component({
    selector: 'app-register-confirm',
    imports: [RouterLink, TranslocoPipe, AuthBrandComponent],
    templateUrl: './register-confirm.component.html',
    styleUrl: './register.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true
})
export class RegisterConfirmComponent {

    public failed = false;

    constructor(
        route: ActivatedRoute,
        private router: Router,
        registrationService: RegistrationService,
        destroyRef: DestroyRef
    ) {
        const token = route.snapshot.queryParamMap.get('token') ?? '';
        if (!token) {
            this.failed = true;
            return;
        }
        let accepted = false;
        registrationService.confirmRegisterAccount({token}).pipe(takeUntilDestroyed(destroyRef)).subscribe({
            next: response => {
                const passwordToken = response?.token ?? '';
                if (!passwordToken) {
                    this.failed = true;
                    return;
                }
                accepted = true;
                this.router.navigate(['/register/password'], {
                    queryParams: {token: passwordToken},
                    replaceUrl: true
                });
            },
            error: () => {
                this.failed = true;
            },
            complete: () => {
                if (!accepted) {
                    this.failed = true;
                }
            }
        });
    }
}
