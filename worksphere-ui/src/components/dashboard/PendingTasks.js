import React, { useState, useEffect } from 'react';
import { Typography, Box, CircularProgress } from '@mui/material';
import { getPendingTasks } from '../../api/taskApi';
import TaskItem from '../tasks/TaskItem'; // --- 1. IMPORT THE REUSABLE COMPONENT ---

// Main Component
const PendingTasks = () => {
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [refreshKey, setRefreshKey] = useState(0); // To refresh list after update

  useEffect(() => {
    const fetchTasks = async () => {
      setLoading(true);
      const taskData = await getPendingTasks();
      // Sort tasks, e.g., by ID
      const sortedTasks = taskData.sort((a, b) => a.id - b.id);
      setTasks(sortedTasks);
      setLoading(false);
    };
    fetchTasks();
  }, [refreshKey]);

  const handleTaskUpdate = () => {
    setRefreshKey(prev => prev + 1); // Increment key to trigger re-fetch
  };

  if (loading) {
    return <Box sx={{ display: 'flex', justifyContent: 'center', p: 4 }}><CircularProgress color="secondary" /></Box>;
  }

  if (!tasks || tasks.length === 0) {
    return (
        <Box sx={{ p: 4, textAlign: 'center', backgroundColor: 'rgba(255, 255, 255, 0.05)', borderRadius: '12px' }}>
            <Typography color="text.secondary">No pending tasks. Good job!</Typography>
        </Box>
    );
  }

  return (
    <Box>
      {/* --- 2. USE THE REUSABLE COMPONENT --- */}
      {tasks.map((task) => (
        <TaskItem key={task.id} task={task} onUpdate={handleTaskUpdate} />
      ))}
    </Box>
  );
};

export default PendingTasks;