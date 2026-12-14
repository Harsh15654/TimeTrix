import api, { unwrap } from './api.js';

export const listDepartments = () => unwrap(api.get('/departments'));

export const listPrograms = () => unwrap(api.get('/programs'));
export const createProgram = (body) => unwrap(api.post('/programs', body));
export const updateProgram = (id, body) => unwrap(api.put(`/programs/${id}`, body));
export const deleteProgram = (id) => api.delete(`/programs/${id}`);
