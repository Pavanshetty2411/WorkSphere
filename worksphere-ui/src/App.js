import React, { useState } from 'react'; // Import useState
import { BrowserRouter as Router, Route, Routes } from 'react-router-dom';
import { Box, CssBaseline, ThemeProvider, createTheme, Toolbar, Fab } from '@mui/material'; // Import Fab
import ChatIcon from '@mui/icons-material/Chat'; // Import ChatIcon
import Sidebar from './components/layout/Sidebar';
import ChatWindow from './components/chat/ChatWindow'; // Import ChatWindow

// Import page components...
import DashboardPage from './pages/DashboardPage';
import RoutinePage from './pages/RoutinePage';
import EmailPage from './pages/EmailPage';
import CalendarPage from './pages/CalendarPage';
import WorkloadPage from './pages/WorkloadPage';
import ProfilePage from './pages/ProfilePage';
import TasksPage from './pages/TasksPage'; // --- 1. ADD THIS IMPORT ---

// Theme remains the same...
const theme = createTheme({
  palette: {
    mode: 'dark',
    primary: { main: '#8E44AD' },
    secondary: { main: '#03DAC6' },
    background: {
      default: '#121212',
      paper: 'rgba(255, 255, 255, 0.05)',
    },
    text: { primary: '#EAEAEA', secondary: '#A9A9A9' }
  },
  typography: {
      fontFamily: '"Inter", "Roboto", "Helvetica", "Arial", sans-serif',
      h4: { fontWeight: 700 }
  }
});

function App() {
  // State to manage chat window visibility
  const [chatOpen, setChatOpen] = useState(false);

  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <Box className="gradient-bg">
        <Box className="gradient-bg-ball1"></Box>
        <Box className="gradient-bg-ball2"></Box>
        <Box className="gradient-bg-ball3"></Box>
      </Box>

      <Router>
        <Box sx={{ display: 'flex', height: '100vh', overflow: 'hidden', backdropFilter: 'blur(100px)' }}>
          <Sidebar />
          <Box
            component="main"
            sx={{ flexGrow: 1, p: 3, overflowY: 'auto', minWidth: 0, position: 'relative' }} // Added position relative
          >
            <Toolbar /> {/* Spacer */}
            <Routes>
              <Route path="/" element={<DashboardPage />} />
              <Route path="/routine" element={<RoutinePage />} />
              <Route path="/email" element={<EmailPage />} />
              <Route path="/calendar" element={<CalendarPage />} />
              <Route path="/workload" element={<WorkloadPage />} />
              <Route path="/profile" element={<ProfilePage />} />
              {/* --- 2. ADD THIS NEW ROUTE --- */}
              <Route path="/tasks" element={<TasksPage />} /> 
            </Routes>

             {/* Floating Action Button to toggle Chat */}
             <Fab
                color="secondary"
                aria-label="chat"
                onClick={() => setChatOpen(!chatOpen)}
                sx={{
                    position: 'fixed', // Changed from absolute
                    bottom: 24,
                    right: 24,
                    zIndex: 1250 // Below chat window but above content
                }}
             >
                 <ChatIcon />
            </Fab>

          </Box>
        </Box>

        {/* Render Chat Window */}
        <ChatWindow open={chatOpen} onClose={() => setChatOpen(false)} />

      </Router>
    </ThemeProvider>
  );
}

export default App;