import React, { useState, useEffect } from 'react';
// CORRECTED: Added Divider to the import list
import { Box, Typography, CircularProgress, Paper, IconButton, Divider } from '@mui/material'; 
import ArrowBackIcon from '@mui/icons-material/ArrowBack';
import { getEmailById } from '../../api/emailApi';

const EmailDetails = ({ emailId, onBack }) => {
  const [email, setEmail] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!emailId) return;

    const fetchEmail = async () => {
      setLoading(true);
      const emailData = await getEmailById(emailId);
      setEmail(emailData);
      setLoading(false);
    };

    fetchEmail();
  }, [emailId]);

  if (loading) {
    return <CircularProgress sx={{ m: 2 }} />;
  }
  
  if (!email) {
      return <Typography sx={{ p: 2 }}>Could not load email.</Typography>;
  }

  return (
    <Box sx={{ p: 2 }}>
      <Box sx={{ display: 'flex', alignItems: 'center', mb: 1 }}>
        <IconButton onClick={onBack} sx={{ mr: 1 }}>
          <ArrowBackIcon />
        </IconButton>
        <Typography variant="h5">{email.subject}</Typography>
      </Box>
      <Typography variant="subtitle1" color="text.secondary" sx={{ ml: 5, mb: 2 }}>
        From: {email.sender}
      </Typography>
      <Divider />
      <Paper 
        elevation={0} 
        sx={{ 
            p: 2, 
            mt: 2,
            '& a': { color: 'primary.main' },
            '& img': { maxWidth: '100%', height: 'auto' }
        }}
        dangerouslySetInnerHTML={{ __html: email.body }} 
      />
    </Box>
  );
};

export default EmailDetails;