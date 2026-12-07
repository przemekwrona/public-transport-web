import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideRouter} from '@angular/router';
import {TranslocoTestingModule} from '@jsverse/transloco';
import {of} from 'rxjs';
import {LoginService} from '../login.service';
import {SigninComponent} from './signin.component';

describe('SigninComponent', () => {
    let component: SigninComponent;
    let fixture: ComponentFixture<SigninComponent>;

    beforeEach(async () => {
        await TestBed.configureTestingModule({
            imports: [
                SigninComponent,
                TranslocoTestingModule.forRoot({
                    langs: {pl: {'signin.header': 'Logowanie do Systemu'}},
                    translocoConfig: {availableLangs: ['pl'], defaultLang: 'pl'}
                })
            ],
            providers: [
                provideRouter([]),
                {provide: LoginService, useValue: {login: () => of({})}}
            ]
        }).compileComponents();

        fixture = TestBed.createComponent(SigninComponent);
        component = fixture.componentInstance;
        fixture.detectChanges();
    });

    it('should create', () => {
        expect(component).toBeTruthy();
    });
});
