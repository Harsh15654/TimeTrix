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
import { createClassroom, deleteClassroom, listClassrooms, updateClassroom } from '../services/classroomService.js';
import { ROOM_TYPE_OPTIONS, formatEnum } from '../utils/format.js';

const FIELDS = [
  { name: 'roomCode', label: 'Room code', required: true, placeholder: 'R111' },
  { name: 'name', label: 'Room name', required: true },
  { name: 'roomType', label: 'Room type', type: 'select', options: ROOM_TYPE_OPTIONS, required: true, default: 'CLASSROOM', hint: 'Practicals can only use LAB rooms.' },
  { name: 'capacity', label: 'Capacity', type: 'number', min: 1, max: 500, required: true, default: 70 },
  { name: 'available', label: 'Available for scheduling', type: 'checkbox', default: true, full: true },
];

export default function ClassroomsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const rooms = useFetch(listClassrooms);
  const [typeFilter, setTypeFilter] = useState('');
  const [editor, setEditor] = useState(null);

  const columns = [
    { key: 'roomCode', header: 'Room ID' },
    { key: 'name', header: 'Name' },
    { key: 'roomType', header: 'Type', render: (r) => formatEnum(r.roomType) },
    { key: 'capacity', header: 'Capacity' },
    {
      key: 'available',
      header: 'Availability',
      searchable: false,
      render: (r) => (
        <StatusBadge status={r.available ? 'ACTIVE' : 'INACTIVE'} label={r.available ? 'Available' : 'Unavailable'} />
      ),
    },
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
                message: `Delete room ${r.roomCode}? Rooms used by timetables cannot be deleted.`,
                action: () => deleteClassroom(r.id),
                onDone: rooms.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  if (rooms.loading && !rooms.data) return <Spinner />;
  if (rooms.error && !rooms.data) return <ErrorState message={rooms.error} onRetry={rooms.refetch} />;

  const visible = (rooms.data ?? []).filter((r) => !typeFilter || r.roomType === typeFilter);

  return (
    <>
      <PageHeader
        title="Classroom Management"
        description="Ordinary classrooms host lectures and tutorials. Laboratories host practicals."
        actions={<Button onClick={() => setEditor({ row: null })}>Add room</Button>}
      />

      <Card
        actions={
          <select className={`${inputClass} w-48`} value={typeFilter} onChange={(e) => setTypeFilter(e.target.value)}>
            <option value="">All room types</option>
            {ROOM_TYPE_OPTIONS.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
        }
      >
        <DataTable
          columns={columns}
          rows={visible}
          searchPlaceholder="Search rooms..."
          emptyTitle="No rooms found"
          emptyMessage="Add a room or change the type filter."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit room' : 'Add room'}
          fields={FIELDS}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) await updateClassroom(editor.row.id, values);
            else await createClassroom(values);
            notify('Room saved.');
            rooms.refetch();
          }}
        />
      )}
    </>
  );
}
