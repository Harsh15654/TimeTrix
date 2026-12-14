import { useEffect, useState } from 'react';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import { inputClass } from '../components/FormField.jsx';
import FormField from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import { EmptyState, ErrorState, Spinner } from '../components/StateViews.jsx';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import { getErrorMessage } from '../services/api.js';
import { getFacultyAvailability, listFaculty, setFacultyAvailability } from '../services/facultyService.js';
import { listTimeSlots } from '../services/timeSlotService.js';
import { DAY_ORDER, formatDay, formatEnum, formatTime } from '../utils/format.js';

export default function AvailabilityPage() {
  const { notify } = useNotification();
  const faculty = useFetch(listFaculty);
  const slots = useFetch(listTimeSlots);
  const [facultyId, setFacultyId] = useState('');
  const [unavailable, setUnavailable] = useState(new Set());
  const [saving, setSaving] = useState(false);

  const availability = useFetch(
    () => (facultyId ? getFacultyAvailability(facultyId) : Promise.resolve([])),
    [facultyId]
  );

  // When the saved availability for the selected faculty arrives, load it into the grid.
  useEffect(() => {
    setUnavailable(new Set((availability.data ?? []).map((a) => a.timeSlotId)));
  }, [availability.data]);

  if (faculty.error || slots.error) {
    return (
      <ErrorState
        message={faculty.error || slots.error}
        onRetry={() => {
          faculty.refetch();
          slots.refetch();
        }}
      />
    );
  }
  if (!faculty.data || !slots.data) return <Spinner />;

  const allSlots = slots.data;
  const days = DAY_ORDER.filter((d) => allSlots.some((s) => s.dayOfWeek === d));
  const periods = [...new Set(allSlots.map((s) => s.periodNumber))].sort((a, b) => a - b);
  const slotAt = (day, period) => allSlots.find((s) => s.dayOfWeek === day && s.periodNumber === period);

  const toggle = (slotId) => {
    setUnavailable((prev) => {
      const next = new Set(prev);
      if (next.has(slotId)) next.delete(slotId);
      else next.add(slotId);
      return next;
    });
  };

  const save = async () => {
    setSaving(true);
    try {
      await setFacultyAvailability(facultyId, [...unavailable]);
      notify('Availability saved.');
      availability.refetch();
    } catch (err) {
      notify(getErrorMessage(err), 'error');
    } finally {
      setSaving(false);
    }
  };

  return (
    <>
      <PageHeader
        title="Faculty Availability"
        description="Mark the periods when a faculty member cannot teach. The generator never schedules them then."
      />

      <Card>
        <div className="mb-5 flex flex-wrap items-end gap-4">
          <FormField label="Faculty member">
            <select
              className={`${inputClass} w-80`}
              value={facultyId}
              onChange={(e) => setFacultyId(e.target.value)}
            >
              <option value="">Select faculty...</option>
              {faculty.data.map((f) => (
                <option key={f.id} value={f.id}>
                  {f.employeeCode} - {f.fullName}
                </option>
              ))}
            </select>
          </FormField>
          {facultyId && (
            <div className="flex gap-2">
              <Button variant="secondary" onClick={() => setUnavailable(new Set())}>
                Clear all
              </Button>
              <Button onClick={save} disabled={saving}>
                {saving ? 'Saving...' : 'Save availability'}
              </Button>
            </div>
          )}
        </div>

        {!facultyId ? (
          <EmptyState title="Select a faculty member" message="Their weekly grid will appear here." />
        ) : availability.loading && !availability.data ? (
          <Spinner label="Loading availability..." />
        ) : (
          <>
            <div className="mb-3 flex gap-4 text-xs text-slate-600">
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded bg-emerald-200" /> Available
              </span>
              <span className="flex items-center gap-2">
                <span className="h-3 w-3 rounded bg-red-200" /> Unavailable (click to toggle)
              </span>
            </div>
            <div className="overflow-x-auto rounded-lg border border-slate-200">
              <table className="min-w-full border-collapse text-sm">
                <thead className="bg-slate-50">
                  <tr>
                    <th className="p-3 text-left font-semibold text-slate-600">Period</th>
                    {days.map((d) => (
                      <th key={d} className="p-3 text-left font-semibold text-slate-600">
                        {formatDay(d)}
                      </th>
                    ))}
                  </tr>
                </thead>
                <tbody>
                  {periods.map((period) => {
                    const sample = allSlots.find((s) => s.periodNumber === period);
                    return (
                      <tr key={period} className="border-t border-slate-100">
                        <td className="whitespace-nowrap p-3 text-xs text-slate-500">
                          <div className="font-semibold text-slate-700">Period {period}</div>
                          {formatTime(sample.startTime)} - {formatTime(sample.endTime)}
                        </td>
                        {days.map((day) => {
                          const slot = slotAt(day, period);
                          if (!slot) return <td key={day} className="p-2 text-center text-slate-300">-</td>;
                          if (slot.slotType !== 'TEACHING') {
                            return (
                              <td key={day} className="bg-slate-100 p-2 text-center text-xs text-slate-500">
                                {formatEnum(slot.slotType)}
                              </td>
                            );
                          }
                          const blocked = unavailable.has(slot.id);
                          return (
                            <td key={day} className="p-2">
                              <button
                                type="button"
                                onClick={() => toggle(slot.id)}
                                className={`w-full rounded-md px-2 py-2 text-xs font-medium transition ${
                                  blocked ? 'bg-red-200 text-red-800 hover:bg-red-300' : 'bg-emerald-200 text-emerald-900 hover:bg-emerald-300'
                                }`}
                              >
                                {blocked ? 'Unavailable' : 'Available'}
                              </button>
                            </td>
                          );
                        })}
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </>
        )}
      </Card>
    </>
  );
}
