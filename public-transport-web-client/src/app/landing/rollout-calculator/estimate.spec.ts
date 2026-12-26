import {estimateRollout, formatHours} from './estimate';

describe('estimateRollout', () => {
    it('keeps a minimum of 3 days for one line', () => {
        expect(estimateRollout(1)).toEqual({
            lines: 1,
            days: 3,
            manualHours: 2.5,
            reviewHours: 0.4,
            savedHours: 2.1
        });
    });

    it('adds 3 hours per line and rounds to a full day', () => {
        expect(estimateRollout(8).days).toBe(3);
        expect(estimateRollout(8).savedHours).toBe(16.8);
        expect(estimateRollout(12).days).toBe(4);
    });

    it('clamps the line count to the 1-30 range', () => {
        expect(estimateRollout(0).lines).toBe(1);
        expect(estimateRollout(40).lines).toBe(30);
        expect(estimateRollout(30).days).toBe(6);
    });
});

describe('formatHours', () => {
    it('formats hours and minutes', () => {
        expect(formatHours(2.5)).toBe('2h 30min');
        expect(formatHours(0.4)).toBe('24min');
        expect(formatHours(16.8)).toBe('16h 48min');
        expect(formatHours(3)).toBe('3h');
    });
});
