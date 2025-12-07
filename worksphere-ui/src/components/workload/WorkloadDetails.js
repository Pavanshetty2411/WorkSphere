import React from 'react';
import { Typography, Grid, Paper, Divider, Box } from '@mui/material';
import { Bar } from 'react-chartjs-2';
import { Email, Event, TaskAlt } from '@mui/icons-material';
import {
  Chart as ChartJS, CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend
} from 'chart.js';

ChartJS.register(CategoryScale, LinearScale, BarElement, Title, Tooltip, Legend);

// A small, reusable component for stat cards
const StatCard = ({ icon, title, value, unit }) => (
  <Paper sx={{ 
    p: 3, 
    textAlign: 'center', 
    height: '100%',
    backgroundColor: 'rgba(30, 30, 30, 0.6)',
    backdropFilter: 'blur(10px)',
    border: '1px solid rgba(255, 255, 255, 0.1)',
    borderRadius: '16px',
  }}>
    <Box sx={{ color: 'secondary.main', mb: 1 }}>{icon}</Box>
    <Typography variant="h4" sx={{ fontWeight: 'bold' }}>{value}</Typography>
    <Typography variant="subtitle1" color="text.secondary">{title}</Typography>
  </Paper>
);


const WorkloadDetails = ({ stats }) => {
  if (!stats) return null;

  const chartData = {
    labels: ['Emails Recv.', 'Meetings Sched.', 'Meetings Attended', 'Tasks Done'],
    datasets: [{
      data: [
        stats.emailStats.totalReceived,
        stats.meetingStats.scheduled,
        stats.meetingStats.attended,
        stats.taskStats.completed,
      ],
      backgroundColor: ['#8E44AD', '#03DAC6', '#3498DB', '#bb86fc'],
      borderRadius: 4,
    }],
  };
  
  const chartOptions = {
    indexAxis: 'y',
    responsive: true,
    maintainAspectRatio: false,
    plugins: { legend: { display: false } },
    scales: {
      x: { display: false, grid: { display: false } },
      y: { ticks: { color: 'white' }, grid: { display: false, drawBorder: false } }
    }
  };

  return (
    <Grid container spacing={3}>
      {/* Main Score & Chart Card */}
      <Grid item xs={12}>
        <Paper sx={{
          p: 3,
          backgroundColor: 'rgba(30, 30, 30, 0.6)',
          backdropFilter: 'blur(10px)',
          border: '1px solid rgba(255, 255, 255, 0.1)',
          borderRadius: '16px',
        }}>
            <Grid container alignItems="center" spacing={2}>
                <Grid item xs={12} md={4} sx={{textAlign: 'center'}}>
                    <Typography color="text.secondary" sx={{textTransform: 'uppercase'}}>
                        {stats.period} Workload Score
                    </Typography>
                     <Typography variant="h2" sx={{ 
                         fontWeight: 'bold',
                         background: 'linear-gradient(90deg, #8E44AD, #03DAC6)',
                         WebkitBackgroundClip: 'text',
                         WebkitTextFillColor: 'transparent',
                      }}>
                        {Math.round(stats.workloadScore)}
                        <Typography component="span" variant="h5" color="text.secondary">/100</Typography>
                    </Typography>
                </Grid>
                <Grid item xs={12} md={8}>
                    <Box sx={{height: 200}}>
                        <Bar options={chartOptions} data={chartData} />
                    </Box>
                </Grid>
            </Grid>
        </Paper>
      </Grid>

      {/* Detailed Stat Cards */}
      <Grid item xs={12} md={4}>
        <StatCard icon={<Email />} title="Emails Received" value={stats.emailStats.totalReceived} />
      </Grid>
      <Grid item xs={12} md={4}>
        <StatCard icon={<Event />} title="Meetings Attended" value={stats.meetingStats.attended} />
      </Grid>
      <Grid item xs={12} md={4}>
        <StatCard icon={<TaskAlt />} title="Tasks Completed" value={stats.taskStats.completed} />
      </Grid>
    </Grid>
  );
};

export default WorkloadDetails;