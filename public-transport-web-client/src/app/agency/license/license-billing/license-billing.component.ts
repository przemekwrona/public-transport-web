import {ChangeDetectionStrategy, Component, EventEmitter, Input, Output} from '@angular/core';
import {TranslocoPipe} from '@jsverse/transloco';

export type LicenseBilling = 'monthly' | 'yearly';

@Component({
    selector: 'app-license-billing',
    imports: [TranslocoPipe],
    templateUrl: './license-billing.component.html',
    changeDetection: ChangeDetectionStrategy.Eager
})
export class LicenseBillingComponent {

    @Input() public billing: LicenseBilling = 'monthly';
    @Input() public savings: number | null = null;
    @Output() public billingChange = new EventEmitter<LicenseBilling>();

    public select(billing: LicenseBilling): void {
        this.billingChange.emit(billing);
    }

}
