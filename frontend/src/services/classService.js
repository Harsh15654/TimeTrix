import api, { unwrap } from './api.js';

export const listClasses = (programId) =>
  unwrap(api.get('/classes', { params: { programId: programId || undefined } }));
export const createClass = (body) => unwrap(api.post('/classes', body));
export const updateClass = (id, body) => unwrap(api.put(`/classes/${id}`, body));
export const deleteClass = (id) => api.delete(`/classes/${id}`);

export const getClassSubjects = (id) => unwrap(api.get(`/classes/${id}/subjects`));
export const setClassSubjects = (id, subjectIds) =>
  unwrap(api.put(`/classes/${id}/subjects`, { subjectIds }));
