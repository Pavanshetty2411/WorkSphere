import React, { useState, useEffect } from 'react';
import { Typography, Box, CircularProgress, Grid } from '@mui/material';
import { getWorkloadStats } from '../../api/workloadApi';
import { Bar } from 'react-chartjs-2';
import { Chart as ChartJS, CategoryScale, LinearScale, BarElement } from 'chart.js';

ChartJS.register(CategoryScale, LinearScale, BarElement);

const WorkloadSnapshot = () => {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchStats = async () => {
      const statsData = await getWorkloadStats('weekly');
      setStats(statsData);
      setLoading(false);
    };
    fetchStats();
  }, []);

  if (loading) {
    return <Box sx={{ display: 'flex', justifyContent: 'center' }}><CircularProgress color="secondary" /></Box>;
  }

  if (!stats) {
    return <Typography color="text.secondary" align="center">Could not load data.</Typography>;
  }
  
  const chartData = {
    labels: ['Emails', 'Meetings', 'Tasks'],
    datasets: [{
      data: [
        stats.emailStats.totalReceived,
        stats.meetingStats.attended,
        stats.taskStats.completed
      ],
      backgroundColor: ['#8E44AD', '#03DAC6', '#3498DB'],
      borderRadius: 4,
    }]
  };
  
  const chartOptions = {
    indexAxis: 'y',
    responsive: true,
    plugins: { legend: { display: false } },
    scales: {
      x: { display: false, grid: { display: false } },
      y: { ticks: { color: 'white' }, grid: { display: false, drawBorder: false } }
    }
  };

  return (
    <Box sx={{
      p: 3,
      backgroundColor: 'rgba(30, 30, 30, 0.6)',
      backdropFilter: 'blur(10px)',
      border: '1px solid rgba(255, 255, 255, 0.1)',
      borderRadius: '16px',
    }}>
      <Grid container alignItems="center">
        <Grid item xs={5}>
          <Typography variant="h3" sx={{ fontWeight: 'bold' }}>{Math.round(stats.workloadScore)}<Typography component="span" variant="h5" color="text.secondary">/100</Typography></Typography>
          <Typography color="text.secondary">Weekly Score</Typography>
        </Grid>
        <Grid item xs={7}>
          <Bar options={chartOptions} data={chartData} />
        </Grid>
      </Grid>
    </Box>
  );
};

export default WorkloadSnapshot;