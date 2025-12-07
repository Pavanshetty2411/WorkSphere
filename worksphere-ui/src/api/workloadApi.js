import axios from 'axios';

const API_URL = '/api/workload/stats';

/**
 * Fetches calculated workload statistics.
 * @param {string} period - The time frame for the stats ('daily' or 'weekly').
 * @returns {Promise<Object>} An object containing all the calculated metrics.
 */
export const getWorkloadStats = async (period = 'weekly') => {
  try {
    const response = await axios.get(API_URL, {
      params: { period },
    });
    return response.data;
  } catch (error) {
    console.error(`Failed to fetch workload stats for period "${period}":`, error);
    return null;
  }
};