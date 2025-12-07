import React, { useState } from 'react';
import { Modal, Box, Typography, TextField, Button, Stack, CircularProgress } from '@mui/material';
import { createTask } from '../../api/taskApi';

const style = {
  position: 'absolute',
  top: '50%',
  left: '50%',
  transform: 'translate(-50%, -50%)',
  width: 500,
  bgcolor: 'rgba(30, 30, 30, 0.9)',
  backdropFilter: 'blur(10px)',
  border: '1px solid rgba(255, 255, 255, 0.1)',
  borderRadius: '16px',
  boxShadow: 24,
  p: 4,
};

const CreateTaskModal = ({ open, handleClose, onTaskCreated }) => {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [assignerEmail, setAssignerEmail] = useState('');
  const [dueDate, setDueDate] = useState('');
  const [isSaving, setIsSaving] = useState(false);

  const clearForm = () => {
    setTitle('');
    setDescription('');
    setAssignerEmail('');
    setDueDate('');
  };

  const handleSave = async () => {
    setIsSaving(true);
    const taskData = {
      title,
      description,
      assignerEmail,
      dueDate: dueDate || null, // Send null if date is empty
    };

    const result = await createTask(taskData);
    setIsSaving(false);
    
    if (result) {
      clearForm();
      onTaskCreated(); // Tell the page to refresh its list
      handleClose(); // Close the modal
    }
  };

  return (
    <Modal open={open} onClose={handleClose}>
      <Box sx={style}>
        <Typography variant="h6" component="h2" sx={{ mb: 3 }}>
          Create New Task
        </Typography>
        <Stack spacing={2}>
          <TextField
            label="Task Title"
            fullWidth
            value={title}
            onChange={(e) => setTitle(e.target.value)}
          />
          <TextField
            label="Assigner's Email (for progress updates)"
            fullWidth
            value={assignerEmail}
            onChange={(e) => setAssignerEmail(e.target.value)}
            helperText="Leave blank for a private task"
          />
          <TextField
            label="Description"
            fullWidth
            multiline
            rows={4}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
          />
          <TextField
            label="Due Date"
            type="date"
            fullWidth
            value={dueDate}
            onChange={(e) => setDueDate(e.target.value)}
            InputLabelProps={{ shrink: true }}
            sx={{ colorScheme: 'dark' }}
          />
          <Button 
            variant="contained" 
            onClick={handleSave} 
            disabled={isSaving || !title}
            sx={{ py: 1.5, borderRadius: '12px' }}
          >
            {isSaving ? <CircularProgress size={24} /> : 'Save Task'}
          </Button>
        </Stack>
      </Box>
    </Modal>
  );
};

export default CreateTaskModal;