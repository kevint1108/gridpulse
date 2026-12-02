import type { Alert, AlertSeverity } from '../../types/grid';

/** Lower rank is shown first. Record <> force a rank for every severity. */
const SEVERITY_RANK: Record<AlertSeverity, number> = {
    CRITICAL: 0,
    WARNING: 1,
};

/**
 * Most urgen first: CRITICAL before WARNING; within the same severity, newest first.
 * Returns a new array. The input is never mutated.
 */
export function sortAlerts(alerts: readonly Alert[]): readonly Alert[] {
    return [...alerts].sort(
        (a, b) =>
            SEVERITY_RANK[a.severity] - SEVERITY_RANK[b.severity] ||
            Date.parse(b.raisedAt) - Date.parse(a.raisedAt),
    );
}