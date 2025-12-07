import React, { useState } from 'react';
import { Typography, Box, CircularProgress, Paper, ToggleButtonGroup, ToggleButton, Button, Stack } from '@mui/material';
import { updateTaskProgress } from '../../api/taskApi';
import SendIcon from '@mui/icons-material/Send';

/**
 * A reusable component that displays a single PersistentTask
 * with its progress slider and update button.
 */
const TaskItem = ({ task, onUpdate }) => {
  const [progress, setProgress] = useState(task.progress);
  const [isSending, setIsSending] = useState(false);

  const handleProgressChange = (event, newProgress) => {
    if (newProgress !== null) {
      setProgress(newProgress);
    }
  };

  const handleSendUpdate = async () => {
    setIsSending(true);
    await updateTaskProgress(task.id, progress);
    onUpdate(); // Tell parent to refresh
    setIsSending(false);
  };

  return (
    <Paper 
      variant="outlined" 
      sx={{ 
        p: 2, 
        mb: 2, 
        backgroundColor: 'rgba(255, 255, 255, 0.05)',
        border: '1px solid rgba(255, 255, 255, 0.1)',
        borderRadius: '12px',
        opacity: task.progress === 100 ? 0.6 : 1, // --- Fade if complete ---
      }}
    >
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" alignItems="center" spacing={2}>
        <Box sx={{ flexGrow: 1, minWidth: 0 }}>
          <Typography sx={{ 
            fontWeight: 500, 
            whiteSpace: 'nowrap', 
            overflow: 'hidden', 
            textOverflow: 'ellipsis',
            // --- Add strikethrough if complete ---
            textDecoration: task.progress === 100 ? 'line-through' : 'none' 
          }}>
            {task.title}
          </Typography>
          <Typography variant="body2" color="text.secondary" sx={{ whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
            {task.assignerEmail ? `From: ${task.assignerEmail}` : 'Private Task'}
          </Typography>
        </Box>
        
        <Stack direction="row" spacing={1} alignItems="center" sx={{ flexShrink: 0 }}>
          <ToggleButtonGroup
            value={progress}
            exclusive
            onChange={handleProgressChange}
            size="small"
            aria-label="Task progress"
          >
            <ToggleButton value={25} aria-label="25 percent">25%</ToggleButton>
            <ToggleButton value={50} aria-label="50 percent">50%</ToggleButton>
            <ToggleButton value={75} aria-label="75 percent">75%</ToggleButton>
            <ToggleButton value={100} aria-label="100 percent">100%</ToggleButton>
          </ToggleButtonGroup>
          
          <Button
            variant="contained"
            size="small"
            onClick={handleSendUpdate}
            disabled={isSending || progress === task.progress}
            startIcon={isSending ? <CircularProgress size={16} color="inherit" /> : <SendIcon />}
            sx={{minWidth: 'auto', px: 1.5, py: '7px', borderRadius: '8px'}}
            aria-label="Send progress update"
          >
            Update
          </Button>
        </Stack>
      </Stack>
    </Paper>
  );
};

export default TaskItem;