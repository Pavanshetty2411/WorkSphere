import React, { useState, useEffect } from 'react';
import { Typography, Box, Button, TextField, CircularProgress } from '@mui/material';
import RoutineTimeline from '../components/routine/RoutineTimeline';
import RoutineItemModal from '../components/routine/RoutineItemModal';
import { getRoutineForDate, generateRoutine, markItemAsComplete, updateRoutineItem, deleteRoutineItem, addRoutineItem } from '../api/routineApi';
import { Add, Replay, CalendarMonth } from '@mui/icons-material';

const getFormattedDate = (date) => date.toISOString().split('T')[0];

const RoutinePage = () => {
  const [routine, setRoutine] = useState(null);
  const [selectedDate, setSelectedDate] = useState(getFormattedDate(new Date()));
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState(null);

  const fetchRoutine = async (date) => {
    setLoading(true);
    let routineData = await getRoutineForDate(date);
    if (!routineData && date === getFormattedDate(new Date())) {
        routineData = await generateRoutine(date);
    }
    setRoutine(routineData);
    setLoading(false);
  };

  useEffect(() => {
    fetchRoutine(selectedDate);
  }, [selectedDate]);

  const handleGenerateClick = async () => {
    setLoading(true);
    const newRoutine = await generateRoutine(selectedDate);
    setRoutine(newRoutine);
    setLoading(false);
  };

  const handleDateChange = (event) => {
    setSelectedDate(event.target.value);
  };
  
  const handleCheckboxChange = async (itemId, currentStatus) => {
    if (currentStatus) return;
    await markItemAsComplete(itemId);
    fetchRoutine(selectedDate);
  };

  const openModal = (item = null) => {
    setEditingItem(item);
    setModalOpen(true);
  };

  const handleSaveItem = async (itemData) => {
    if (itemData.id) {
      await updateRoutineItem(itemData.id, itemData);
    } else {
      await addRoutineItem(routine.id, itemData);
    }
    fetchRoutine(selectedDate);
  };

  const handleDeleteItem = async (itemId) => {
    if (window.confirm('Are you sure you want to delete this task?')) {
      await deleteRoutineItem(itemId);
      fetchRoutine(selectedDate);
    }
  };

  return (
    <>
      <Box>
        <Box sx={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 4 }}>
          <Typography variant="h4" sx={{ fontWeight: 'bold' }}>Daily Routine</Typography>
          <Box sx={{ display: 'flex', alignItems: 'center', gap: 2 }}>
            <Button 
              variant="contained" 
              onClick={() => openModal()} 
              startIcon={<Add />}
              sx={{ borderRadius: '12px', textTransform: 'none', fontWeight: 'bold' }}
            >
              Add Task
            </Button>
            <TextField
                type="date"
                value={selectedDate}
                onChange={handleDateChange}
                sx={{
                    '& .MuiInputBase-root': {
                        backgroundColor: 'rgba(255, 255, 255, 0.05)',
                        borderRadius: '12px',
                        colorScheme: 'dark',
                    },
                    '& .MuiOutlinedInput-notchedOutline': {
                        border: '1px solid rgba(255, 255, 255, 0.1) !important'
                    }
                }}
            />
            <Button 
              variant="contained" 
              color="primary"
              onClick={handleGenerateClick} 
              disabled={loading} 
              startIcon={<Replay />}
              sx={{ borderRadius: '12px', textTransform: 'none', fontWeight: 'bold' }}
            >
              {loading ? <CircularProgress size={24} color="inherit" /> : `Regenerate`}
            </Button>
          </Box>
        </Box>
        {loading ? (
            <Box sx={{display: 'flex', justifyContent: 'center', mt: 10}}><CircularProgress size={40} color="secondary" /></Box>
        ) : (
            <RoutineTimeline 
                routine={routine}
                onCheckboxChange={handleCheckboxChange}
                onEdit={openModal}
                onDelete={handleDeleteItem}
            />
        )}
      </Box>
      <RoutineItemModal
        open={modalOpen}
        handleClose={() => setModalOpen(false)}
        onSave={handleSaveItem}
        item={editingItem}
      />
    </>
  );
};

export default RoutinePage;