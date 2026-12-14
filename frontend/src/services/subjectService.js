import api, { unwrap } from './api.js';

export const listSubjects = () => unwrap(api.get('/subjects'));
export const createSubject = (body) => unwrap(api.post('/subjects', body));
export const updateSubject = (id, body) => unwrap(api.put(`/subjects/${id}`, body));
export const deleteSubject = (id) => api.delete(`/subjects/${id}`);
