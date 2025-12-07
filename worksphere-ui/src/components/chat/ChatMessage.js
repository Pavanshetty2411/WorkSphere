import React from 'react';
import { Box, Paper, Typography, Avatar } from '@mui/material';
import { SmartToy, Person } from '@mui/icons-material'; // Icons for bot and user

const ChatMessage = ({ message }) => {
  const isBot = message.sender === 'bot';

  return (
    <Box
      sx={{
        display: 'flex',
        justifyContent: isBot ? 'flex-start' : 'flex-end',
        mb: 2,
      }}
    >
      <Paper
        variant="outlined"
        sx={{
          p: 1.5,
          backgroundColor: isBot ? 'rgba(255, 255, 255, 0.08)' : 'primary.dark',
          maxWidth: '70%',
          borderRadius: isBot ? '20px 20px 20px 5px' : '20px 20px 5px 20px',
          display: 'flex',
          alignItems: 'flex-start', // Align icon top
          gap: 1,
        }}
      >
        <Avatar sx={{ bgcolor: isBot ? 'secondary.main' : 'primary.main', width: 32, height: 32 }}>
          {isBot ? <SmartToy fontSize="small" /> : <Person fontSize="small" />}
        </Avatar>
        <Typography variant="body1" sx={{ whiteSpace: 'pre-wrap', wordBreak: 'break-word', pt: 0.5 }}>
          {message.text}
        </Typography>
      </Paper>
    </Box>
  );
};

export default ChatMessage;