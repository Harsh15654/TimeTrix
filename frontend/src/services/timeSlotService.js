import api, { unwrap } from './api.js';

export const listTimeSlots = () => unwrap(api.get('/time-slots'));
export const createTimeSlot = (body) => unwrap(api.post('/time-slots', body));
export const updateTimeSlot = (id, body) => unwrap(api.put(`/time-slots/${id}`, body));
export const deleteTimeSlot = (id) => api.delete(`/time-slots/${id}`);
