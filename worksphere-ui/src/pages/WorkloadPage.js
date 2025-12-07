import React, { useState, useEffect } from 'react';
import { Typography, Box, Button, CircularProgress, Paper, ToggleButtonGroup, ToggleButton } from '@mui/material';
import WorkloadDetails from '../components/workload/WorkloadDetails';
import { getWorkloadStats } from '../api/workloadApi';

const WorkloadPage = () => {
  const [stats, setStats] = useState(null);
  const [loading, setLoading] = useState(true);
  const [period, setPeriod] = useState('weekly');

  const handlePeriodChange = (event, newPeriod) => {
    if (newPeriod !== null) {
      setPeriod(newPeriod);
    }
  };

  const analyzeWorkload = async (currentPeriod) => {
    setLoading(true);
    const statsData = await getWorkloadStats(currentPeriod);
    setStats(statsData);
    setLoading(false);
  };

  useEffect(() => {
    analyzeWorkload(period);
  }, [period]);

  // Handler for the manual re-analyze button
  const handleReanalyzeClick = () => {
    analyzeWorkload(period);
  };

  return (
    <Box>
      <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
        <Typography variant="h4" sx={{ fontWeight: 'bold' }}>
          Workload Analytics
        </Typography>

        {/* --- Controls Grouped Together --- */}
        <Box sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
          <ToggleButtonGroup
            value={period}
            exclusive
            onChange={handlePeriodChange}
            aria-label="workload period"
            size="small"
          >
            <ToggleButton value="daily" aria-label="daily">Daily</ToggleButton>
            <ToggleButton value="weekly" aria-label="weekly">Weekly</ToggleButton>
          </ToggleButtonGroup>

          {/* --- RE-ANALZYE BUTTON ADDED BACK --- */}
          <Button variant="contained" onClick={handleReanalyzeClick} disabled={loading}>
            {loading ? <CircularProgress size={24} /> : "Re-Analyze"}
          </Button>
        </Box>
        {/* --- End of Controls --- */}

      </Box>

      {loading ? (
         <Paper sx={{ p: 4, textAlign: 'center', backgroundColor: 'transparent' }}>
            <CircularProgress color="secondary"/>
            <Typography sx={{mt: 2, color: 'text.secondary'}}>Analyzing your {period} data...</Typography>
         </Paper>
      ) : stats ? (
        <WorkloadDetails stats={stats} />
      ) : (
         <Paper sx={{ p: 4, textAlign: 'center', backgroundColor: 'transparent' }}>
          <Typography>Could not load workload data. Please try again.</Typography>
        </Paper>
      )}
    </Box>
  );
};

export default WorkloadPage;