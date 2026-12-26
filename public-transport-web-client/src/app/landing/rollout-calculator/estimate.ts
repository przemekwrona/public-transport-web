export type RolloutEstimate = {
    lines: number;
    days: number;
    manualHours: number;
    reviewHours: number;
    savedHours: number;
};

export function formatHours(value: number): string {
    const totalMinutes = Math.round(value * 60);
    const hours = Math.floor(totalMinutes / 60);
    const minutes = totalMinutes % 60;
    if (hours === 0) {
        return `${minutes}min`;
    }
    if (minutes === 0) {
        return `${hours}h`;
    }
    return `${hours}h ${minutes}min`;
}

// 2 start days + 3 hours per line, rounded to a full day, minimum 3 days.
// Manual stop-board update: 2.5 h per line. PDF review and export: 0.4 h per line.
export function estimateRollout(lines: number): RolloutEstimate {
    const clamped = Math.min(30, Math.max(1, Math.round(lines)));
    const days = Math.max(3, Math.round((48 + clamped * 3) / 24));
    const manualHours = (clamped * 25) / 10;
    const reviewHours = (clamped * 4) / 10;
    const savedHours = (clamped * 21) / 10;
    return {lines: clamped, days, manualHours, reviewHours, savedHours};
}
