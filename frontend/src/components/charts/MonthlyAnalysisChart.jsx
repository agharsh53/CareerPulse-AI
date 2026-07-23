import './chartSetup';
import { Line } from 'react-chartjs-2';
import { Box, Paper, Typography } from '@mui/material';

function formatMonthLabel(monthStr) {
  // "2026-07" -> "Jul"
  const [year, month] = monthStr.split('-');
  const date = new Date(Number(year), Number(month) - 1, 1);
  return date.toLocaleDateString(undefined, { month: 'short' });
}

/**
 * @param {{data: Array<{month: string, count: number}>}} props
 */
export function MonthlyAnalysisChart({ data }) {
  const hasData = data && data.length > 0;

  const chartData = {
    labels: hasData ? data.map((d) => formatMonthLabel(d.month)) : [],
    datasets: [
      {
        label: 'Analyses',
        data: hasData ? data.map((d) => d.count) : [],
        borderColor: '#0EA5A4',
        backgroundColor: 'rgba(14,165,164,0.12)',
        fill: true,
        tension: 0.35,
        pointRadius: 3,
        pointBackgroundColor: '#0EA5A4',
      },
    ],
  };

  const options = {
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: {
      y: { beginAtZero: true, ticks: { precision: 0 } },
      x: { grid: { display: false } },
    },
  };

  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3, height: '100%' }}>
      <Typography variant="subtitle1" fontWeight={600} sx={{ mb: 2 }}>
        Analyses over time
      </Typography>
      <Box sx={{ height: 260 }}>
        {hasData ? (
          <Line data={chartData} options={options} />
        ) : (
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', height: '100%' }}>
            <Typography variant="body2" color="text.secondary">
              Run your first analysis to see this chart fill in.
            </Typography>
          </Box>
        )}
      </Box>
    </Paper>
  );
}
