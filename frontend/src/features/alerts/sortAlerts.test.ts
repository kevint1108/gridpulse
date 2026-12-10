import { describe, expect, it } from 'vitest';
import type { Alert } from '../../types/grid';
import { sortAlerts } from './sortAlerts';

function alert(id: string, severity: Alert['severity'], raisedAt: string): Alert {
  return { id, assetId: 'xfm-101', severity, message: 'test', raisedAt, acknowledged: false };
}

describe('sortAlerts', () => {
  const oldWarning = alert('w-old', 'WARNING', '2026-12-09T08:00:00Z');
  const newWarning = alert('w-new', 'WARNING', '2026-12-09T09:00:00Z');
  const oldCritical = alert('c-old', 'CRITICAL', '2026-12-09T07:00:00Z');
  const newCritical = alert('c-new', 'CRITICAL', '2026-12-09T10:00:00Z');

  it('puts CRITICAL before WARNING, even when the warning is newer', () => {
    const sorted = sortAlerts([newWarning, oldCritical]);
    expect(sorted.map((a) => a.id)).toEqual(['c-old', 'w-new']);
  });

  it('orders newest first within the same severity', () => {
    const sorted = sortAlerts([oldWarning, newCritical, newWarning, oldCritical]);
    expect(sorted.map((a) => a.id)).toEqual(['c-new', 'c-old', 'w-new', 'w-old']);
  });

  it('returns a new array and never mutates the input', () => {
    const input = [oldWarning, newCritical];
    const sorted = sortAlerts(input);
    expect(sorted).not.toBe(input);
    expect(input.map((a) => a.id)).toEqual(['w-old', 'c-new']);
  });

  it('handles an empty list', () => {
    expect(sortAlerts([])).toEqual([]);
  });
});
