import {AbstractControl, ValidatorFn, Validators} from '@angular/forms';

export function passwordPolicy(): ValidatorFn {
    return (control: AbstractControl) => {
        const value = String(control.value ?? '');
        if (!value) {
            return null;
        }
        return /^(?=.*[A-Za-z])(?=.*\d).{8,72}$/.test(value) ? null : {password: true};
    };
}

export function requiredText(): ValidatorFn {
    return (control: AbstractControl) => String(control.value ?? '').trim() ? null : {required: true};
}

export function emailAddress(): ValidatorFn {
    return (control: AbstractControl) => {
        const value = String(control.value ?? '').trim();
        if (!value) {
            return null;
        }
        return Validators.email({value} as AbstractControl);
    };
}

export function taxNumberValidator(): ValidatorFn {
    return (control: AbstractControl) => {
        const value = String(control.value ?? '').replace(/\s+/g, '');
        if (!value) {
            return null;
        }
        const country = String(control.parent?.get('countryCode')?.value ?? 'pl').trim().toLowerCase();
        if (country === 'pl') {
            return /^\d{10}$/.test(value) ? null : {taxNumber: true};
        }
        return /^[A-Za-z0-9]{1,10}$/.test(value) ? null : {taxNumber: true};
    };
}
