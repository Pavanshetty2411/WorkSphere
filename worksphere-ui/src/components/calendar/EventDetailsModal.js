import React from 'react';
import { Modal, Box, Typography, Button, Stack, IconButton } from '@mui/material';
import { Delete, Edit, Close } from '@mui/icons-material';

const style = {
  position: 'absolute',
  top: '50%',
  left: '50%',
  transform: 'translate(-50%, -50%)',
  width: 450, // Slightly wider for better content distribution
  bgcolor: 'rgba(25, 25, 25, 0.95)', // Darker, less transparent background
  backdropFilter: 'blur(15px)', // More blur
  border: '1px solid rgba(255, 255, 255, 0.15)', // Slightly more visible border
  borderRadius: '20px', // More rounded corners
  boxShadow: '0px 8px 30px rgba(0, 0, 0, 0.6)', // Deeper shadow
  p: 5, // More padding
  color: '#EAEAEA', // Ensure text color is light
};

const EventDetailsModal = ({ open, handleClose, event, onDelete, onEdit }) => {
  if (!event) return null;

  const formatDateTime = (dateStr) => {
    if (!dateStr) return 'N/A';
    const options = { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' };
    return new Date(dateStr).toLocaleString(undefined, options);
  };

  return (
    <Modal open={open} onClose={handleClose}>
      <Box sx={style}>
        <IconButton
          onClick={handleClose}
          sx={{
            position: 'absolute',
            right: 12, // More space from the edge
            top: 12,   // More space from the edge
            color: '#A9A9A9', // Lighter icon color
            '&:hover': {
              bgcolor: 'rgba(255, 255, 255, 0.08)',
              color: '#EAEAEA',
            }
          }}
        >
          <Close />
        </IconButton>

        <Typography variant="h5" component="h2" sx={{ mb: 3, fontWeight: 'bold', color: '#EAEAEA' }}>
          {event.title}
        </Typography>

        <Typography variant="body1" sx={{ mt: 2, mb: 1, color: '#A9A9A9' }}>
          <strong>Start:</strong> <span style={{ color: '#EAEAEA' }}>{formatDateTime(event.startTime)}</span>
        </Typography>
        <Typography variant="body1" sx={{ mb: 3, color: '#A9A9A9' }}>
          <strong>End:</strong> <span style={{ color: '#EAEAEA' }}>{formatDateTime(event.endTime)}</span>
        </Typography>

        <Stack direction="row" spacing={2} sx={{ mt: 4, justifyContent: 'flex-end' }}>
          <Button
            variant="outlined"
            color="error"
            startIcon={<Delete />}
            onClick={() => onDelete(event.id)}
            sx={{
              borderRadius: '10px', // Rounded button corners
              textTransform: 'none', // Prevent uppercase
              borderColor: 'rgba(255, 50, 50, 0.5)', // Softer red border
              color: '#FF6B6B', // Lighter red text
              '&:hover': {
                backgroundColor: 'rgba(255, 50, 50, 0.1)',
                borderColor: '#FF6B6B',
              }
            }}
          >
            Delete
          </Button>
          <Button
            variant="contained"
            startIcon={<Edit />}
            onClick={() => onEdit(event)}
            sx={{
              borderRadius: '10px', // Rounded button corners
              textTransform: 'none', // Prevent uppercase
              backgroundColor: '#8E44AD', // Your primary purple
              '&:hover': {
                backgroundColor: '#9B59B6', // Slightly lighter purple on hover
              }
            }}
          >
            Edit
          </Button>
        </Stack>
      </Box>
    </Modal>
  );
};

export default EventDetailsModal;