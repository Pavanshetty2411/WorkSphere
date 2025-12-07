import React, { useState, useEffect } from 'react';
import { Modal, Box, Typography, TextField, Button, Stack } from '@mui/material';
import { createEvent, updateEvent } from '../../api/calendarApi';

const style = {
  position: 'absolute',
  top: '50%',
  left: '50%',
  transform: 'translate(-50%, -50%)',
  width: 400,
  bgcolor: 'rgba(30, 30, 30, 0.8)',
  backdropFilter: 'blur(10px)',
  border: '1px solid rgba(255, 255, 255, 0.1)',
  borderRadius: '16px',
  boxShadow: 24,
  p: 4,
};

const CreateEventModal = ({ open, handleClose, onEventCreated, event }) => {
  const [title, setTitle] = useState('');
  const [startTime, setStartTime] = useState('');
  const [endTime, setEndTime] = useState('');
  const isEditMode = event != null;

  useEffect(() => {
    if (isEditMode) {
      setTitle(event.title);
      setStartTime(event.startTime.substring(0, 16));
      setEndTime(event.endTime.substring(0, 16));
    } else {
        setTitle('');
        setStartTime('');
        setEndTime('');
    }
  }, [event, isEditMode, open]);

  const handleSubmit = async () => {
    const eventData = {
      title,
      description: '',
      startTime: `${startTime}:00`,
      endTime: `${endTime}:00`,
    };

    if (isEditMode) {
        await updateEvent(event.id, eventData);
    } else {
        await createEvent(eventData);
    }

    onEventCreated();
    handleClose();
  };

  return (
    <Modal
      open={open}
      onClose={handleClose}
    >
      <Box sx={style}>
        <Typography variant="h6" component="h2" sx={{fontWeight: 'bold'}}>
          {isEditMode ? 'Edit Event' : 'Create New Event'}
        </Typography>
        <Stack spacing={2} sx={{ mt: 3 }}>
          <TextField
            label="Event Title"
            variant="outlined"
            fullWidth
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <TextField
            label="Start Time"
            type="datetime-local"
            fullWidth
            value={startTime}
            onChange={(e) => setStartTime(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{colorScheme: 'dark'}}
          />
          <TextField
            label="End Time"
            type="datetime-local"
            fullWidth
            value={endTime}
            onChange={(e) => setEndTime(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{colorScheme: 'dark'}}
          />
          <Button variant="contained" onClick={handleSubmit} sx={{mt: 2, py: 1.5, borderRadius: '12px'}}>
            {isEditMode ? 'Update Event' : 'Create Event'}
          </Button>
        </Stack>
      </Box>
    </Modal>
  );
};

export default CreateEventModal;