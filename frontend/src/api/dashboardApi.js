import axiosClient from './axiosClient';

export function fetchDashboardSummary() {
  return axiosClient.get('/dashboard/summary').then((res) => res.data);
}

export function fetchDashboardCharts() {
  return axiosClient.get('/dashboard/charts').then((res) => res.data);
}
