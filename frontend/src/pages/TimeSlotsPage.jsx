
import { useState } from 'react';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import FormModal from '../components/FormModal.jsx';
import { inputClass } from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';
import useDelete from '../hooks/useDelete.js';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import {
  createTimeSlot,
  deleteTimeSlot,
  listTimeSlots,
  updateTimeSlot,
} from '../services/timeSlotService.js';
import {
  DAY_OPTIONS,
  DAY_ORDER,
  SLOT_TYPE_OPTIONS,
  formatDay,
  formatTime,
} from '../utils/format.js';

const FIELDS = [
  {
    name: 'dayOfWeek',
    label: 'Day',
    type: 'select',
    options: DAY_OPTIONS,
    required: true,
    default: 'MONDAY',
  },
  {
    name: 'periodNumber',
    label: 'Period number',
    type: 'number',
    min: 1,
    max: 12,
    required: true,
  },
  {
    name: 'startTime',
    label: 'Start time',
    type: 'time',
    required: true,
    default: '09:00',
  },
  {
    name: 'endTime',
    label: 'End time',
    type: 'time',
    required: true,
    default: '09:55',
  },
  {
    name: 'slotType',
    label: 'Slot type',
    type: 'select',
    options: SLOT_TYPE_OPTIONS,
    required: true,
    default: 'TEACHING',
    hint: 'Only TEACHING slots receive timetable entries.',
  },
];

function SummaryItem({ label, value, note, accent }) {
  return (
    <div className="tt-slot-summary-item">
      <div className={`tt-slot-summary-icon tt-slot-accent-${accent}`}>
        <span />
      </div>

      <div className="min-w-0">
        <p className="tt-slot-summary-label">{label}</p>
        <p className="tt-slot-summary-value">{value}</p>
        <p className="tt-slot-summary-note">{note}</p>
      </div>
    </div>
  );
}

function PeriodCell({ period }) {
  return (
    <span className="tt-slot-period">
      {String(period).padStart(2, '0')}
    </span>
  );
}

function TimeRange({ start, end }) {
  return (
    <div className="tt-slot-time-range">
      <span>{formatTime(start)}</span>
      <i />
      <span>{formatTime(end)}</span>
    </div>
  );
}

export default function TimeSlotsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const slots = useFetch(listTimeSlots);

  const [dayFilter, setDayFilter] = useState('');
  const [editor, setEditor] = useState(null);

  if (slots.loading && !slots.data) return <Spinner />;

  if (slots.error && !slots.data) {
    return <ErrorState message={slots.error} onRetry={slots.refetch} />;
  }

  const allSlots = slots.data ?? [];

  const sorted = [...allSlots]
    .filter((s) => !dayFilter || s.dayOfWeek === dayFilter)
    .sort(
      (a, b) =>
        DAY_ORDER.indexOf(a.dayOfWeek) -
          DAY_ORDER.indexOf(b.dayOfWeek) ||
        a.periodNumber - b.periodNumber
    );

  const teachingCount = allSlots.filter(
    (s) => s.slotType === 'TEACHING'
  ).length;

  const breakCount = allSlots.filter(
    (s) => s.slotType === 'BREAK'
  ).length;

  const lunchCount = allSlots.filter(
    (s) => s.slotType === 'LUNCH'
  ).length;

  const activeDays = new Set(
    allSlots.map((s) => s.dayOfWeek)
  ).size;

  const columns = [
    {
      key: 'dayOfWeek',
      header: 'Day',
      render: (r) => (
        <span className="tt-slot-day">{formatDay(r.dayOfWeek)}</span>
      ),
    },
    {
      key: 'periodNumber',
      header: 'Period',
      render: (r) => <PeriodCell period={r.periodNumber} />,
    },
    {
      key: 'startTime',
      header: 'Time schedule',
      render: (r) => (
        <TimeRange start={r.startTime} end={r.endTime} />
      ),
    },
    {
      key: 'slotType',
      header: 'Slot category',
      render: (r) => (
        <StatusBadge
          status={r.slotType}
          label={
            r.slotType === 'TEACHING'
              ? 'Teaching'
              : r.slotType === 'BREAK'
                ? 'Break'
                : 'Lunch'
          }
        />
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="tt-slot-actions">
          <Button variant="ghost" onClick={() => setEditor({ row: r })}>
            Edit
          </Button>

          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete ${formatDay(r.dayOfWeek)} period ${r.periodNumber}?`,
                action: () => deleteTimeSlot(r.id),
                onDone: slots.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="Time Slot Management"
        description="Configure the weekly academic schedule, including teaching periods, breaks and lunch intervals."
        actions={
          <Button onClick={() => setEditor({ row: null })}>
            + Add time slot
          </Button>
        }
      />

      <section className="tt-slot-summary">
        <SummaryItem
          label="Total time slots"
          value={allSlots.length}
          note="Registered weekly slots"
          accent="teal"
        />

        <SummaryItem
          label="Teaching periods"
          value={teachingCount}
          note="Available for timetable entries"
          accent="blue"
        />

        <SummaryItem
          label="Breaks & lunch"
          value={breakCount + lunchCount}
          note={`${breakCount} breaks · ${lunchCount} lunch slots`}
          accent="amber"
        />

        <SummaryItem
          label="Active days"
          value={activeDays}
          note="Days with configured slots"
          accent="green"
        />
      </section>

      <Card
        className="tt-slot-card"
        title="Weekly schedule"
        actions={
          <select
            className={`${inputClass} tt-slot-filter`}
            value={dayFilter}
            onChange={(e) => setDayFilter(e.target.value)}
          >
            <option value="">All days</option>

            {DAY_OPTIONS.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
        }
      >
        <div className="tt-slot-section-intro">
          <div>
            <h3>Time slot directory</h3>
            <p>
              Manage period timings and distinguish teaching hours from
              non-teaching intervals.
            </p>
          </div>

          <span className="tt-slot-record-count">
            {sorted.length} {sorted.length === 1 ? 'slot' : 'slots'}
          </span>
        </div>

        <div className="tt-slot-legend">
          <span>
            <i className="tt-slot-legend-teaching" />
            Teaching
          </span>
          <span>
            <i className="tt-slot-legend-break" />
            Break
          </span>
          <span>
            <i className="tt-slot-legend-lunch" />
            Lunch
          </span>
        </div>

        <DataTable
          columns={columns}
          rows={sorted}
          showSearch={false}
          emptyTitle="No time slots found"
          emptyMessage="Add time slots to build the weekly academic schedule."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit time slot' : 'Add time slot'}
          fields={FIELDS}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) {
              await updateTimeSlot(editor.row.id, values);
            } else {
              await createTimeSlot(values);
            }

            notify('Time slot saved.');
            slots.refetch();
          }}
        />
      )}
    </>
  );
}
