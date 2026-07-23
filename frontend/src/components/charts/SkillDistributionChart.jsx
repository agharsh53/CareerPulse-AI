import './chartSetup';
import { Bar } from 'react-chartjs-2';
import { Box, Paper, Typography } from '@mui/material';

/**
 * @param {{data: Array<{skill: string, count: number}>}} props
 */
export function SkillDistributionChart({ data }) {
  const hasData = data && data.length > 0;
  // Show the top skills only — a long tail of single-mention skills
  // would make the bars unreadable.
  const top = hasData ? data.slice(0, 10) : [];

  const chartData = {
    labels: top.map((d) => d.skill),
    datasets: [
      {
        label: 'Resumes mentioning this skill',
        data: top.map((d) => d.count),
        backgroundColor: '#F59E0B',
        borderRadius: 4,
        maxBarThickness: 18,
      },
    ],
  };

  const options = {
    indexAxis: 'y',
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: {
      x: { beginAtZero: true, ticks: { precision: 0 } },
      y: { grid: { display: false } },
    },
  };

  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3, height: '100%' }}>
      <Typography variant="subtitle1" fontWeight={600} sx={{ mb: 2 }}>
        Skill distribution
      </Typography>
      <Box sx={{ height: 260 }}>
        {hasData ? (
          <Bar data={chartData} options={options} />
        ) : (
          <Box sx={{ display: 'flex', alignItems: 'center', justifyContent: 'center', height: '100%' }}>
            <Typography variant="body2" color="text.secondary">
              Upload and analyze a resume to see your skills here.
            </Typography>
          </Box>
        )}
      </Box>
    </Paper>
  );
}
