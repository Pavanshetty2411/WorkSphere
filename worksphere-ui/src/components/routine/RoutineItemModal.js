import React, { useState, useEffect } from 'react';
import { Modal, Box, Typography, TextField, Button, Stack } from '@mui/material';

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

const RoutineItemModal = ({ open, handleClose, onSave, item }) => {
  const [taskDescription, setTaskDescription] = useState('');
  const [startTime, setStartTime] = useState('');
  const [endTime, setEndTime] = useState('');
  const isEditMode = item != null;

  useEffect(() => {
    if (item) {
      setTaskDescription(item.taskDescription || '');
      setStartTime(item.startTime || '');
      setEndTime(item.endTime || '');
    } else {
      setTaskDescription('');
      setStartTime('');
      setEndTime('');
    }
  }, [item, open]); // also reset on open

  const handleSave = () => {
    onSave({
      ...item,
      taskDescription,
      startTime,
      endTime,
    });
    handleClose();
  };

  return (
    <Modal open={open} onClose={handleClose}>
      <Box sx={style}>
        <Typography variant="h6" component="h2" sx={{fontWeight: 'bold'}}>
          {isEditMode ? 'Edit Task' : 'Add New Task'}
        </Typography>
        <Stack spacing={2} sx={{ mt: 3 }}>
          <TextField
            label="Task Description"
            fullWidth
            value={taskDescription}
            onChange={(e) => setTaskDescription(e.target.value)}
          />
          <TextField
            label="Start Time"
            type="time"
            fullWidth
            value={startTime}
            onChange={(e) => setStartTime(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{colorScheme: 'dark'}}
          />
          <TextField
            label="End Time"
            type="time"
            fullWidth
            value={endTime}
            onChange={(e) => setEndTime(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{colorScheme: 'dark'}}
          />
          <Button variant="contained" onClick={handleSave} sx={{mt: 2, py: 1.5, borderRadius: '12px'}}>
            Save
          </Button>
        </Stack>
      </Box>
    </Modal>
  );
};

export default RoutineItemModal;