import React, { useState, useEffect } from 'react';
import { Typography, CircularProgress, Box, Stack } from '@mui/material';
import { getEventsInRange } from '../../api/calendarApi';
import { CalendarToday } from '@mui/icons-material';

const UpcomingEvents = () => {
  const [events, setEvents] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchEvents = async () => {
      const start = new Date().toISOString();
      const end = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000).toISOString();
      const eventData = await getEventsInRange(start, end);
      setEvents(eventData);
      setLoading(false);
    };
    fetchEvents();
  }, []);

  const formatDate = (dateString) => {
    const options = { weekday: 'short', month: 'short', day: 'numeric', hour: 'numeric', minute: 'numeric' };
    return new Date(dateString).toLocaleString('en-US', options);
  };

  if (loading) {
    return <Box sx={{ display: 'flex', justifyContent: 'center' }}><CircularProgress color="secondary" /></Box>;
  }

  if (events.length === 0) {
    return (
        <Box sx={{ display: 'flex', justifyContent: 'center', alignItems: 'center' }}>
            <Typography color="text.secondary">No upcoming events this week.</Typography>
        </Box>
    );
  }

  return (
    <Stack spacing={2}>
      {events.slice(0, 3).map((event) => (
        <Box
          key={event.id}
          sx={{
            p: 2,
            backgroundColor: 'rgba(255, 255, 255, 0.05)',
            border: '1px solid rgba(255, 255, 255, 0.1)',
            borderRadius: '12px',
            display: 'flex',
            alignItems: 'center',
            gap: 2
          }}
        >
            <CalendarToday sx={{color: 'secondary.main'}} />
            <Box>
                <Typography sx={{fontWeight: 500}}>{event.title}</Typography>
                <Typography variant="body2" color="text.secondary">{formatDate(event.startTime)}</Typography>
            </Box>
        </Box>
      ))}
    </Stack>
  );
};

export default UpcomingEvents;