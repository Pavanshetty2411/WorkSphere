import axios from 'axios';

const CLUSTER_API_URL = '/api/email-clusters';
const EMAIL_API_URL = '/api/emails';

/**
 * Fetches the list of all unique email cluster names for the user.
 * @returns {Promise<Array<string>>} A list of cluster names.
 */
export const getEmailClusters = async () => {
  try {
    const response = await axios.get(CLUSTER_API_URL);
    return response.data;
  } catch (error) {
    console.error('Failed to fetch email clusters:', error);
    return [];
  }
};

/**
 * Fetches a paginated list of all emails belonging to a specific cluster.
 * @param {string} clusterName - The name of the cluster to fetch emails from.
 * @returns {Promise<Object>} A page object containing the emails.
 */
export const getEmailsByCluster = async (clusterName) => {
  try {
    const response = await axios.get(`${CLUSTER_API_URL}/${clusterName}/emails`);
    return response.data;
  } catch (error) {
    console.error(`Failed to fetch emails for cluster ${clusterName}:`, error);
    return { content: [] };
  }
};

/**
 * Triggers the backend to sync emails from the user's Gmail account.
 */
export const syncEmails = async () => {
    try {
        await axios.post(`${EMAIL_API_URL}/sync`);
    } catch (error) {
        console.error('Failed to sync emails:', error);
    }
};

/**
 * Fetches all emails for the user, paginated.
 * @returns {Promise<Object>} A page object containing the emails.
 */
export const getAllEmails = async () => {
  try {
    const response = await axios.get(EMAIL_API_URL);
    return response.data;
  } catch (error) {
    console.error('Failed to fetch all emails:', error);
    return { content: [] };
  }
};

/**
 * Fetches a single email by its ID.
 * @param {string} emailId - The ID of the email to fetch.
 * @returns {Promise<Object>} The email object.
 */
export const getEmailById = async (emailId) => {
  try {
    const response = await axios.get(`${EMAIL_API_URL}/${emailId}`);
    return response.data;
  } catch (error) {
    console.error(`Failed to fetch email with ID ${emailId}:`, error);
    return null;
  }
};

// ... (all other existing functions)

/**
 * Sends a new email.
 * @param {object} emailData - The email data (recipient, subject, body).
 * @returns {Promise<Object>} The response data or null on failure.
 */
export const sendEmail = async (emailData) => {
  try {
    const response = await axios.post(`${EMAIL_API_URL}/send`, emailData);
    alert('Email sent successfully!');
    return response.data;
  } catch (error) {
    console.error('Failed to send email:', error);
    alert('Failed to send email. Please check the recipient address and try again.');
    return null;
  }
};