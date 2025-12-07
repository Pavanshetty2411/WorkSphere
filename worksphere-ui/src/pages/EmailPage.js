import React, { useState } from 'react';
import { Typography, Box, Paper, Button, CircularProgress } from '@mui/material';
import EmailClusterList from '../components/email/EmailClusterList';
import EmailListItem from '../components/email/EmailListItem';
import EmailDetails from '../components/email/EmailDetails';
import ComposeEmailModal from '../components/email/ComposeEmailModal'; // Import the new modal
import { syncEmails } from '../api/emailApi';

const EmailPage = () => {
  const [selectedCluster, setSelectedCluster] = useState('All Mail');
  const [selectedEmailId, setSelectedEmailId] = useState(null);
  const [isSyncing, setIsSyncing] = useState(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [composeOpen, setComposeOpen] = useState(false); // State for the compose modal

  const handleClusterSelect = (clusterName) => {
    setSelectedCluster(clusterName);
    setSelectedEmailId(null);
  };

  const handleEmailSelect = (emailId) => {
    setSelectedEmailId(emailId);
  };

  const handleBackToList = () => {
    setSelectedEmailId(null);
  };

  const handleSync = async () => {
    setIsSyncing(true);
    await syncEmails();
    setRefreshKey(prevKey => prevKey + 1);
    setIsSyncing(false);
  };

  const handleEmailSent = () => {
    // After sending, refresh the list and switch to the "Sent" cluster
    setRefreshKey(prevKey => prevKey + 1);
    setSelectedCluster('Sent');
  };

  return (
    <>
      <Box sx={{ height: '100%', display: 'flex', flexDirection: 'column' }}>
        
        {/* Header Section */}
        <Box sx={{ flexShrink: 0, display: 'flex', justifyContent: 'space-between', alignItems: 'center', mb: 2 }}>
          <Typography variant="h4">Email Inbox</Typography>
          <Box>
            <Button variant="contained" onClick={() => setComposeOpen(true)} sx={{ mr: 2 }}>
              Compose
            </Button>
            <Button variant="outlined" onClick={handleSync} disabled={isSyncing}>
              {isSyncing ? <CircularProgress size={24} /> : 'Sync Emails'}
            </Button>
          </Box>
        </Box>

        {/* Main Content Paper */}
        <Paper sx={{ flexGrow: 1, display: 'flex', overflow: 'hidden' }}>
          
          <Box sx={{ width: 240, flexShrink: 0, borderRight: '1px solid rgba(255, 255, 255, 0.12)', overflowY: 'auto' }}>
            <EmailClusterList key={refreshKey} onClusterSelect={handleClusterSelect} selectedCluster={selectedCluster} />
          </Box>

          <Box sx={{ flexGrow: 1, overflowY: 'auto', minWidth: 0 }}>
            {selectedEmailId ? (
              <EmailDetails emailId={selectedEmailId} onBack={handleBackToList} />
            ) : (
              <EmailListItem clusterName={selectedCluster} onEmailSelect={handleEmailSelect} />
            )}
          </Box>
          
        </Paper>
      </Box>

      {/* The Modal itself */}
      <ComposeEmailModal
        open={composeOpen}
        handleClose={() => setComposeOpen(false)}
        onEmailSent={handleEmailSent}
      />
    </>
  );
};

export default EmailPage;