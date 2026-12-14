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
import { createTimeSlot, deleteTimeSlot, listTimeSlots, updateTimeSlot } from '../services/timeSlotService.js';
import { DAY_OPTIONS, DAY_ORDER, SLOT_TYPE_OPTIONS, formatDay, formatTime } from '../utils/format.js';

const FIELDS = [
  { name: 'dayOfWeek', label: 'Day', type: 'select', options: DAY_OPTIONS, required: true, default: 'MONDAY' },
  { name: 'periodNumber', label: 'Period number', type: 'number', min: 1, max: 12, required: true },
  { name: 'startTime', label: 'Start time', type: 'time', required: true, default: '09:00' },
  { name: 'endTime', label: 'End time', type: 'time', required: true, default: '09:55' },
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

export default function TimeSlotsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const slots = useFetch(listTimeSlots);
  const [dayFilter, setDayFilter] = useState('');
  const [editor, setEditor] = useState(null);

  const columns = [
    { key: 'dayOfWeek', header: 'Day', render: (r) => formatDay(r.dayOfWeek) },
    { key: 'periodNumber', header: 'Period' },
    { key: 'startTime', header: 'Start', render: (r) => formatTime(r.startTime) },
    { key: 'endTime', header: 'End', render: (r) => formatTime(r.endTime) },
    { key: 'slotType', header: 'Type', render: (r) => <StatusBadge status={r.slotType} /> },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex gap-1">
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

  if (slots.loading && !slots.data) return <Spinner />;
  if (slots.error && !slots.data) return <ErrorState message={slots.error} onRetry={slots.refetch} />;

  const sorted = [...(slots.data ?? [])]
    .filter((s) => !dayFilter || s.dayOfWeek === dayFilter)
    .sort((a, b) => DAY_ORDER.indexOf(a.dayOfWeek) - DAY_ORDER.indexOf(b.dayOfWeek) || a.periodNumber - b.periodNumber);

  return (
    <>
      <PageHeader
        title="Time Slot Management"
        description="The grid is configurable. Breaks and lunch are stored as non-teaching slots."
        actions={<Button onClick={() => setEditor({ row: null })}>Add time slot</Button>}
      />

      <Card
        actions={
          <select className={`${inputClass} w-44`} value={dayFilter} onChange={(e) => setDayFilter(e.target.value)}>
            <option value="">All days</option>
            {DAY_OPTIONS.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
        }
      >
        <DataTable
          columns={columns}
          rows={sorted}
          showSearch={false}
          emptyTitle="No time slots"
          emptyMessage="Add time slots to build the weekly grid."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit time slot' : 'Add time slot'}
          fields={FIELDS}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) await updateTimeSlot(editor.row.id, values);
            else await createTimeSlot(values);
            notify('Time slot saved.');
            slots.refetch();
          }}
        />
      )}
    </>
  );
}
