import api, { unwrap } from './api.js';

export const getDashboardSummary = () => unwrap(api.get('/dashboard/summary'));
