import React, { useState } from 'react';
import { Box, Typography, IconButton, Button, Stack } from '@mui/material';
import { Edit, Delete, CheckCircleOutline, RadioButtonUnchecked } from '@mui/icons-material';

// --- NEW TIME FORMATTING FUNCTION ---
const formatTime = (timeString) => {
  if (!timeString) return '';
  const [hour, minute] = timeString.split(':');
  const h = parseInt(hour, 10);
  const ampm = h >= 12 ? 'PM' : 'AM';
  let formattedHour = h % 12;
  if (formattedHour === 0) {
    formattedHour = 12; // 12 PM or 12 AM
  }
  return `${formattedHour}:${minute} ${ampm}`;
};


const TimelineItem = ({ item, onComplete, onEdit, onDelete }) => {
  const [isHovered, setIsHovered] = useState(false);

  return (
    <Box
      onMouseEnter={() => setIsHovered(true)}
      onMouseLeave={() => setIsHovered(false)}
      sx={{
        p: 2.5,
        position: 'relative',
        backgroundColor: 'rgba(30, 30, 30, 0.6)',
        backdropFilter: 'blur(10px)',
        border: '1px solid rgba(255, 255, 255, 0.1)',
        borderRadius: '20px',
        display: 'flex',
        alignItems: 'center',
        gap: 3,
        transition: 'transform 0.3s ease, box-shadow 0.3s ease',
        transform: isHovered ? 'scale(1.01)' : 'scale(1)',
        boxShadow: isHovered ? '0 8px 25px rgba(0,0,0,0.3)' : 'none',
        opacity: item.completed ? 0.6 : 1,
      }}
    >
      <Box sx={{ textAlign: 'center' }}>
        <Typography variant="body1" sx={{ fontWeight: 'bold' }}>{formatTime(item.startTime)}</Typography>
        <Typography variant="caption" color="text.secondary">to</Typography>
        <Typography variant="body1">{formatTime(item.endTime)}</Typography>
      </Box>
      <Box sx={{ flexGrow: 1 }}>
        <Typography variant="h6" sx={{ textDecoration: item.completed ? 'line-through' : 'none' }}>
          {item.taskDescription}
        </Typography>
      </Box>
      
      <Box sx={{ display: 'flex', alignItems: 'center' }}>
        <Box sx={{
          transition: 'opacity 0.3s ease',
          opacity: isHovered && !item.completed ? 1 : 0,
        }}>
          <IconButton onClick={() => onEdit(item)} size="small"><Edit /></IconButton>
          <IconButton onClick={() => onDelete(item.id)} size="small"><Delete /></IconButton>
        </Box>
        <Button
          onClick={() => onComplete(item.id, item.completed)}
          disabled={item.completed}
          startIcon={item.completed ? <CheckCircleOutline /> : <RadioButtonUnchecked />}
          sx={{ ml: 2, borderRadius: '20px', textTransform: 'none', px: 2, py: 1 }}
          color={item.completed ? 'success' : 'secondary'}
          variant={item.completed ? 'outlined' : 'contained'}
        >
          {item.completed ? 'Done' : 'Complete'}
        </Button>
      </Box>
    </Box>
  );
};

const RoutineTimeline = ({ routine, onCheckboxChange, onEdit, onDelete }) => {
  if (!routine || !routine.items || routine.items.length === 0) {
    return (
      <Typography sx={{ mt: 4, textAlign: 'center', p: 4, backgroundColor: 'rgba(0,0,0,0.2)', borderRadius: '16px' }}>
        Your routine is empty. Generate one to start your day!
      </Typography>
    );
  }

  const sortedItems = [...routine.items].sort((a, b) => a.startTime.localeCompare(b.startTime));
  const itemHeight = 120;
  const pathLength = sortedItems.length * itemHeight * 1.5; // Approximate length for animation

  return (
    <Box sx={{ position: 'relative', pl: '10%' }}>
      {/* --- NEW ANIMATED SVG CURVE --- */}
      <svg width="60" height={sortedItems.length * itemHeight} style={{ position: 'absolute', top: 10, left: 0, zIndex: -1 }}>
        <style>
          {`
            @keyframes draw-line {
              to {
                stroke-dashoffset: 0;
              }
            }
          `}
        </style>
        <defs>
          <linearGradient id="roadGradient" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="#8E44AD" />
            <stop offset="100%" stopColor="#03DAC6" />
          </linearGradient>
        </defs>
        <path
          d={`M 30 0 Q 60 40, 30 80 ${Array.from({ length: sortedItems.length -1 }, (_, i) => 
            `T 30 ${i * itemHeight + 160}`
          ).join(' ')}`}
          stroke="url(#roadGradient)"
          strokeWidth="3"
          fill="none"
          strokeLinecap="round"
          strokeDasharray={pathLength}
          strokeDashoffset={pathLength}
          style={{ animation: 'draw-line 2s ease-out forwards' }}
        />
      </svg>
      
      <Stack spacing={2}>
        {sortedItems.map((item) => (
            <Box key={item.id} sx={{ position: 'relative' }}>
                <Box sx={{
                    position: 'absolute',
                    left: `calc(${30}px - 7px)`,
                    top: `calc(50% - 7px)`,
                    width: 14,
                    height: 14,
                    borderRadius: '50%',
                    backgroundColor: item.completed ? 'success.main' : 'secondary.main',
                    border: '3px solid #1e1e1e',
                    zIndex: 1,
                    transition: 'background-color 0.3s ease',
                }} />
                <TimelineItem
                    item={item}
                    onComplete={onCheckboxChange}
                    onEdit={onEdit}
                    onDelete={onDelete}
                />
            </Box>
        ))}
      </Stack>
    </Box>
  );
};

export default RoutineTimeline;