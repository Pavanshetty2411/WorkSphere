import axios from 'axios';

const API_URL = '/api/chatbot';

/**
 * Sends a user query to the chatbot backend.
 * @param {string} query - The user's text message.
 * @returns {Promise<string>} The chatbot's response message.
 */
export const sendQuery = async (query) => {
  try {
    const response = await axios.post(`${API_URL}/query`, { query });
    // Assuming the backend sends { "response": "..." }
    return response.data.response || "Sorry, I didn't get a valid response.";
  } catch (error) {
    console.error('Failed to send query to chatbot:', error);
    const errorMsg = error.response?.data?.message || error.message || 'An unknown error occurred.';
    return `Error: ${errorMsg}`;
  }
};