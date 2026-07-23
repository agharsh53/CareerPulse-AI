import axiosClient from './axiosClient';

/** Runs a plain AI analysis on a resume (Phase 7). Can take several
 * seconds — it's a live Gemini call on the backend. */
export function runAnalysis(resumeId) {
  return axiosClient.post(`/analysis/${resumeId}`).then((res) => res.data);
}

export function fetchAnalysis(analysisId) {
  return axiosClient.get(`/analysis/${analysisId}`).then((res) => res.data);
}

/** Matches a resume against a job description (Phase 8). Creates a new
 * analysis row, distinct from a plain analysis. */
export function matchJobDescription(resumeId, { jobTitle, descriptionText }) {
  return axiosClient
    .post(`/analysis/${resumeId}/match`, { jobTitle, descriptionText })
    .then((res) => res.data);
}

/**
 * Downloads the PDF report for an analysis (Phase 16) and triggers the
 * browser's save dialog. Axios needs `responseType: 'blob'` for binary
 * data — without it, the PDF bytes get mangled trying to parse as JSON/text.
 */
export async function downloadReport(analysisId) {
  const response = await axiosClient.get(`/reports/${analysisId}`, { responseType: 'blob' });
  const blobUrl = window.URL.createObjectURL(new Blob([response.data], { type: 'application/pdf' }));

  const link = document.createElement('a');
  link.href = blobUrl;
  link.download = `careerpulse-report-${analysisId}.pdf`;
  document.body.appendChild(link);
  link.click();
  link.remove();
  window.URL.revokeObjectURL(blobUrl);
}
