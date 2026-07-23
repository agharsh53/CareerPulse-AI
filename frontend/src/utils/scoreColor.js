// Shared ATS-score-to-color mapping. Originally lived only in
// RecentAnalysesList (Phase 13); pulled out here now that the
// Phase 15 result page needs the exact same thresholds for its gauge.

export function scoreColorKey(score) {
  if (score >= 80) return 'success';
  if (score >= 60) return 'warning';
  return 'error';
}

export function scoreColorHex(score) {
  if (score >= 80) return '#16A34A';
  if (score >= 60) return '#F59E0B';
  return '#DC2626';
}
