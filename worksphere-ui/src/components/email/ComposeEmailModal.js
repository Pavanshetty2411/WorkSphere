import React, { useState } from 'react';
import { Modal, Box, Typography, TextField, Button, Stack, CircularProgress } from '@mui/material';
import { sendEmail } from '../../api/emailApi';

const style = {
  position: 'absolute',
  top: '50%',
  left: '50%',
  transform: 'translate(-50%, -50%)',
  width: 600,
  bgcolor: 'background.paper',
  border: '2px solid #000',
  boxShadow: 24,
  p: 4,
};

const ComposeEmailModal = ({ open, handleClose, onEmailSent }) => {
  const [recipient, setRecipient] = useState('');
  const [subject, setSubject] = useState('');
  const [body, setBody] = useState('');
  const [isSending, setIsSending] = useState(false);

  const handleSend = async () => {
    setIsSending(true);
    const emailData = { recipient, subject, body };
    const result = await sendEmail(emailData);
    setIsSending(false);
    
    if (result) {
      // Clear fields for next time
      setRecipient('');
      setSubject('');
      setBody('');
      onEmailSent(); // Callback to refresh the email list
      handleClose(); // Close the modal
    }
  };

  return (
    <Modal open={open} onClose={handleClose}>
      <Box sx={style}>
        <Typography variant="h6" component="h2" sx={{ mb: 2 }}>
          Compose Email
        </Typography>
        <Stack spacing={2}>
          <TextField
            label="To"
            fullWidth
            value={recipient}
            onChange={(e) => setRecipient(e.target.value)}
          />
          <TextField
            label="Subject"
            fullWidth
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
          />
          <TextField
            label="Message"
            fullWidth
            multiline
            rows={10}
            value={body}
            onChange={(e) => setBody(e.target.value)}
          />
          <Button 
            variant="contained" 
            onClick={handleSend} 
            disabled={isSending}
            sx={{ alignSelf: 'flex-end' }}
          >
            {isSending ? <CircularProgress size={24} /> : 'Send'}
          </Button>
        </Stack>
      </Box>
    </Modal>
  );
};

export default ComposeEmailModal;