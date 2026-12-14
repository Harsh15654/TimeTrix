import axios from 'axios';

// Single Axios instance. baseURL '/api' is forwarded to Spring Boot by the Vite proxy.
const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
});

// Converts an axios promise into a promise of response.data.
export function unwrap(request) {
  return request.then((response) => response.data);
}

// Turns any backend error into a readable sentence for notifications.
export function getErrorMessage(error) {
  if (!error.response) {
    return 'Cannot reach the server. Make sure the Spring Boot backend is running on port 8080.';
  }
  const body = error.response.data ?? {};
  if (Array.isArray(body.details) && body.details.length > 0) {
    return body.details.map((d) => `${d.field}: ${d.message}`).join('; ');
  }
  return body.message || `Request failed with status ${error.response.status}.`;
}

// Converts validation details into { fieldName: message } for inline form errors.
export function getFieldErrors(error) {
  const details = error?.response?.data?.details;
  if (!Array.isArray(details)) return {};
  return Object.fromEntries(details.map((d) => [d.field, d.message]));
}

export default api;
