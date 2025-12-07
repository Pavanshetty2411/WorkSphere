import React, { useState, useEffect } from 'react';
import { Box, Typography, Paper, Grid, TextField, Button, CircularProgress, Alert, Avatar } from '@mui/material';
import { PersonOutline, BusinessCenter, Tune } from '@mui/icons-material';
import { getUserProfile, updateUserProfile } from '../api/userApi';

// A small, reusable component for section headers
const SectionHeader = ({ icon, title }) => (
    <Box sx={{ display: 'flex', alignItems: 'center', mb: 3, color: 'text.secondary' }}>
        {icon}
        <Typography variant="h6" sx={{ ml: 1, fontWeight: 'bold' }}>
            {title}
        </Typography>
    </Box>
);

const ProfilePage = () => {
  const [profile, setProfile] = useState(null);
  const [loading, setLoading] = useState(true);
  const [isSaving, setIsSaving] = useState(false);
  const [successMessage, setSuccessMessage] = useState('');

  useEffect(() => {
    const fetchProfile = async () => {
      setLoading(true);
      const data = await getUserProfile();
      if (data && data.dateOfBirth) {
        if (Array.isArray(data.dateOfBirth)) {
            const [year, month, day] = data.dateOfBirth;
            data.dateOfBirth = `${year}-${String(month).padStart(2, '0')}-${String(day).padStart(2, '0')}`;
        } else {
            data.dateOfBirth = data.dateOfBirth.split('T')[0];
        }
      }
      setProfile(data);
      setLoading(false);
    };
    fetchProfile();
  }, []);

  const handleChange = (event) => {
    const { name, value } = event.target;
    setProfile(prevProfile => ({
      ...prevProfile,
      [name]: value,
    }));
  };

  const handleSave = async () => {
    setIsSaving(true);
    setSuccessMessage('');
    const updatedProfile = await updateUserProfile(profile);
    if (updatedProfile) {
        setSuccessMessage('Profile updated successfully!');
        // Hide message after 3 seconds
        setTimeout(() => setSuccessMessage(''), 3000);
    }
    setIsSaving(false);
  };

  if (loading || !profile) {
    return (
        <Box sx={{ display: 'flex', justifyContent: 'center', mt: 4 }}>
            <CircularProgress color="secondary" />
        </Box>
    );
  }

  // Get first letter for Avatar
  const avatarLetter = profile.fullName ? profile.fullName[0].toUpperCase() : '?';

  return (
    <Box>
      <Typography variant="h4" gutterBottom sx={{ fontWeight: 'bold', mb: 4 }}>
        My Profile
      </Typography>

      {/* --- PROFILE HEADER --- */}
      <Paper sx={{
          p: 3,
          display: 'flex',
          alignItems: 'center',
          mb: 4,
          backgroundColor: 'rgba(30, 30, 30, 0.6)',
          backdropFilter: 'blur(10px)',
          border: '1px solid rgba(255, 255, 255, 0.1)',
          borderRadius: '16px',
      }}>
          <Avatar sx={{
              width: 64,
              height: 64,
              mr: 3,
              fontSize: '2rem',
              bgcolor: 'primary.main'
          }}>
              {avatarLetter}
          </Avatar>
          <Box>
              <Typography variant="h5" sx={{ fontWeight: 'bold' }}>{profile.fullName}</Typography>
              <Typography color="text.secondary">{profile.email}</Typography>
          </Box>
      </Paper>
      
      {successMessage && <Alert severity="success" sx={{ mb: 3 }}>{successMessage}</Alert>}

      <Grid container spacing={4}>
          {/* --- PERSONAL & WORK DETAILS --- */}
          <Grid item xs={12} md={8}>
            <Paper sx={{
                p: { xs: 2, md: 4 },
                backgroundColor: 'rgba(30, 30, 30, 0.6)',
                backdropFilter: 'blur(10px)',
                border: '1px solid rgba(255, 255, 255, 0.1)',
                borderRadius: '16px',
                height: '100%'
            }}>
                <SectionHeader icon={<PersonOutline />} title="About Me" />
                <Grid container spacing={3}>
                    <Grid item xs={12} md={6}>
                        <TextField label="Date of Birth" name="dateOfBirth" type="date" fullWidth value={profile.dateOfBirth || ''} onChange={handleChange} InputLabelProps={{ shrink: true }} sx={{ colorScheme: 'dark' }} />
                    </Grid>
                    <Grid item xs={12} md={6}>
                        <TextField label="Phone Number" name="phoneNumber" fullWidth value={profile.phoneNumber || ''} onChange={handleChange} />
                    </Grid>
                    <Grid item xs={12} md={6}>
                        <TextField label="Working Company" name="workingCompany" fullWidth value={profile.workingCompany || ''} onChange={handleChange} />
                    </Grid>
                    <Grid item xs={12} md={6}>
                        <TextField label="Position" name="position" fullWidth value={profile.position || ''} onChange={handleChange} />
                    </Grid>
                </Grid>
            </Paper>
          </Grid>
          
          {/* --- PREFERENCES --- */}
          <Grid item xs={12} md={4}>
            <Paper sx={{
                p: { xs: 2, md: 4 },
                backgroundColor: 'rgba(30, 30, 30, 0.6)',
                backdropFilter: 'blur(10px)',
                border: '1px solid rgba(255, 255, 255, 0.1)',
                borderRadius: '16px',
                height: '100%'
            }}>
                <SectionHeader icon={<Tune />} title="Preferences" />
                <TextField
                  label="Routine Start Time"
                  name="preferredRoutineStartTime"
                  type="time"
                  fullWidth
                  value={profile.preferredRoutineStartTime || ''}
                  onChange={handleChange}
                  InputLabelProps={{ shrink: true }}
                  sx={{ colorScheme: 'dark' }}
                />
            </Paper>
          </Grid>
      </Grid>
      
      {/* --- SAVE BUTTON --- */}
      <Box sx={{ display: 'flex', justifyContent: 'flex-end', mt: 4 }}>
        <Button 
            variant="contained" 
            onClick={handleSave} 
            disabled={isSaving}
            sx={{ 
                py: 1.5, 
                px: 5, 
                borderRadius: '12px',
                fontWeight: 'bold',
                fontSize: '1rem'
            }}
        >
          {isSaving ? <CircularProgress size={26} color="inherit" /> : 'Save Changes'}
        </Button>
      </Box>

    </Box>
  );
};

export default ProfilePage;