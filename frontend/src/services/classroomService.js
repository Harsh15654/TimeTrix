import api, { unwrap } from './api.js';

export const listClassrooms = () => unwrap(api.get('/classrooms'));
export const createClassroom = (body) => unwrap(api.post('/classrooms', body));
export const updateClassroom = (id, body) => unwrap(api.put(`/classrooms/${id}`, body));
export const deleteClassroom = (id) => api.delete(`/classrooms/${id}`);
