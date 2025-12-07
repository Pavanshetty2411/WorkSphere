import React, { useState, useEffect } from 'react';
import { Typography, Box, CircularProgress, ListItemIcon, List, ListItem, ListItemText, Divider } from '@mui/material';
import { getRoutineForDate } from '../../api/routineApi';
import { Event, Email, Coffee, TaskAlt } from '@mui/icons-material';

const getTodayDateString = () => new Date().toISOString().split('T')[0];

// --- TIME FORMATTING FUNCTION (Copied from RoutineTimeline) ---
const formatTime = (timeString) => {
  if (!timeString) return '';
  const [hour, minute] = timeString.split(':');
  const h = parseInt(hour, 10);
  const ampm = h >= 12 ? 'PM' : 'AM';
  let formattedHour = h % 12;
  if (formattedHour === 0) {
    formattedHour = 12; // Handle midnight and noon
  }
  return `${formattedHour}:${minute} ${ampm}`;
};
// --- END OF FUNCTION ---

const getSourceIcon = (sourceType) => {
    switch (sourceType) {
        case 'CALENDAR_EVENT':
            return <Event sx={{ color: '#bb86fc' }} />;
        case 'EMAIL':
            return <Email sx={{ color: '#03dac6' }} />;
        case 'BREAK':
            return <Coffee sx={{ color: '#cf6679' }} />;
        default:
            return <TaskAlt sx={{ color: 'text.secondary' }}/>;
    }
};

const RoutinePreview = () => {
  const [routine, setRoutine] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchRoutine = async () => {
      const today = getTodayDateString();
      const routineData = await getRoutineForDate(today);
      setRoutine(routineData);
      setLoading(false);
    };
    fetchRoutine();
  }, []);

  if (loading) {
    return <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}><CircularProgress color="secondary" /></Box>;
  }

  if (!routine || !routine.items || routine.items.length === 0) {
    return (
        <Box sx={{ p: 4, textAlign: 'center' }}>
            <Typography color="text.secondary">No routine found for today.</Typography>
        </Box>
    );
  }

  const sortedItems = [...routine.items].sort((a,b) => a.startTime.localeCompare(b.startTime));

  return (
    <List>
      {sortedItems.map((item, index) => (
        <React.Fragment key={item.id}>
          <ListItem disablePadding>
            <ListItemIcon sx={{minWidth: 40}}>
                {getSourceIcon(item.sourceType)}
            </ListItemIcon>
            <ListItemText
              primary={item.taskDescription}
              // --- BUG FIX: Apply the formatTime function ---
              secondary={`${formatTime(item.startTime)} - ${formatTime(item.endTime)}`}
              // --- END OF FIX ---
              primaryTypographyProps={{ noWrap: true, fontWeight: 500 }}
            />
          </ListItem>
          {index < sortedItems.length - 1 && <Divider sx={{ my: 1.5, borderColor: 'rgba(255, 255, 255, 0.1)' }} />}
        </React.Fragment>
      ))}
    </List>
  );
};

export default RoutinePreview;