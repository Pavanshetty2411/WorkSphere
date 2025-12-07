import React, { useState, useEffect } from 'react';
import { List, ListItem, ListItemButton, ListItemText, CircularProgress, Typography } from '@mui/material';
import { getEmailClusters } from '../../api/emailApi';

const EmailClusterList = ({ onClusterSelect, selectedCluster }) => {
  const [clusters, setClusters] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const fetchAndSortClusters = async () => {
      const clusterData = await getEmailClusters();
      
      // --- NEW SORTING LOGIC ---
      const specialClusters = ['All Mail', 'Sent'];
      const othersCluster = 'Others';

      // Filter out the special clusters and 'Others' to sort the rest
      const remainingClusters = clusterData
        .filter(c => !specialClusters.includes(c) && c !== othersCluster)
        .sort(); // Sort the remaining clusters alphabetically

      // Check if 'Others' exists in the fetched data
      const hasOthers = clusterData.includes(othersCluster);

      // Combine the lists in the desired order
      const sortedClusters = [
        'All Mail', 
        'Sent', 
        ...remainingClusters, 
        ...(hasOthers ? [othersCluster] : [])
      ];

      setClusters(sortedClusters);
      setLoading(false);
    };

    fetchAndSortClusters();
  }, []);

  if (loading) {
    return <CircularProgress />;
  }

  if (clusters.length === 0) {
    return <Typography sx={{ p: 2 }}>No email clusters found.</Typography>;
  }

  return (
    <List>
      {clusters.map((clusterName) => (
        <ListItem key={clusterName} disablePadding>
          <ListItemButton 
            onClick={() => onClusterSelect(clusterName)}
            selected={selectedCluster === clusterName}
          >
            <ListItemText primary={clusterName} />
          </ListItemButton>
        </ListItem>
      ))}
    </List>
  );
};

export default EmailClusterList;