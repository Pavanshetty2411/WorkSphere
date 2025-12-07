import axios from 'axios';

const API_URL = '/api/routines';

/**
 * Fetches the daily routine for a specific date.
 * @param {string} date - The date in 'YYYY-MM-DD' format.
 * @returns {Promise<Object>} The routine data.
 */
export const getRoutineForDate = async (date) => {
  try {
    const response = await axios.get(API_URL, {
      params: { date },
    });
    return response.data;
  } catch (error) {
    console.error('Failed to fetch routine:', error);
    return null;
  }
};

/**
 * Updates an existing routine item.
 * @param {number} itemId - The ID of the item to update.
 * @param {object} itemData - The updated data (taskDescription, startTime, endTime).
 * @returns {Promise<Object>} The updated routine item.
 */
export const updateRoutineItem = async (itemId, itemData) => {
  try {
    const response = await axios.put(`${API_URL}/items/${itemId}`, itemData);
    return response.data;
  } catch (error) {
    console.error(`Failed to update item ${itemId}:`, error);
    return null;
  }
};

/**
 * Deletes a routine item.
 * @param {number} itemId - The ID of the item to delete.
 * @returns {Promise<boolean>} True if successful.
 */
export const deleteRoutineItem = async (itemId) => {
  try {
    await axios.delete(`${API_URL}/items/${itemId}`);
    return true;
  } catch (error) {
    console.error(`Failed to delete item ${itemId}:`, error);
    return false;
  }
};

/**
 * Adds a new manual task to a routine.
 * @param {number} routineId - The ID of the parent routine.
 * @param {object} itemData - The new task data.
 * @returns {Promise<Object>} The newly created routine item.
 */
export const addRoutineItem = async (routineId, itemData) => {
  try {
    const response = await axios.post(`${API_URL}/${routineId}/items`, itemData);
    return response.data;
  } catch (error) {
    console.error('Failed to add new task:', error);
    return null;
  }
};

/**
 * Generates a new routine for a specific date.
 * @param {string} date - The date in 'YYYY-MM-DD' format.
 * @returns {Promise<Object>} The newly generated routine data.
 */
export const generateRoutine = async (date) => {
    try {
        const response = await axios.post(`${API_URL}/generate`, null, {
            params: { date },
        });
        return response.data;
    } catch (error) {
        console.error('Failed to generate routine:', error);
        return null;
    }
};

/**
 * Marks a specific routine item as complete.
 * @param {number} itemId - The ID of the routine item.
 * @returns {Promise<Object>} The updated routine item.
 */
export const markItemAsComplete = async (itemId) => {
  try {
    const response = await axios.patch(`${API_URL}/items/${itemId}/complete`);
    return response.data;
  } catch (error) {
    console.error(`Failed to mark item ${itemId} as complete:`, error);
    return null;
  }
};