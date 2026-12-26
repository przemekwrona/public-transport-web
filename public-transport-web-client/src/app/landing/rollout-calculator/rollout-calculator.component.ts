import {ChangeDetectionStrategy, Component, Input} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {Slider} from 'primeng/slider';
import {estimateRollout, formatHours, RolloutEstimate} from './estimate';

@Component({
    selector: 'app-rollout-calculator',
    imports: [FormsModule, Slider],
    templateUrl: './rollout-calculator.component.html',
    styleUrl: './rollout-calculator.component.scss',
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: true
})
export class RolloutCalculatorComponent {

    @Input() contactTarget = 'contact';

    lines = 8;
    linesDraft = '8';

    get estimate(): RolloutEstimate {
        return estimateRollout(this.lines);
    }

    get calculatorText(): string {
        const estimate = this.estimate;
        return `${estimate.lines} linii. Około ${estimate.days} dni do Google Maps. Zaoszczędzony czas: ${formatHours(estimate.savedHours)}.`;
    }

    hours(value: number): string {
        return formatHours(value);
    }

    onLinesDraft(value: string): void {
        this.linesDraft = value;
        if (!/^\d+$/.test(value)) {
            return;
        }
        const next = Number(value);
        if (next >= 1 && next <= 30) {
            this.lines = next;
        }
    }

    onLinesBlur(): void {
        this.linesDraft = String(this.lines);
    }

    onLinesSlider(value: number | null): void {
        if (value === null) {
            return;
        }
        this.lines = value;
        this.linesDraft = String(value);
    }

    scrollToContact(event?: Event): void {
        event?.preventDefault();
        document.getElementById(this.contactTarget)?.scrollIntoView({behavior: 'smooth', block: 'start'});
    }
}
