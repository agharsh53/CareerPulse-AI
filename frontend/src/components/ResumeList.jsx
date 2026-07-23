import {
  Box,
  Chip,
  CircularProgress,
  IconButton,
  List,
  ListItem,
  ListItemText,
  Paper,
  Stack,
  Tooltip,
  Typography,
} from '@mui/material';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import DeleteOutlineRoundedIcon from '@mui/icons-material/DeleteOutlineRounded';
import InsightsRoundedIcon from '@mui/icons-material/InsightsRounded';
import { formatFileSize } from '../utils/formatFileSize';

function formatDate(iso) {
  return new Date(iso).toLocaleDateString(undefined, { month: 'short', day: 'numeric', year: 'numeric' });
}

/**
 * @param {{
 *   resumes: Array<{id: number, fileName: string, fileType: string, fileSizeKb: number, uploadedAt: string}>,
 *   deletingId: number|null,
 *   analyzingId: number|null,
 *   onDelete: (id: number) => void,
 *   onAnalyze: (id: number) => void,
 * }} props
 */
export function ResumeList({ resumes, deletingId, analyzingId, onDelete, onAnalyze }) {
  if (!resumes || resumes.length === 0) {
    return (
      <Paper variant="outlined" sx={{ p: 3, borderRadius: 3 }}>
        <Typography variant="body2" color="text.secondary">
          No resumes uploaded yet. Drop one above to get started.
        </Typography>
      </Paper>
    );
  }

  return (
    <Paper variant="outlined" sx={{ borderRadius: 3 }}>
      <List disablePadding>
        {resumes.map((resume, index) => (
          <ListItem
            key={resume.id}
            sx={{
              py: 1.5,
              px: 2.5,
              borderBottom: index < resumes.length - 1 ? '1px solid' : 'none',
              borderColor: 'divider',
            }}
            secondaryAction={
              <Stack direction="row" spacing={0.5}>
                <Tooltip title="Analyze">
                  <span>
                    <IconButton
                      size="small"
                      color="primary"
                      onClick={() => onAnalyze(resume.id)}
                      disabled={analyzingId === resume.id}
                    >
                      {analyzingId === resume.id ? (
                        <CircularProgress size={18} />
                      ) : (
                        <InsightsRoundedIcon fontSize="small" />
                      )}
                    </IconButton>
                  </span>
                </Tooltip>
                <IconButton
                  size="small"
                  onClick={() => onDelete(resume.id)}
                  disabled={deletingId === resume.id}
                  aria-label={`Delete ${resume.fileName}`}
                >
                  {deletingId === resume.id ? (
                    <CircularProgress size={18} />
                  ) : (
                    <DeleteOutlineRoundedIcon fontSize="small" />
                  )}
                </IconButton>
              </Stack>
            }
          >
            <Box sx={{ mr: 1.5, color: 'text.secondary', display: 'flex' }}>
              <DescriptionRoundedIcon fontSize="small" />
            </Box>
            <ListItemText
              primary={resume.fileName}
              secondary={`${formatFileSize(resume.fileSizeKb)} · Uploaded ${formatDate(resume.uploadedAt)}`}
              primaryTypographyProps={{ fontWeight: 500, fontSize: 14 }}
              secondaryTypographyProps={{ fontSize: 12 }}
            />
            <Chip label={resume.fileType} size="small" variant="outlined" sx={{ mr: 8 }} />
          </ListItem>
        ))}
      </List>
    </Paper>
  );
}
