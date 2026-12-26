import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideNoopAnimations} from '@angular/platform-browser/animations';
import {provideRouter} from '@angular/router';
import {GoogleAnalyticsService} from '../google-analytics.service';
import {LandingComponent} from './landing.component';
import {LandingModule} from './landing.module';

describe('LandingComponent', () => {
    let fixture: ComponentFixture<LandingComponent>;

    beforeEach(async () => {
        await TestBed.configureTestingModule({
            imports: [LandingModule],
            providers: [
                provideRouter([]),
                provideNoopAnimations(),
                {provide: GoogleAnalyticsService, useValue: {pageView: () => undefined}}
            ]
        }).compileComponents();

        fixture = TestBed.createComponent(LandingComponent);
        fixture.detectChanges();
    });

    it('should create', () => {
        expect(fixture.componentInstance).toBeTruthy();
    });

    it('shows the publication calculator', () => {
        expect(fixture.nativeElement.textContent).toContain('Ile trwa publikacja i ile godzin wraca przy aktualizacji');
        expect(fixture.nativeElement.querySelector('#calculator')).toBeTruthy();
        expect(fixture.nativeElement.querySelector('#contact')).toBeTruthy();
    });
});
