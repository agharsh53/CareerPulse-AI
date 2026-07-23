import { useRef, useState } from 'react';
import { Box, Stack, Typography } from '@mui/material';
import CloudUploadRoundedIcon from '@mui/icons-material/CloudUploadRounded';

// Mirrors the backend's Phase 5 validation rules (app.resume.*
// properties) so users get instant feedback instead of waiting on a
// round trip to find out a file is rejected. The backend re-validates
// independently either way — this is a UX nicety, not the source of truth.
const ALLOWED_EXTENSIONS = ['pdf', 'docx'];
const MAX_SIZE_BYTES = 5 * 1024 * 1024; // 5 MB, matches app.resume.max-size-kb default

function getExtension(filename) {
  const parts = filename.split('.');
  return parts.length > 1 ? parts.pop().toLowerCase() : '';
}

function validateFile(file) {
  if (!file) return 'No file selected';
  const ext = getExtension(file.name);
  if (!ALLOWED_EXTENSIONS.includes(ext)) {
    return 'Only PDF and DOCX files are accepted';
  }
  if (file.size > MAX_SIZE_BYTES) {
    return 'File is larger than the 5 MB limit';
  }
  return null;
}

/**
 * @param {{onFileSelected: (file: File, error: string|null) => void, disabled?: boolean}} props
 */
export function ResumeDropzone({ onFileSelected, disabled }) {
  const [isDragActive, setIsDragActive] = useState(false);
  const inputRef = useRef(null);

  function handleFiles(fileList) {
    const file = fileList?.[0];
    if (!file) return;
    onFileSelected(file, validateFile(file));
  }

  return (
    <Box
      onClick={() => !disabled && inputRef.current?.click()}
      onDragOver={(e) => {
        e.preventDefault();
        if (!disabled) setIsDragActive(true);
      }}
      onDragLeave={() => setIsDragActive(false)}
      onDrop={(e) => {
        e.preventDefault();
        setIsDragActive(false);
        if (!disabled) handleFiles(e.dataTransfer.files);
      }}
      sx={{
        border: '2px dashed',
        borderColor: isDragActive ? 'primary.main' : 'divider',
        bgcolor: isDragActive ? 'rgba(14,165,164,0.06)' : 'background.paper',
        borderRadius: 3,
        p: { xs: 3, sm: 5 },
        textAlign: 'center',
        cursor: disabled ? 'not-allowed' : 'pointer',
        opacity: disabled ? 0.6 : 1,
        transition: 'border-color 0.15s, background-color 0.15s',
      }}
    >
      <input
        ref={inputRef}
        type="file"
        accept=".pdf,.docx"
        hidden
        disabled={disabled}
        onChange={(e) => {
          handleFiles(e.target.files);
          e.target.value = ''; // allow re-selecting the same file later
        }}
      />
      <Stack spacing={1.5} alignItems="center">
        <CloudUploadRoundedIcon sx={{ fontSize: 40, color: 'primary.main' }} />
        <Typography variant="subtitle1" fontWeight={600}>
          Drag & drop your resume here
        </Typography>
        <Typography variant="body2" color="text.secondary">
          or click to browse — PDF or DOCX, up to 5 MB
        </Typography>
      </Stack>
    </Box>
  );
}
