import axios from 'axios';

const API_URL = '/api/calendar';

/**
 * Fetches calendar events for a given time range.
 * @param {string} start - The start ISO date-time string.
 * @param {string} end - The end ISO date-time string.
 * @returns {Promise<Array>} A list of event objects.
 */
export const getEventsInRange = async (start, end) => {
  try {
    const response = await axios.get(`${API_URL}/events`, {
      params: { start, end },
    });
    return response.data;
  } catch (error) {
    console.error('Failed to fetch events:', error);
    return [];
  }
};

/**
 * Creates a new calendar event.
 * @param {object} eventData - The event data (title, description, startTime, endTime).
 * @returns {Promise<Object>} The newly created event object.
 */
export const createEvent = async (eventData) => {
  try {
    const response = await axios.post(`${API_URL}/events`, eventData);
    return response.data;
  } catch (error) {
    console.error('Failed to create event:', error);
    if (error.response && error.response.status === 409) {
      alert('Error: An event already exists at this time.');
    }
    return null;
  }
};

/**
 * Triggers the backend to sync with Google Calendar and process meeting emails.
 * @returns {Promise<boolean>} True if successful, false otherwise.
 */
export const syncCalendar = async () => {
  try {
    await axios.post(`${API_URL}/sync`);
    return true;
  } catch (error) {
    console.error("--- DETAILED SYNC ERROR RECEIVED FROM BACKEND ---");
    if (error.response) {
      console.error("Status Code:", error.response.status);
      console.error("Error Data:", error.response.data);
    } else {
      console.error('Error Message:', error.message);
    }
    console.error("-------------------------------------------------");
    alert('An error occurred during sync. See console for details.');
    return false;
  }
};

/**
 * Updates an existing calendar event.
 * @param {string} eventId - The ID of the event to update.
 * @param {object} eventData - The updated event data.
 * @returns {Promise<Object>} The updated event object.
 */
export const updateEvent = async (eventId, eventData) => {
    try {
        const response = await axios.put(`${API_URL}/events/${eventId}`, eventData);
        return response.data;
    } catch (error) {
        console.error(`Failed to update event ${eventId}:`, error);
        return null;
    }
};

/**
 * Deletes a calendar event.
 * @param {string} eventId - The ID of the event to delete.
 * @returns {Promise<boolean>} True if successful, false otherwise.
 */
export const deleteEvent = async (eventId) => {
    try {
        await axios.delete(`${API_URL}/events/${eventId}`);
        return true;
    } catch (error) {
        console.error(`Failed to delete event ${eventId}:`, error);
        return false;
    }
};