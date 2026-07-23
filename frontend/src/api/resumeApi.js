import axiosClient from './axiosClient';

export function fetchResumes() {
  return axiosClient.get('/resumes').then((res) => res.data);
}

export function deleteResume(id) {
  return axiosClient.delete(`/resumes/${id}`);
}

/**
 * @param {File} file
 * @param {(percent: number) => void} onProgress
 */
export function uploadResume(file, onProgress) {
  const formData = new FormData();
  formData.append('file', file);

  return axiosClient
    .post('/resumes/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (event) => {
        if (!onProgress || !event.total) return;
        onProgress(Math.round((event.loaded / event.total) * 100));
      },
    })
    .then((res) => res.data);
}
