
import { useEffect, useState } from 'react';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import FormField, { inputClass } from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import { EmptyState, ErrorState, Spinner } from '../components/StateViews.jsx';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import { getErrorMessage } from '../services/api.js';
import {
  getFacultyAvailability,
  listFaculty,
  setFacultyAvailability,
} from '../services/facultyService.js';
import { listTimeSlots } from '../services/timeSlotService.js';
import {
  DAY_ORDER,
  formatDay,
  formatEnum,
  formatTime,
} from '../utils/format.js';

function SummaryItem({ label, value, note, accent }) {
  return (
    <div className="tt-availability-summary-item">
      <div className={`tt-availability-summary-icon tt-availability-accent-${accent}`}>
        <span />
      </div>
      <div className="min-w-0">
        <p className="tt-availability-summary-label">{label}</p>
        <p className="tt-availability-summary-value">{value}</p>
        <p className="tt-availability-summary-note">{note}</p>
      </div>
    </div>
  );
}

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

  useEffect(() => {
    setUnavailable(
      new Set((availability.data ?? []).map((a) => a.timeSlotId))
    );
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

  const days = DAY_ORDER.filter((day) =>
    allSlots.some((slot) => slot.dayOfWeek === day)
  );

  const periods = [
    ...new Set(allSlots.map((slot) => slot.periodNumber)),
  ].sort((a, b) => a - b);

  const teachingSlots = allSlots.filter(
    (slot) => slot.slotType === 'TEACHING'
  );

  const unavailableCount = teachingSlots.filter(
    (slot) => unavailable.has(slot.id)
  ).length;

  const availableCount = teachingSlots.length - unavailableCount;

  const selectedFaculty = faculty.data.find(
    (f) => String(f.id) === String(facultyId)
  );

  const slotAt = (day, period) =>
    allSlots.find(
      (slot) =>
        slot.dayOfWeek === day && slot.periodNumber === period
    );

  const toggle = (slotId) => {
    setUnavailable((prev) => {
      const next = new Set(prev);

      if (next.has(slotId)) next.delete(slotId);
      else next.add(slotId);

      return next;
    });
  };

  const save = async () => {
    if (!facultyId) return;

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

  const clearAll = () => {
    setUnavailable(new Set());
  };

  return (
    <>
      <PageHeader
        title="Faculty Availability"
        description="Configure weekly teaching availability for each faculty member. The timetable generator respects these restrictions."
      />

      <section className="tt-availability-summary">
        <SummaryItem
          label="Teaching slots"
          value={teachingSlots.length}
          note="Total weekly teaching periods"
          accent="blue"
        />
        <SummaryItem
          label="Available"
          value={facultyId ? availableCount : '—'}
          note="Periods available for teaching"
          accent="green"
        />
        <SummaryItem
          label="Unavailable"
          value={facultyId ? unavailableCount : '—'}
          note="Blocked teaching periods"
          accent="amber"
        />
        <SummaryItem
          label="Faculty members"
          value={faculty.data.length}
          note="Registered faculty"
          accent="teal"
        />
      </section>

      <Card className="tt-availability-card">
        <div className="tt-availability-toolbar">
          <div className="tt-availability-select">
            <FormField label="Select faculty member">
              <select
                className={`${inputClass} tt-availability-faculty-select`}
                value={facultyId}
                onChange={(e) => setFacultyId(e.target.value)}
              >
                <option value="">Choose a faculty member...</option>
                {faculty.data.map((f) => (
                  <option key={f.id} value={f.id}>
                    {f.employeeCode} - {f.fullName}
                  </option>
                ))}
              </select>
            </FormField>
          </div>

          {facultyId && (
            <div className="tt-availability-toolbar-actions">
              <Button
                variant="secondary"
                onClick={clearAll}
                disabled={saving || unavailable.size === 0}
              >
                Clear all
              </Button>

              <Button onClick={save} disabled={saving}>
                {saving ? 'Saving...' : 'Save availability'}
              </Button>
            </div>
          )}
        </div>

        {selectedFaculty && (
          <div className="tt-availability-faculty-info">
            <div className="tt-availability-avatar">
              {selectedFaculty.fullName?.charAt(0)?.toUpperCase() || 'F'}
            </div>

            <div>
              <p className="tt-availability-faculty-name">
                {selectedFaculty.fullName}
              </p>
              <p className="tt-availability-faculty-code">
                {selectedFaculty.employeeCode}
              </p>
            </div>

            <span className="tt-availability-info-label">
              Availability configuration
            </span>
          </div>
        )}

        {!facultyId ? (
          <EmptyState
            title="Select a faculty member"
            message="Choose a faculty member above to view and configure their weekly availability."
          />
        ) : availability.loading && !availability.data ? (
          <Spinner label="Loading faculty availability..." />
        ) : availability.error && !availability.data ? (
          <ErrorState
            message={availability.error}
            onRetry={availability.refetch}
          />
        ) : (
          <>
            <div className="tt-availability-grid-heading">
              <div>
                <h3>Weekly availability grid</h3>
                <p>
                  Click a teaching period to mark it available or unavailable.
                </p>
              </div>

              <div className="tt-availability-legend">
                <span>
                  <i className="tt-availability-legend-available" />
                  Available
                </span>
                <span>
                  <i className="tt-availability-legend-unavailable" />
                  Unavailable
                </span>
                <span>
                  <i className="tt-availability-legend-break" />
                  Break / Lunch
                </span>
              </div>
            </div>

            <div className="tt-availability-table-wrap">
              <table className="tt-availability-table">
                <thead>
                  <tr>
                    <th className="tt-availability-period-heading">
                      Period
                    </th>

                    {days.map((day) => (
                      <th key={day}>{formatDay(day)}</th>
                    ))}
                  </tr>
                </thead>

                <tbody>
                  {periods.map((period) => {
                    const sample = allSlots.find(
                      (slot) => slot.periodNumber === period
                    );

                    return (
                      <tr key={period}>
                        <td className="tt-availability-period-cell">
                          <strong>Period {period}</strong>
                          <span>
                            {formatTime(sample?.startTime)} – {formatTime(sample?.endTime)}
                          </span>
                        </td>

                        {days.map((day) => {
                          const slot = slotAt(day, period);

                          if (!slot) {
                            return (
                              <td
                                key={day}
                                className="tt-availability-empty-cell"
                              >
                                <span>—</span>
                              </td>
                            );
                          }

                          if (slot.slotType !== 'TEACHING') {
                            return (
                              <td key={day}>
                                <div className={`tt-availability-nonteaching tt-availability-${String(slot.slotType).toLowerCase()}`}>
                                  {formatEnum(slot.slotType)}
                                </div>
                              </td>
                            );
                          }

                          const blocked = unavailable.has(slot.id);

                          return (
                            <td key={day}>
                              <button
                                type="button"
                                onClick={() => toggle(slot.id)}
                                disabled={saving}
                                aria-pressed={!blocked}
                                aria-label={`${formatDay(day)}, period ${period}: ${blocked ? 'Unavailable' : 'Available'}`}
                                className={`tt-availability-toggle ${
                                  blocked
                                    ? 'is-unavailable'
                                    : 'is-available'
                                }`}
                              >
                                <span className="tt-availability-toggle-dot" />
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

            <div className="tt-availability-footer">
              <p>
                <strong>{unavailableCount}</strong> of{' '}
                <strong>{teachingSlots.length}</strong> teaching periods
                marked unavailable.
              </p>
              <span>Remember to save your changes.</span>
            </div>
          </>
        )}
      </Card>
    </>
  );
}
