import { useEffect, useState } from 'react';
import { Alert, Box, CircularProgress, Grid, Typography } from '@mui/material';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import TrendingUpRoundedIcon from '@mui/icons-material/TrendingUpRounded';
import EmojiEventsRoundedIcon from '@mui/icons-material/EmojiEventsRounded';
import { fetchDashboardSummary, fetchDashboardCharts } from '../../api/dashboardApi';
import { StatCard } from '../../components/StatCard';
import { RecentAnalysesList } from '../../components/RecentAnalysesList';
import { MonthlyAnalysisChart } from '../../components/charts/MonthlyAnalysisChart';
import { SkillDistributionChart } from '../../components/charts/SkillDistributionChart';
import { useAuth } from '../../hooks/useAuth';

export default function DashboardPage() {
  const { user } = useAuth();
  const [summary, setSummary] = useState(null);
  const [charts, setCharts] = useState(null);
  const [error, setError] = useState(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    let cancelled = false;

    async function load() {
      setIsLoading(true);
      setError(null);
      try {
        const [summaryRes, chartsRes] = await Promise.all([
          fetchDashboardSummary(),
          fetchDashboardCharts(),
        ]);
        if (!cancelled) {
          setSummary(summaryRes);
          setCharts(chartsRes);
        }
      } catch {
        if (!cancelled) {
          setError("Couldn't load your dashboard right now. Please try again in a moment.");
        }
      } finally {
        if (!cancelled) setIsLoading(false);
      }
    }

    load();
    return () => {
      cancelled = true;
    };
  }, []);

  if (isLoading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (error) {
    return <Alert severity="error">{error}</Alert>;
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} sx={{ mb: 0.5 }}>
        Welcome back, {user?.name?.split(' ')[0] || 'there'}
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        Here's how your resumes are performing.
      </Typography>

      <Grid container spacing={2.5} sx={{ mb: 2.5 }}>
        <Grid item xs={12} sm={4}>
          <StatCard label="Total resumes" value={summary.totalResumes} icon={DescriptionRoundedIcon} />
        </Grid>
        <Grid item xs={12} sm={4}>
          <StatCard
            label="Average ATS score"
            value={summary.averageAtsScore ?? '—'}
            icon={TrendingUpRoundedIcon}
          />
        </Grid>
        <Grid item xs={12} sm={4}>
          <StatCard
            label="Highest ATS score"
            value={summary.highestAtsScore ?? '—'}
            icon={EmojiEventsRoundedIcon}
            accent="amber"
          />
        </Grid>
      </Grid>

      <Grid container spacing={2.5} sx={{ mb: 2.5 }}>
        <Grid item xs={12} md={7}>
          <MonthlyAnalysisChart data={charts?.monthlyAnalysisChart} />
        </Grid>
        <Grid item xs={12} md={5}>
          <SkillDistributionChart data={charts?.skillDistribution} />
        </Grid>
      </Grid>

      <RecentAnalysesList analyses={summary.recentAnalyses} />
    </Box>
  );
}
