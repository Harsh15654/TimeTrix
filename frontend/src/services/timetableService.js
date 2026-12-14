import api, { unwrap } from './api.js';

/**
 * body:
 * {
 *   academicSession: string,
 *   mode?: 'WHOLE_COLLEGE' | 'PROGRAM' | 'INDIVIDUAL',
 *   classIds?: number[],
 *   programId?: number,
 *   replaceExisting?: boolean
 * }
 */
export async function generateTimetable(body) {
  try {
    const { data } = await api.post(
      '/timetables/generate',
      body,
      { timeout: 120000 }
    );

    return { ok: true, data };
  } catch (error) {
    if (
      error.response?.status === 422 &&
      error.response.data?.reasonCode
    ) {
      return { ok: false, data: error.response.data };
    }

    throw error;
  }
}

export const getReadiness = (params) =>
  unwrap(api.get('/timetables/readiness', { params }));

export const editTimetableEntry = (entryId, body) =>
  unwrap(api.put(`/timetables/entries/${entryId}`, body));

export const listGenerations = () =>
  unwrap(api.get('/timetables'));

export const getGeneration = (id) =>
  unwrap(api.get(`/timetables/${id}`));

export const getConflicts = (id) =>
  unwrap(api.get(`/timetables/${id}/conflicts`));

export const getActiveConflicts = (session) =>
  unwrap(
    api.get('/timetables/conflicts/active', {
      params: { session }
    })
  );

export const getClassTimetable = (classId, generationId) =>
  unwrap(
    api.get(`/timetables/class/${classId}`, {
      params: { generationId }
    })
  );

export const getFacultyTimetable = (facultyId, generationId) =>
  unwrap(
    api.get(`/timetables/faculty/${facultyId}`, {
      params: { generationId }
    })
  );

export const getRoomTimetable = (roomId, generationId) =>
  unwrap(
    api.get(`/timetables/room/${roomId}`, {
      params: { generationId }
    })
  );

export const getDayTimetable = (day, generationId) =>
  unwrap(
    api.get(`/timetables/day/${day}`, {
      params: { generationId }
    })
  );

export const exportUrl = (id) =>
  `/api/timetables/${id}/export/excel`;