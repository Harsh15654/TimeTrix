import { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import FormField, { inputClass } from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import TimetableGrid from '../components/TimetableGrid.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';
import useFetch from '../hooks/useFetch.js';
import { listClassrooms } from '../services/classroomService.js';
import { listClasses } from '../services/classService.js';
import { listFaculty } from '../services/facultyService.js';
import {
  exportUrl,
  getClassTimetable,
  getDayTimetable,
  getFacultyTimetable,
  getRoomTimetable,
  listGenerations,
} from '../services/timetableService.js';
import { listTimeSlots } from '../services/timeSlotService.js';
import { DAY_OPTIONS, classLabel, toOptions } from '../utils/format.js';

const VIEW_TYPES = [
  { value: 'class', label: 'Class-wise' },
  { value: 'faculty', label: 'Faculty-wise' },
  { value: 'room', label: 'Room-wise' },
  { value: 'day', label: 'Day-wise (all classes)' },
];

export default function ViewTimetablePage() {
  // ?generationId=3 lets other pages link to a specific timetable.
  const [params, setParams] = useSearchParams();
  const generationId = params.get('generationId') || undefined;

  const [viewType, setViewType] = useState('class');
  const [entityId, setEntityId] = useState('');
  const [day, setDay] = useState('MONDAY');

  const generations = useFetch(listGenerations);
  const classes = useFetch(listClasses);
  const faculty = useFetch(listFaculty);
  const rooms = useFetch(listClassrooms);
  const slots = useFetch(listTimeSlots);

  const entityOptions =
    viewType === 'class'
      ? toOptions(classes.data ?? [], classLabel)
      : viewType === 'faculty'
        ? toOptions(faculty.data ?? [], (f) => `${f.employeeCode} - ${f.fullName}`)
        : viewType === 'room'
          ? toOptions(rooms.data ?? [], (r) => `${r.roomCode} - ${r.name}`)
          : [];

  // Select the first entity automatically so the page never opens empty.
  const firstOptionValue = entityOptions[0]?.value ?? '';
  useEffect(() => {
    if (!entityId && firstOptionValue !== '') setEntityId(firstOptionValue);
  }, [entityId, firstOptionValue]);

  const timetable = useFetch(() => {
    if (viewType === 'day') return getDayTimetable(day, generationId);
    if (!entityId) return Promise.resolve([]);
    if (viewType === 'class') return getClassTimetable(entityId, generationId);
    if (viewType === 'faculty') return getFacultyTimetable(entityId, generationId);
    return getRoomTimetable(entityId, generationId);
  }, [viewType, entityId, day, generationId]);

  const activeGeneration = generations.data?.find((g) => g.active);
  const exportId = generationId ?? activeGeneration?.id;

  const onViewChange = (value) => {
    setViewType(value);
    setEntityId('');
  };

  const entityLabel = viewType === 'class' ? 'Class' : viewType === 'faculty' ? 'Faculty' : 'Room';

  return (
    <>
      <PageHeader
        title="View Timetable"
        description="Filter the saved timetable by class, faculty, room or day. Each cell shows subject, session type, batch, room and faculty."
        actions={
          exportId ? (
            <a
              href={exportUrl(exportId)}
              className="inline-flex items-center rounded-lg border border-slate-300 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Export Excel
            </a>
          ) : null
        }
      />

      <Card>
        <div className="mb-5 grid gap-4 md:grid-cols-3">
          <FormField label="Timetable">
            <select
              className={inputClass}
              value={generationId ?? ''}
              onChange={(e) => setParams(e.target.value ? { generationId: e.target.value } : {})}
            >
              <option value="">Active timetable</option>
              {(generations.data ?? []).map((g) => (
                <option key={g.id} value={g.id}>
                  #{g.id} · {g.academicSession} · {g.status}
                  {g.active ? ' (active)' : ''}
                </option>
              ))}
            </select>
          </FormField>

          <FormField label="View">
            <select className={inputClass} value={viewType} onChange={(e) => onViewChange(e.target.value)}>
              {VIEW_TYPES.map((v) => (
                <option key={v.value} value={v.value}>
                  {v.label}
                </option>
              ))}
            </select>
          </FormField>

          {viewType === 'day' ? (
            <FormField label="Day">
              <select className={inputClass} value={day} onChange={(e) => setDay(e.target.value)}>
                {DAY_OPTIONS.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </FormField>
          ) : (
            <FormField label={entityLabel}>
              <select className={inputClass} value={entityId} onChange={(e) => setEntityId(e.target.value)}>
                {entityOptions.map((o) => (
                  <option key={o.value} value={o.value}>
                    {o.label}
                  </option>
                ))}
              </select>
            </FormField>
          )}
        </div>

        {timetable.loading ? (
          <Spinner label="Loading timetable..." />
        ) : timetable.error ? (
          <ErrorState message={timetable.error} onRetry={timetable.refetch} />
        ) : (
          <TimetableGrid
            mode={viewType === 'day' ? 'day' : 'week'}
            slots={slots.data ?? []}
            entries={timetable.data ?? []}
            showClass={viewType !== 'class'}
          />
        )}
      </Card>
    </>
  );
}
