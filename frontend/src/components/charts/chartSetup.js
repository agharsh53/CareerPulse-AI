import {
  Chart as ChartJS,
  CategoryScale,
  LinearScale,
  PointElement,
  LineElement,
  BarElement,
  Tooltip,
  Legend,
  Filler,
} from 'chart.js';

// Registered once, imported (for its side effect) by any component that
// renders a chart — react-chartjs-2 throws if the elements it needs
// haven't been registered with Chart.js first.
ChartJS.register(CategoryScale, LinearScale, PointElement, LineElement, BarElement, Tooltip, Legend, Filler);

export default ChartJS;
