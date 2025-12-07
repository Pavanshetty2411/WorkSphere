import React, { useState } from 'react';
import { Box, TextField, IconButton, CircularProgress } from '@mui/material';
import SendIcon from '@mui/icons-material/Send';

const ChatInput = ({ onSendMessage, loading }) => {
  const [input, setInput] = useState('');

  const handleSend = () => {
    if (input.trim() && !loading) {
      onSendMessage(input.trim());
      setInput('');
    }
  };

  const handleKeyPress = (event) => {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      handleSend();
    }
  };

  return (
    <Box sx={{ display: 'flex', alignItems: 'center', p: 1, borderTop: '1px solid rgba(255, 255, 255, 0.12)' }}>
      <TextField
        fullWidth
        variant="outlined"
        size="small"
        placeholder="Ask me anything..."
        value={input}
        onChange={(e) => setInput(e.target.value)}
        onKeyPress={handleKeyPress}
        disabled={loading}
        multiline
        maxRows={4} // Allow some expansion for multiline input
        sx={{
            mr: 1,
            '& .MuiOutlinedInput-root': {
                borderRadius: '20px',
                 backgroundColor: 'rgba(255, 255, 255, 0.05)',
                 '&.Mui-focused fieldset': {
                   borderColor: 'primary.main',
                 },
            },
        }}
      />
      <IconButton color="primary" onClick={handleSend} disabled={loading || !input.trim()}>
        {loading ? <CircularProgress size={24} /> : <SendIcon />}
      </IconButton>
    </Box>
  );
};

export default ChatInput;