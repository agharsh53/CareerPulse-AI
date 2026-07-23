import { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  Grid,
  Snackbar,
  Stack,
  Typography,
} from '@mui/material';
import ThumbUpOffAltRoundedIcon from '@mui/icons-material/ThumbUpOffAltRounded';
import ThumbDownOffAltRoundedIcon from '@mui/icons-material/ThumbDownOffAltRounded';
import RuleRoundedIcon from '@mui/icons-material/RuleRounded';
import FileDownloadRoundedIcon from '@mui/icons-material/FileDownloadRounded';
import { fetchAnalysis, matchJobDescription, downloadReport } from '../../api/analysisApi';
import { ScoreGauge } from '../../components/ScoreGauge';
import { BulletCard } from '../../components/analysis/BulletCard';
import { SuggestionsTabs } from '../../components/analysis/SuggestionsTabs';
import { MatchMetrics } from '../../components/analysis/MatchMetrics';
import { JobMatchForm } from '../../components/analysis/JobMatchForm';

export default function AnalysisResultPage() {
  const { analysisId } = useParams();
  const location = useLocation();
  const navigate = useNavigate();

  const [analysis, setAnalysis] = useState(
    location.state?.analysis?.analysisId === Number(analysisId) ? location.state.analysis : null,
  );
  const [resumeName, setResumeName] = useState(location.state?.resumeName || null);
  const [isLoading, setIsLoading] = useState(!analysis);
  const [error, setError] = useState(null);
  const [isMatching, setIsMatching] = useState(false);
  const [isDownloading, setIsDownloading] = useState(false);
  const [downloadError, setDownloadError] = useState(null);

  useEffect(() => {
    // If we already have the right analysis from navigation state (the
    // common case — arriving right after triggering it), skip the
    // fetch entirely. Otherwise (direct link, page refresh) load it.
    if (analysis?.analysisId === Number(analysisId)) return;

    let cancelled = false;
    setIsLoading(true);
    setError(null);
    setResumeName(location.state?.resumeName || null);
    fetchAnalysis(analysisId)
      .then((data) => !cancelled && setAnalysis(data))
      .catch(() => !cancelled && setError("Couldn't load this analysis. It may not exist or isn't yours."))
      .finally(() => !cancelled && setIsLoading(false));

    return () => {
      cancelled = true;
    };
  }, [analysisId]); // eslint-disable-line react-hooks/exhaustive-deps

  async function handleJobMatch({ jobTitle, descriptionText }) {
    setIsMatching(true);
    try {
      const result = await matchJobDescription(analysis.resumeId, { jobTitle, descriptionText });
      setIsMatching(false);
      navigate(`/analysis/${result.analysisId}`, { state: { analysis: result, resumeName } });
    } catch (err) {
      setIsMatching(false);
      throw err;
    }
  }

  async function handleDownload() {
    setIsDownloading(true);
    setDownloadError(null);
    try {
      await downloadReport(analysis.analysisId);
    } catch {
      setDownloadError("Couldn't generate the report. Please try again.");
    } finally {
      setIsDownloading(false);
    }
  }

  if (isLoading) {
    return (
      <Box sx={{ display: 'flex', justifyContent: 'center', py: 8 }}>
        <CircularProgress />
      </Box>
    );
  }

  if (error || !analysis) {
    return <Alert severity="error">{error || 'Analysis not found.'}</Alert>;
  }

  const hasMatchData = analysis.skillMatchPercent != null;

  return (
    <Box>
      <Stack
        direction={{ xs: 'column', sm: 'row' }}
        justifyContent="space-between"
        alignItems={{ xs: 'flex-start', sm: 'center' }}
        spacing={2}
        sx={{ mb: 3 }}
      >
        <Box>
          <Typography variant="h5" fontWeight={600}>
            Analysis result
          </Typography>
          <Typography variant="body2" color="text.secondary">
            {resumeName && <>{resumeName} · </>}
            {new Date(analysis.analyzedAt).toLocaleDateString(undefined, {
              month: 'long',
              day: 'numeric',
              year: 'numeric',
            })}
          </Typography>
        </Box>

        <Button
          variant="outlined"
          startIcon={isDownloading ? <CircularProgress size={16} /> : <FileDownloadRoundedIcon />}
          onClick={handleDownload}
          disabled={isDownloading}
        >
          {isDownloading ? 'Generating…' : 'Download report'}
        </Button>
      </Stack>

      <Snackbar
        open={Boolean(downloadError)}
        autoHideDuration={4000}
        onClose={() => setDownloadError(null)}
        message={downloadError}
      />

      <Grid container spacing={2.5} sx={{ mb: 2.5 }}>
        <Grid item xs={12} sm={4}>
          <Box
            sx={{
              border: '1px solid',
              borderColor: 'divider',
              borderRadius: 3,
              p: 2.5,
              height: '100%',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <ScoreGauge score={analysis.atsScore} label={hasMatchData ? 'ATS Compatibility' : 'ATS Score'} />
          </Box>
        </Grid>
        <Grid item xs={12} sm={8}>
          <BulletCard
            title="Missing skills"
            items={analysis.missingSkills}
            icon={RuleRoundedIcon}
            accentColor="#F59E0B"
          />
        </Grid>
      </Grid>

      <Grid container spacing={2.5} sx={{ mb: 2.5 }}>
        <Grid item xs={12} sm={6}>
          <BulletCard
            title="Strengths"
            items={analysis.strengths}
            icon={ThumbUpOffAltRoundedIcon}
            accentColor="#16A34A"
          />
        </Grid>
        <Grid item xs={12} sm={6}>
          <BulletCard
            title="Weaknesses"
            items={analysis.weaknesses}
            icon={ThumbDownOffAltRoundedIcon}
            accentColor="#DC2626"
          />
        </Grid>
      </Grid>

      <Box sx={{ mb: 2.5 }}>
        <SuggestionsTabs
          grammar={analysis.grammarSuggestions}
          formatting={analysis.formattingSuggestions}
          project={analysis.projectSuggestions}
          career={analysis.careerSuggestions}
        />
      </Box>

      {hasMatchData && (
        <Box sx={{ mb: 2.5 }}>
          <MatchMetrics analysis={analysis} />
        </Box>
      )}

      <JobMatchForm onSubmit={handleJobMatch} isSubmitting={isMatching} />
    </Box>
  );
}
