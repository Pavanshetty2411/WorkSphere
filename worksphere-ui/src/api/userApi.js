import axios from 'axios';

const API_URL = '/api/users/me';

/**
 * Fetches the current user's profile data.
 * @returns {Promise<Object>} The user data object.
 */
export const getUserProfile = async () => {
  try {
    const response = await axios.get(API_URL);
    return response.data;
  } catch (error) {
    console.error('Failed to fetch user profile:', error);
    return null;
  }
};

/**
 * Updates the current user's profile data.
 * @param {object} userData - The updated user data.
 * @returns {Promise<Object>} The updated user object.
 */
export const updateUserProfile = async (userData) => {
  try {
    const response = await axios.put(API_URL, userData);
    alert('Profile updated successfully!');
    return response.data;
  } catch (error) {
    console.error('Failed to update user profile:', error);
    alert('Failed to update profile. Please try again.');
    return null;
  }
};