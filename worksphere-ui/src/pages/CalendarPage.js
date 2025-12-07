import React, { useState } from 'react';
import { Box, Paper, Button, Typography, CircularProgress } from '@mui/material';
import EventCalendar from '../components/calendar/EventCalendar';
import CreateEventModal from '../components/calendar/CreateEventModal';
import EventDetailsModal from '../components/calendar/EventDetailsModal';
import { syncCalendar, deleteEvent } from '../api/calendarApi';

const CalendarPage = () => {
  const [createModalOpen, setCreateModalOpen] = useState(false);
  const [detailsModalOpen, setDetailsModalOpen] = useState(false);
  const [selectedEvent, setSelectedEvent] = useState(null);
  const [refreshKey, setRefreshKey] = useState(0);
  const [isSyncing, setIsSyncing] = useState(false);

  const handleRefresh = () => {
    setRefreshKey(prevKey => prevKey + 1);
  };

  const handleOpenCreateModal = () => {
    setSelectedEvent(null);
    setCreateModalOpen(true);
  }
  const handleCloseCreateModal = () => setCreateModalOpen(false);
  const handleEventCreated = () => {
    handleRefresh();
  };

  const handleEventClick = (event) => {
    setSelectedEvent(event);
    setDetailsModalOpen(true);
  };
  const handleCloseDetailsModal = () => {
    setDetailsModalOpen(false);
    setSelectedEvent(null);
  };

  const handleSync = async () => {
    setIsSyncing(true);
    alert("Syncing has started. This may take a moment. The calendar will refresh automatically when it's done.");
    const success = await syncCalendar();
    if (success) {
      handleRefresh();
    }
    setIsSyncing(false);
  };

  const handleDelete = async (eventId) => {
    if (window.confirm('Are you sure you want to delete this event?')) {
      const success = await deleteEvent(eventId);
      if (success) {
        handleCloseDetailsModal();
        handleRefresh();
      }
    }
  };

  const handleEdit = (event) => {
    setSelectedEvent(event);
    setDetailsModalOpen(false);
    setCreateModalOpen(true);
  };

  return (
    <>
      <Box sx={{ mb: 2, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
        <Typography variant="h4">Calendar</Typography>
        <Box>
          <Button variant="contained" onClick={handleOpenCreateModal} sx={{ mr: 1 }}>
            Create New Event
          </Button>
          <Button variant="outlined" onClick={handleSync} disabled={isSyncing}>
            {isSyncing ? <CircularProgress size={24} /> : 'Sync Calendar'}
          </Button>
        </Box>
      </Box>
      <Paper sx={{ p: 2 }}>
        <EventCalendar key={refreshKey} onEventClick={handleEventClick} />
      </Paper>
      <CreateEventModal
        open={createModalOpen}
        handleClose={handleCloseCreateModal}
        onEventCreated={handleEventCreated}
        event={selectedEvent}
      />
      <EventDetailsModal
        open={detailsModalOpen}
        handleClose={handleCloseDetailsModal}
        event={selectedEvent}
        onDelete={handleDelete}
        onEdit={handleEdit}
      />
    </>
  );
};

export default CalendarPage;