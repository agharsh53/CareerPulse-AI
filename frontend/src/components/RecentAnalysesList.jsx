import {
  Box,
  Chip,
  List,
  ListItemButton,
  ListItemText,
  Paper,
  Typography,
} from '@mui/material';
import InsertDriveFileRoundedIcon from '@mui/icons-material/InsertDriveFileRounded';
import { useNavigate } from 'react-router-dom';
import { scoreColorKey } from '../utils/scoreColor';

function formatDate(iso) {
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

/**
 * @param {{analyses: Array<{historyId: number, analysisId: number, resumeName: string, atsScore: number, createdAt: string}>}} props
 */
export function RecentAnalysesList({ analyses }) {
  const navigate = useNavigate();
  const hasData = analyses && analyses.length > 0;

  return (
    <Paper variant="outlined" sx={{ p: 2.5, borderRadius: 3 }}>
      <Typography variant="subtitle1" fontWeight={600} sx={{ mb: hasData ? 1 : 2 }}>
        Recent analyses
      </Typography>

      {hasData ? (
        <List disablePadding>
          {analyses.map((entry) => (
            <ListItemButton
              key={entry.historyId}
              onClick={() => navigate(`/analysis/${entry.analysisId}`, { state: { resumeName: entry.resumeName } })}
              sx={{
                py: 1.25,
                px: 1,
                borderRadius: 2,
                borderBottom: '1px solid',
                borderColor: 'divider',
                '&:last-of-type': { borderBottom: 'none' },
              }}
            >
              <Box sx={{ mr: 1.5, color: 'text.secondary', display: 'flex' }}>
                <InsertDriveFileRoundedIcon fontSize="small" />
              </Box>
              <ListItemText
                primary={entry.resumeName}
                secondary={formatDate(entry.createdAt)}
                primaryTypographyProps={{ fontWeight: 500, fontSize: 14 }}
                secondaryTypographyProps={{ fontSize: 12 }}
              />
              <Chip
                label={`${entry.atsScore} ATS`}
                color={scoreColorKey(entry.atsScore)}
                size="small"
                variant="outlined"
              />
            </ListItemButton>
          ))}
        </List>
      ) : (
        <Typography variant="body2" color="text.secondary">
          No analyses yet — upload a resume to get your first ATS score.
        </Typography>
      )}
    </Paper>
  );
}
