import {ComponentFixture, TestBed} from '@angular/core/testing';
import {provideNoopAnimations} from '@angular/platform-browser/animations';
import {RolloutCalculatorComponent} from './rollout-calculator.component';

describe('RolloutCalculatorComponent', () => {
    let fixture: ComponentFixture<RolloutCalculatorComponent>;
    let component: RolloutCalculatorComponent;

    beforeEach(async () => {
        await TestBed.configureTestingModule({
            imports: [RolloutCalculatorComponent],
            providers: [provideNoopAnimations()]
        }).compileComponents();

        fixture = TestBed.createComponent(RolloutCalculatorComponent);
        component = fixture.componentInstance;
        fixture.detectChanges();
    });

    it('should create', () => {
        expect(component).toBeTruthy();
    });

    it('shows the estimate for 8 lines', () => {
        const text = fixture.nativeElement.textContent as string;
        expect(text).toContain('Ile trwa publikacja i ile godzin wraca przy aktualizacji');
        expect(text).toContain('8 linii. Około 3 dni do Google Maps.');
        expect(text).toContain('16h 48min');
        expect(text).toContain('3 h na każdą linię');
    });

    it('recalculates after a slider change', () => {
        component.onLinesSlider(12);
        fixture.detectChanges();

        expect(component.lines).toBe(12);
        expect(component.linesDraft).toBe('12');
        expect(component.estimate.days).toBe(4);
        expect(fixture.nativeElement.textContent).toContain('12 linii. Około 4 dni do Google Maps.');
    });

    it('accepts a line count from the input and rejects a value outside the range', () => {
        component.onLinesDraft('3');
        expect(component.lines).toBe(3);

        component.onLinesDraft('99');
        expect(component.lines).toBe(3);

        component.onLinesBlur();
        expect(component.linesDraft).toBe('3');
    });
});
