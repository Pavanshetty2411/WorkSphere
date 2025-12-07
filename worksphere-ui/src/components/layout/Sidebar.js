import React from 'react';
import { Drawer, List, ListItem, ListItemButton, ListItemIcon, ListItemText, Box, Typography } from '@mui/material';
// --- 1. ADD TaskAlt ICON ---
import { Dashboard, EventNote, Email, CalendarToday, BarChart, Person, TaskAlt } from '@mui/icons-material';
import { NavLink } from 'react-router-dom';

const drawerWidth = 260;

const menuItems = [
    { text: 'Dashboard', icon: <Dashboard />, path: '/' },
    { text: 'Daily Routine', icon: <EventNote />, path: '/routine' },
    { text: 'Email', icon: <Email />, path: '/email' },
    { text: 'Calendar', icon: <CalendarToday />, path: '/calendar' },
    { text: 'Workload', icon: <BarChart />, path: '/workload' },
    // --- 2. ADD THIS NEW LINE ---
    { text: 'Tasks', icon: <TaskAlt />, path: '/tasks' },
    { text: 'Profile', icon: <Person />, path: '/profile' },
];

// ... (rest of the file is unchanged) ...

const WorkSphereLogo = () => (
    <Box sx={{ display: 'flex', alignItems: 'center', p: 2, justifyContent: 'center' }}>
        <svg width="40" height="40" viewBox="0 0 256 256" xmlns="http://www.w3.org/2000/svg">
            <defs>
                <linearGradient id="grad1" x1="0%" y1="0%" x2="100%" y2="100%">
                    <stop offset="0%" style={{stopColor: '#8E44AD', stopOpacity:1}} />
                    <stop offset="100%" style={{stopColor: '#03DAC6', stopOpacity:1}} />
                </linearGradient>
            </defs>
            <path fill="url(#grad1)" d="M128 24a104 104 0 1 0 104 104A104.11 104.11 0 0 0 128 24Zm0 192a88 88 0 1 1 88-88a88.1 88.1 0 0 1-88 88Z"/>
            <path fill="url(#grad1)" d="M168 68.32a87.81 87.81 0 0 1 20.68 59.68h-20.68a67.81 67.81 0 0 0-15.75-44.55Z M88 187.68a87.81 87.81 0 0 1-20.68-59.68h20.68a67.81 67.81 0 0 0 15.75 44.55Z M128 40a87.67 87.67 0 0 1 59.68 20.68L172.55 76.4a67.73 67.73 0 0 0-89.1 0L68.32 60.68A87.67 87.67 0 0 1 128 40Z M128 216a87.67 87.67 0 0 1-59.68-20.68l15.13-15.72a67.73 67.73 0 0 0 89.1 0l15.13 15.72A87.67 87.67 0 0 1 128 216Z"/>
        </svg>
        <Typography variant="h6" sx={{ ml: 1.5, fontWeight: 'bold', color: '#EAEAEA' }}>
            WorkSphere
        </Typography>
    </Box>
);


const Sidebar = () => {
  return (
    <Drawer
      variant="permanent"
      sx={{
        width: drawerWidth,
        flexShrink: 0,
        '& .MuiDrawer-paper': {
          width: drawerWidth,
          boxSizing: 'border-box',
          backgroundColor: 'rgba(30, 30, 30, 0.5)', 
          borderRight: '1px solid rgba(255, 255, 255, 0.12)',
          backdropFilter: 'blur(10px)',
        },
      }}
    >
        <WorkSphereLogo />
      <List>
        {menuItems.map((item) => (
          <ListItem key={item.text} disablePadding sx={{ my: 0.5 }}>
            <ListItemButton
                component={NavLink}
                to={item.path}
                end={item.path === '/'}
                sx={{
                    mx: 2,
                    borderRadius: '8px',
                    '&.active': {
                        backgroundColor: 'rgba(142, 68, 173, 0.2)',
                        '& .MuiListItemIcon-root': {
                            color: '#EAEAEA'
                        },
                         // --- THIS IS THE CORRECTED LINE ---
                         borderLeft: `3px solid #8E44AD`
                    },
                    '&:hover': {
                         backgroundColor: 'rgba(142, 68, 173, 0.1)',
                    }
                }}
            >
              <ListItemIcon sx={{ color: '#A9A9A9', minWidth: '40px' }}>
                {item.icon}
              </ListItemIcon>
              <ListItemText primary={item.text} />
            </ListItemButton>
          </ListItem>
        ))}
      </List>
    </Drawer>
  );
};

export default Sidebar;