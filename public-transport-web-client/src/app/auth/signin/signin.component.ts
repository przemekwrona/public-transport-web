import {ChangeDetectionStrategy, Component} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Router, RouterLink} from '@angular/router';
import {TranslocoPipe} from '@jsverse/transloco';
import {ButtonDirective} from 'primeng/button';
import {Fluid} from 'primeng/fluid';
import {InputText} from 'primeng/inputtext';
import {Password} from 'primeng/password';
import {finalize, map, switchMap, timer} from 'rxjs';
import {LoginAppUserRequest, LoginAppUserResponse} from '../../generated/public-transport-api';
import {AuthBrandComponent} from '../auth-brand.component';
import {LoginService} from '../login.service';

@Component({
    selector: 'app-signin',
    imports: [
        FormsModule,
        RouterLink,
        AuthBrandComponent,
        TranslocoPipe,
        ButtonDirective,
        Fluid,
        InputText,
        Password
    ],
    templateUrl: './signin.component.html',
    styleUrl: './signin.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true
})
export class SigninComponent {

    public loginAppUserRequest: LoginAppUserRequest = {};
    public isLoggingIn = false;

    private readonly minimumEffectMs = 2000;
    private navigating = false;

    constructor(private authService: LoginService, private router: Router) {
    }

    public login(): void {
        if (this.isLoggingIn) {
            return;
        }

        this.isLoggingIn = true;
        const startedAt = Date.now();

        this.authService.login(this.loginAppUserRequest).pipe(
            switchMap((response: LoginAppUserResponse) => {
                const remaining = Math.max(0, this.minimumEffectMs - (Date.now() - startedAt));
                return timer(remaining).pipe(map(() => response));
            }),
            finalize(() => {
                if (!this.navigating) {
                    this.isLoggingIn = false;
                }
            })
        ).subscribe({
            next: () => {
                this.navigating = true;
                this.router.navigate(['/agency/profile']).then(navigated => {
                    if (!navigated) {
                        this.navigating = false;
                        this.isLoggingIn = false;
                    }
                }).catch(() => {
                    this.navigating = false;
                    this.isLoggingIn = false;
                });
            }
        });
    }
}
