import React, { useState, useRef, useEffect } from 'react';
import { Box, Paper, Typography, IconButton } from '@mui/material'; // Import IconButton
import CloseIcon from '@mui/icons-material/Close'; // Import CloseIcon
import ChatMessage from './ChatMessage';
import ChatInput from './ChatInput';
import { sendQuery } from '../../api/chatbotApi';

const ChatWindow = ({ open, onClose }) => { // Assuming open/close handled by parent
  const [messages, setMessages] = useState([
    { id: 0, text: "Hi! I'm WorkSphere Assistant. Ask me to send emails or schedule events.", sender: 'bot' }
  ]);
  const [isLoading, setIsLoading] = useState(false);
  const messagesEndRef = useRef(null); // Ref to scroll to bottom

  const scrollToBottom = () => {
    messagesEndRef.current?.scrollIntoView({ behavior: "smooth" });
  };

  useEffect(() => {
    scrollToBottom(); // Scroll whenever messages change
  }, [messages]);


  const handleSendMessage = async (userQuery) => {
    const newUserMessage = { id: messages.length, text: userQuery, sender: 'user' };
    setMessages(prev => [...prev, newUserMessage]);
    setIsLoading(true);

    const botResponseText = await sendQuery(userQuery);

    const newBotMessage = { id: messages.length + 1, text: botResponseText, sender: 'bot' };
    setMessages(prev => [...prev, newBotMessage]);
    setIsLoading(false);
  };

  if (!open) return null; // Render nothing if closed

  return (
     <Paper sx={{
            position: 'fixed',
            bottom: 20,
            right: 20,
            width: 400,
            height: 500,
            zIndex: 1300, // Above other elements
            display: 'flex',
            flexDirection: 'column',
            borderRadius: '16px',
            overflow: 'hidden',
             border: '1px solid rgba(255, 255, 255, 0.12)',
             backgroundColor: 'rgba(30, 30, 30, 0.8)',
             backdropFilter: 'blur(10px)',
        }}>
         {/* --- MODIFIED HEADER --- */}
         <Box sx={{
              p: 2,
              pr: 5, // Add padding to the right for the close button
              borderBottom: '1px solid rgba(255, 255, 255, 0.12)',
              position: 'relative' // Needed for absolute positioning of the button
            }}>
             <Typography variant="h6">WorkSphere Assistant</Typography>
             {/* --- ADDED CLOSE BUTTON --- */}
             <IconButton
                 aria-label="close chat"
                 onClick={onClose} // Call the onClose function passed from App.js
                 sx={{
                     position: 'absolute',
                     right: 8,
                     top: 8,
                     color: (theme) => theme.palette.grey[500],
                 }}
             >
                 <CloseIcon />
             </IconButton>
             {/* --- END CLOSE BUTTON --- */}
         </Box>
         {/* --- END MODIFIED HEADER --- */}
        <Box sx={{ flexGrow: 1, overflowY: 'auto', p: 2 }}>
            {messages.map((msg) => (
            <ChatMessage key={msg.id} message={msg} />
            ))}
            <div ref={messagesEndRef} /> {/* Anchor for scrolling */}
        </Box>
        <ChatInput onSendMessage={handleSendMessage} loading={isLoading} />
     </Paper>
  );
};

export default ChatWindow;