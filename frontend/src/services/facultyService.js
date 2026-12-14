import api, { unwrap } from './api.js';

export const listFaculty = () => unwrap(api.get('/faculty'));
export const createFaculty = (body) => unwrap(api.post('/faculty', body));
export const updateFaculty = (id, body) => unwrap(api.put(`/faculty/${id}`, body));
export const deleteFaculty = (id) => api.delete(`/faculty/${id}`);

export const getFacultySubjects = (id) => unwrap(api.get(`/faculty/${id}/subjects`));
export const setFacultySubjects = (id, subjectIds) =>
  unwrap(api.put(`/faculty/${id}/subjects`, { subjectIds }));

// Returns [{ timeSlotId, dayOfWeek, periodNumber, reason }] for unavailable slots.
export const getFacultyAvailability = (id) => unwrap(api.get(`/faculty/${id}/availability`));
export const setFacultyAvailability = (id, timeSlotIds) =>
  unwrap(api.put(`/faculty/${id}/availability`, { timeSlotIds }));
