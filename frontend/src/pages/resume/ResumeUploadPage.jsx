import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  Alert,
  Box,
  Button,
  CircularProgress,
  IconButton,
  LinearProgress,
  Paper,
  Stack,
  Typography,
} from '@mui/material';
import DescriptionRoundedIcon from '@mui/icons-material/DescriptionRounded';
import CloseRoundedIcon from '@mui/icons-material/CloseRounded';
import { ResumeDropzone } from '../../components/ResumeDropzone';
import { ResumeList } from '../../components/ResumeList';
import { fetchResumes, uploadResume, deleteResume } from '../../api/resumeApi';
import { runAnalysis } from '../../api/analysisApi';
import { formatFileSize } from '../../utils/formatFileSize';

export default function ResumeUploadPage() {
  const navigate = useNavigate();
  const [resumes, setResumes] = useState([]);
  const [isLoadingResumes, setIsLoadingResumes] = useState(true);
  const [listError, setListError] = useState(null);
  const [deletingId, setDeletingId] = useState(null);
  const [analyzingId, setAnalyzingId] = useState(null);

  const [selectedFile, setSelectedFile] = useState(null);
  const [selectedFileError, setSelectedFileError] = useState(null);

  const [uploadStatus, setUploadStatus] = useState('idle'); // idle | uploading | success | error
  const [uploadProgress, setUploadProgress] = useState(0);
  const [uploadErrorMessage, setUploadErrorMessage] = useState('');

  useEffect(() => {
    loadResumes();
  }, []);

  async function loadResumes() {
    setIsLoadingResumes(true);
    setListError(null);
    try {
      const data = await fetchResumes();
      setResumes(data);
    } catch {
      setListError("Couldn't load your resumes. Please refresh the page.");
    } finally {
      setIsLoadingResumes(false);
    }
  }

  function handleFileSelected(file, error) {
    setSelectedFile(file);
    setSelectedFileError(error);
    setUploadStatus('idle');
    setUploadProgress(0);
  }

  function clearSelection() {
    setSelectedFile(null);
    setSelectedFileError(null);
    setUploadStatus('idle');
    setUploadProgress(0);
  }

  async function handleUpload() {
    if (!selectedFile || selectedFileError) return;
    setUploadStatus('uploading');
    setUploadProgress(0);
    try {
      await uploadResume(selectedFile, setUploadProgress);
      setUploadStatus('success');
      await loadResumes();
      setTimeout(clearSelection, 1500);
    } catch (err) {
      setUploadStatus('error');
      setUploadErrorMessage(
        err.response?.data?.message || 'Upload failed. Please check the file and try again.',
      );
    }
  }

  async function handleDelete(id) {
    setDeletingId(id);
    try {
      await deleteResume(id);
      setResumes((prev) => prev.filter((r) => r.id !== id));
    } catch {
      setListError("Couldn't delete that resume. Please try again.");
    } finally {
      setDeletingId(null);
    }
  }

  async function handleAnalyze(id) {
    setAnalyzingId(id);
    setListError(null);
    try {
      // This calls the backend's live Gemini integration (Phase 7) —
      // takes a few seconds, hence the inline spinner on the button
      // rather than a full-page loading state.
      const result = await runAnalysis(id);
      const resumeName = resumes.find((r) => r.id === id)?.fileName;
      navigate(`/analysis/${result.analysisId}`, { state: { analysis: result, resumeName } });
    } catch (err) {
      setListError(err.response?.data?.message || "Couldn't analyze that resume. Please try again.");
      setAnalyzingId(null);
    }
  }

  return (
    <Box>
      <Typography variant="h5" fontWeight={600} sx={{ mb: 0.5 }}>
        Upload a resume
      </Typography>
      <Typography variant="body2" color="text.secondary" sx={{ mb: 3 }}>
        We'll parse it and score it against ATS systems once it's uploaded.
      </Typography>

      <ResumeDropzone onFileSelected={handleFileSelected} disabled={uploadStatus === 'uploading'} />

      {selectedFile && (
        <Paper variant="outlined" sx={{ mt: 2.5, p: 2.5, borderRadius: 3 }}>
          <Stack direction="row" alignItems="center" spacing={1.5}>
            <DescriptionRoundedIcon color="action" />
            <Box sx={{ flex: 1, minWidth: 0 }}>
              <Typography variant="body2" fontWeight={500} noWrap>
                {selectedFile.name}
              </Typography>
              <Typography variant="caption" color="text.secondary">
                {formatFileSize(Math.round(selectedFile.size / 1024))}
              </Typography>
            </Box>
            {uploadStatus !== 'uploading' && (
              <IconButton size="small" onClick={clearSelection}>
                <CloseRoundedIcon fontSize="small" />
              </IconButton>
            )}
          </Stack>

          {selectedFileError && (
            <Alert severity="error" sx={{ mt: 2 }}>
              {selectedFileError}
            </Alert>
          )}

          {uploadStatus === 'uploading' && (
            <Box sx={{ mt: 2 }}>
              <LinearProgress variant="determinate" value={uploadProgress} sx={{ borderRadius: 1, height: 6 }} />
              <Typography variant="caption" color="text.secondary" sx={{ mt: 0.5, display: 'block' }}>
                Uploading… {uploadProgress}%
              </Typography>
            </Box>
          )}

          {uploadStatus === 'success' && (
            <Alert severity="success" sx={{ mt: 2 }}>
              Uploaded successfully.
            </Alert>
          )}

          {uploadStatus === 'error' && (
            <Alert severity="error" sx={{ mt: 2 }}>
              {uploadErrorMessage}
            </Alert>
          )}

          {!selectedFileError && uploadStatus === 'idle' && (
            <Button variant="contained" sx={{ mt: 2 }} onClick={handleUpload}>
              Upload
            </Button>
          )}
        </Paper>
      )}

      <Typography variant="subtitle1" fontWeight={600} sx={{ mt: 4, mb: 1.5 }}>
        Your resumes
      </Typography>

      {listError && (
        <Alert severity="error" sx={{ mb: 2 }}>
          {listError}
        </Alert>
      )}

      {isLoadingResumes ? (
        <Box sx={{ display: 'flex', justifyContent: 'center', py: 4 }}>
          <CircularProgress size={28} />
        </Box>
      ) : (
        <ResumeList
          resumes={resumes}
          deletingId={deletingId}
          analyzingId={analyzingId}
          onDelete={handleDelete}
          onAnalyze={handleAnalyze}
        />
      )}
    </Box>
  );
}
