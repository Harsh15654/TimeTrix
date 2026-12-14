
import api, { unwrap } from './api.js';

export const listTeachingAssignments = (params = {}) =>
  unwrap(api.get('/teaching-assignments', { params }));

export const getTeachingAssignment = (id) =>
  unwrap(api.get(`/teaching-assignments/${id}`));

export const createTeachingAssignment = (body) =>
  unwrap(api.post('/teaching-assignments', body));

export const updateTeachingAssignment = (id, body) =>
  unwrap(api.put(`/teaching-assignments/${id}`, body));

export const deleteTeachingAssignment = (id) =>
  api.delete(`/teaching-assignments/${id}`);
