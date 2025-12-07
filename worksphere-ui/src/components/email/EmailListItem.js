import React, { useState, useEffect } from 'react';
import { List, ListItemText, Typography, CircularProgress, Divider, ListItemButton, Box } from '@mui/material';
import { getEmailsByCluster, getAllEmails } from '../../api/emailApi';

const EmailListItem = ({ clusterName, onEmailSelect, selectedEmailId }) => {
  const [emails, setEmails] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchEmails = async () => {
      if (!clusterName) return;
      setLoading(true);
      const emailData = clusterName === 'All Mail'
        ? await getAllEmails()
        : await getEmailsByCluster(clusterName);
      setEmails(emailData.content);
      setLoading(false);
    };
    fetchEmails();
  }, [clusterName]);

  if (loading) {
    return <CircularProgress sx={{ m: 2 }} />;
  }

  if (emails.length === 0) {
    return <Typography sx={{ p: 2 }}>No emails found in this cluster.</Typography>;
  }

  return (
    <List sx={{ padding: 0 }}>
      {emails.map((email) => (
        <React.Fragment key={email.id}>
          <ListItemButton 
            alignItems="flex-start"
            onClick={() => onEmailSelect(email.id)}
            selected={selectedEmailId === email.id} // Highlight the selected email
          >
            <ListItemText
              primary={
                <Typography variant="body2" noWrap>
                  {email.sender}
                </Typography>
              }
              secondary={
                <Box>
                  <Typography variant="body1" noWrap sx={{ fontWeight: 'bold' }}>
                    {email.subject}
                  </Typography>
                  <Typography variant="body2" color="text.secondary" noWrap>
                    {email.snippet}
                  </Typography>
                </Box>
              }
            />
          </ListItemButton>
          <Divider component="li" />
        </React.Fragment>
      ))}
    </List>
  );
};

export default EmailListItem;