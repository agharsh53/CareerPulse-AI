import { useState } from 'react';
import { Alert, Box, Button, Collapse, Paper, Stack, TextField, Typography } from '@mui/material';
import WorkOutlineRoundedIcon from '@mui/icons-material/WorkOutlineRounded';

/**
 * @param {{onSubmit: (data: {jobTitle: string, descriptionText: string}) => Promise<void>, isSubmitting: boolean}} props
 */
export function JobMatchForm({ onSubmit, isSubmitting }) {
  const [expanded, setExpanded] = useState(false);
  const [jobTitle, setJobTitle] = useState('');
  const [descriptionText, setDescriptionText] = useState('');
  const [error, setError] = useState(null);

  async function handleSubmit(e) {
    e.preventDefault();
    if (descriptionText.trim().length < 50) {
      setError('Paste the full job description — it looks too short to match against.');
      return;
    }
    setError(null);
    try {
      await onSubmit({ jobTitle, descriptionText });
    } catch (err) {
      setError(err.response?.data?.message || 'Could not run the match. Please try again.');
    }
  }

  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3 }}>
      <Stack
        direction="row"
        justifyContent="space-between"
        alignItems="center"
        sx={{ cursor: 'pointer' }}
        onClick={() => setExpanded((v) => !v)}
      >
        <Stack direction="row" spacing={1} alignItems="center">
          <WorkOutlineRoundedIcon fontSize="small" color="primary" />
          <Typography variant="subtitle1" fontWeight={600}>
            Match against a job description
          </Typography>
        </Stack>
        <Button size="small">{expanded ? 'Close' : 'Add job description'}</Button>
      </Stack>

      <Collapse in={expanded}>
        <Box component="form" onSubmit={handleSubmit} sx={{ mt: 2.5 }}>
          <Stack spacing={2}>
            {error && <Alert severity="error">{error}</Alert>}
            <TextField
              label="Job title (optional)"
              value={jobTitle}
              onChange={(e) => setJobTitle(e.target.value)}
              fullWidth
              size="small"
            />
            <TextField
              label="Job description"
              value={descriptionText}
              onChange={(e) => setDescriptionText(e.target.value)}
              fullWidth
              multiline
              minRows={5}
              placeholder="Paste the full job listing here…"
            />
            <Button type="submit" variant="contained" disabled={isSubmitting} sx={{ alignSelf: 'flex-start' }}>
              {isSubmitting ? 'Matching…' : 'Run match'}
            </Button>
          </Stack>
        </Box>
      </Collapse>
    </Paper>
  );
}
