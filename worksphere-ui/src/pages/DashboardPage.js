import React from 'react';
import { Typography, Box, Grid } from '@mui/material';
import RoutinePreview from '../components/dashboard/RoutinePreview';
import UpcomingEvents from '../components/dashboard/UpcomingEvents';
import WorkloadSnapshot from '../components/dashboard/WorkloadSnapshot';
import PendingTasks from '../components/dashboard/PendingTasks'; // --- 1. ADD THIS IMPORT ---

// Reusable Logo Component
const WorkSphereLogo = () => (
    <Box sx={{ display: 'flex', alignItems: 'center', mb: 4 }}>
        <svg width="40" height="40" viewBox="0 0 256 256" xmlns="http://www.w3.org/2000/svg">
            <defs>
                <linearGradient id="grad1" x1="0%" y1="0%" x2="100%" y2="100%">
                    <stop offset="0%" style={{stopColor: '#8E44AD', stopOpacity:1}} />
                    <stop offset="100%" style={{stopColor: '#03DAC6', stopOpacity:1}} />
                </linearGradient>
            </defs>
            <path fill="url(#grad1)" d="M128 24a104 104 0 1 0 104 104A104.11 104.11 0 0 0 128 24Zm0 192a88 88 0 1 1 88-88a88.1 88.1 0 0 1-88 88Z"/>
            <path fill="url(#grad1)" d="M168 68.32a87.81 87.81 0 0 1 20.68 59.68h-20.68a67.81 67.81 0 0 0-15.75-44.55Z M88 187.68a87.81 87.81 0 0 1-20.68-59.68h20.68a67.81 67.81 0 0 0 15.75 44.55Z M128 40a87.67 87.67 0 0 1 59.68 20.68L172.55 76.4a67.73 67.73 0 0 0-89.1 0L68.32 60.68A87.67 87.67 0 0 1 128 40Z M128 216a87.67 87.67 0 0 1-59.68-20.68l15.13-15.72a67.73 67.73 0 0 0 89.1 0l15.13 15.72A87.67 87.67 0 0 1 128 216Z"/>
        </svg>
        <Typography variant="h5" sx={{ ml: 1.5, fontWeight: 'bold' }}>
            WorkSphere
        </Typography>
    </Box>
);

const DashboardPage = () => {
  return (
    <Box>
      <WorkSphereLogo />
      <Grid container spacing={4} alignItems="flex-start">
        {/* Left Column (Wider): Today's Routine */}
        <Grid item xs={12} md={7}>
          <Typography variant="h5" sx={{ mb: 2 }}>Today's Timeline</Typography>
          <RoutinePreview />
        </Grid>

        {/* Right Column (Narrower): Stacked Widgets */}
        <Grid item xs={12} md={5}>
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <Box>
              <Typography variant="h5" sx={{ mb: 2 }}>Workload Snapshot</Typography>
              <WorkloadSnapshot />
            </Box>
            <Box>
              <Typography variant="h5" sx={{ mb: 2 }}>Upcoming Events</Typography>
              <UpcomingEvents />
            </Box>
            
            {/* --- 2. ADD THIS ENTIRE BOX --- */}
            <Box>
              <Typography variant="h5" sx={{ mb: 2 }}>Pending Tasks</Typography>
              <PendingTasks />
            </Box>
            {/* --- END OF NEW BOX --- */}

          </Box>
        </Grid>
      </Grid>
    </Box>
  );
};

export default DashboardPage;