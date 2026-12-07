import {ChangeDetectionStrategy, Component} from '@angular/core';
import {RouterLink} from '@angular/router';

@Component({
    selector: 'app-auth-brand',
    imports: [RouterLink],
    template: `
        <a routerLink="/company" class="flex justify-center text-lg font-bold tracking-widest text-gray-900 no-underline">
            NASTĘPNA STACJA
        </a>
    `,
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true
})
export class AuthBrandComponent {
}
