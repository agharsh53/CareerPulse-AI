import { Box, Paper, Stack, Typography } from '@mui/material';

/**
 * @param {{label: string, value: string|number, icon: React.ElementType, accent?: 'brand'|'amber', hint?: string}} props
 */
export function StatCard({ label, value, icon: Icon, accent = 'brand', hint }) {
  const accentColor = accent === 'amber' ? '#F59E0B' : '#0EA5A4';
  const accentBg = accent === 'amber' ? 'rgba(245,158,11,0.12)' : 'rgba(14,165,164,0.12)';

  return (
    <Paper
      variant="outlined"
      sx={{
        p: 2.5,
        borderRadius: 3,
        display: 'flex',
        flexDirection: 'column',
        gap: 1.5,
        height: '100%',
      }}
    >
      <Stack direction="row" alignItems="center" justifyContent="space-between">
        <Typography variant="body2" color="text.secondary" fontWeight={500}>
          {label}
        </Typography>
        {Icon && (
          <Box
            sx={{
              width: 34,
              height: 34,
              borderRadius: 2,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              bgcolor: accentBg,
              color: accentColor,
            }}
          >
            <Icon fontSize="small" />
          </Box>
        )}
      </Stack>
      <Typography variant="h4" fontWeight={600}>
        {value}
      </Typography>
      {hint && (
        <Typography variant="caption" color="text.secondary">
          {hint}
        </Typography>
      )}
    </Paper>
  );
}
