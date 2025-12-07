import React from 'react';
import { AppBar, Toolbar } from '@mui/material';

const drawerWidth = 260;

const Topbar = () => {
  return (
    <AppBar
      position="fixed"
      sx={{
        width: `calc(100% - ${drawerWidth}px)`,
        ml: `${drawerWidth}px`,
        backgroundColor: 'transparent', // Make top bar invisible
        boxShadow: 'none',
      }}
    >
      <Toolbar />
    </AppBar>
  );
};

export default Topbar;