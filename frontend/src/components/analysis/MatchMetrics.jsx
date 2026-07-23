import { Box, LinearProgress, Paper, Stack, Typography } from '@mui/material';

const METRICS = [
  { key: 'skillMatchPercent', label: 'Skill match' },
  { key: 'keywordMatchPercent', label: 'Keyword match' },
  { key: 'experienceMatchPercent', label: 'Experience match' },
  { key: 'interviewProbability', label: 'Interview probability' },
];

/**
 * Only rendered when an analysis was run against a job description
 * (Phase 8) — all four fields are null on a plain analysis. This is
 * where "Keyword Match" from the Phase 15 spec lives.
 * @param {{analysis: object}} props
 */
export function MatchMetrics({ analysis }) {
  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3 }}>
      <Typography variant="subtitle1" fontWeight={600} sx={{ mb: 0.5 }}>
        Match against: {analysis.jobTitle || 'this job description'}
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 2.5 }}>
        How well this resume lines up with the role you matched it against.
      </Typography>

      <Stack spacing={2.5}>
        {METRICS.map(({ key, label }) => {
          const value = analysis[key];
          if (value == null) return null;
          return (
            <Box key={key}>
              <Stack direction="row" justifyContent="space-between" sx={{ mb: 0.5 }}>
                <Typography variant="body2" fontWeight={500}>
                  {label}
                </Typography>
                <Typography variant="body2" color="text.secondary">
                  {Math.round(value)}%
                </Typography>
              </Stack>
              <LinearProgress
                variant="determinate"
                value={Math.max(0, Math.min(100, value))}
                sx={{ height: 8, borderRadius: 1 }}
              />
            </Box>
          );
        })}
      </Stack>
    </Paper>
  );
}
