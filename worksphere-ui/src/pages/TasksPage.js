import React, { useState, useEffect } from 'react';
import { Typography, Box, Button, CircularProgress, Paper } from '@mui/material';
import { Add, Sync } from '@mui/icons-material'; // --- 1. IMPORT Sync ICON ---
import { getAllTasks, syncTasksFromEmail } from '../api/taskApi'; // --- 2. IMPORT syncTasksFromEmail ---
import TaskItem from '../components/tasks/TaskItem';
import CreateTaskModal from '../components/tasks/CreateTaskModal';

const TasksPage = () => {
  const [tasks, setTasks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [isSyncing, setIsSyncing] = useState(false); // --- 3. ADD SYNCING STATE ---
  const [modalOpen, setModalOpen] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0); 

  useEffect(() => {
    const fetchTasks = async () => {
      setLoading(true);
      const taskData = await getAllTasks();
      const sortedTasks = taskData.sort((a, b) => {
        if (a.progress === 100 && b.progress !== 100) return 1;
        if (a.progress !== 100 && b.progress === 100) return -1;
        return a.id - b.id; 
      });
      setTasks(sortedTasks);
      setLoading(false);
    };
    fetchTasks();
  }, [refreshKey]); 

  const handleTaskUpdate = () => {
    setRefreshKey(prev => prev + 1); 
  };
  
  // --- 4. ADD HANDLER FOR THE SYNC BUTTON ---
  const handleSync = async () => {
    setIsSyncing(true);
    const success = await syncTasksFromEmail();
    if (success) {
      handleTaskUpdate(); // Refresh the task list
    }
    setIsSyncing(false);
  };

  return (
    <>
      <Box>
        {/* --- HEADER --- */}
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 4, flexWrap: 'wrap', gap: 2 }}>
          <Typography variant="h4" sx={{ fontWeight: 'bold' }}>
            My Tasks
          </Typography>
          
          {/* --- 5. GROUP BUTTONS --- */}
          <Box sx={{ display: 'flex', gap: 2 }}>
            <Button 
              variant="outlined" 
              startIcon={isSyncing ? <CircularProgress size={20} /> : <Sync />}
              onClick={handleSync}
              disabled={isSyncing}
              sx={{ borderRadius: '12px', textTransform: 'none', fontWeight: 'bold' }}
            >
              Sync from Email
            </Button>
            <Button 
              variant="contained" 
              startIcon={<Add />}
              onClick={() => setModalOpen(true)}
              sx={{ borderRadius: '12px', textTransform: 'none', fontWeight: 'bold' }}
            >
              Create New Task
            </Button>
          </Box>
        </Box>

        {/* --- TASK LIST --- */}
        {loading ? (
          <Box sx={{ display: 'flex', justifyContent: 'center', mt: 10 }}>
            <CircularProgress color="secondary" />
          </Box>
        ) : tasks.length === 0 ? (
          <Paper sx={{ p: 4, textAlign: 'center', backgroundColor: 'rgba(255, 255, 255, 0.05)', borderRadius: '12px' }}>
            <Typography color="text.secondary">You have no tasks. Click "Sync from Email" to find tasks or "Create New Task" to add one.</Typography>
          </Paper>
        ) : (
          <Box>
            {tasks.map((task) => (
              <TaskItem key={task.id} task={task} onUpdate={handleTaskUpdate} />
            ))}
          </Box>
        )}
      </Box>

      {/* --- MODAL --- */}
      <CreateTaskModal
        open={modalOpen}
        handleClose={() => setModalOpen(false)}
        onTaskCreated={handleTaskUpdate}
      />
    </>
  );
};

export default TasksPage;