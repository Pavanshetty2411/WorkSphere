import axios from 'axios';

const API_URL = '/api/tasks';

// --- NEW FUNCTION ---
/**
 * Triggers the backend to scan "Work" emails for new tasks.
 * @returns {Promise<boolean>} True if successful.
 */
export const syncTasksFromEmail = async () => {
  try {
    await axios.post(`${API_URL}/sync-from-email`);
    alert('Task sync complete!');
    return true;
  } catch (error) {
    console.error('Failed to sync tasks from email:', error);
    alert('Failed to sync tasks. See console for details.');
    return false;
  }
};
// --- END NEW FUNCTION ---

/**
 * Fetches all tasks for the user (pending and complete).
 * @returns {Promise<Array>} A list of all task objects.
 */
export const getAllTasks = async () => {
  try {
    const response = await axios.get(API_URL);
    return response.data;
  } catch (error) {
    console.error('Failed to fetch all tasks:', error);
    return [];
  }
};

/**
 * Fetches all tasks for the user that are not 100% complete.
 * @returns {Promise<Array>} A list of pending task objects.
 */
export const getPendingTasks = async () => {
  try {
    const response = await axios.get(`${API_URL}/pending`);
    return response.data;
  } catch (error) {
    console.error('Failed to fetch pending tasks:', error);
    return [];
  }
};

/**
 * Updates the progress of a specific task and triggers email notification.
 * @param {number} taskId - The ID of the task to update.
 * @param {number} progress - The new progress percentage (0, 25, 50, 75, 100).
 * @returns {Promise<Object>} The updated task object.
 */
export const updateTaskProgress = async (taskId, progress) => {
  try {
    const response = await axios.put(`${API_URL}/${taskId}/progress`, { progress });
    alert('Progress updated and notification sent!');
    return response.data;
  } catch (error) {
    console.error(`Failed to update task progress for ${taskId}:`, error);
    alert('Failed to update progress.');
    return null;
  }
};

/**
 * Creates a new persistent task.
 * @param {object} taskData - { title, description, assignerEmail, dueDate }
 * @returns {Promise<Object>} The new task object.
 */
export const createTask = async (taskData) => {
  try {
    const response = await axios.post(API_URL, taskData);
    alert('Task created successfully!'); 
    return response.data;
  } catch (error) {
    console.error('Failed to create task:', error);
    alert('Failed to create task.'); 
    return null;
  }
};