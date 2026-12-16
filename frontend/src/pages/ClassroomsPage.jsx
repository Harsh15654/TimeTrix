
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
  createClassroom,
  deleteClassroom,
  listClassrooms,
  updateClassroom,
} from '../services/classroomService.js';
import { ROOM_TYPE_OPTIONS, formatEnum } from '../utils/format.js';

const FIELDS = [
  { name: 'roomCode', label: 'Room code', required: true, placeholder: 'R111' },
  { name: 'name', label: 'Room name', required: true },
  {
    name: 'roomType',
    label: 'Room type',
    type: 'select',
    options: ROOM_TYPE_OPTIONS,
    required: true,
    default: 'CLASSROOM',
    hint: 'Practicals can only use LAB rooms.',
  },
  {
    name: 'capacity',
    label: 'Capacity',
    type: 'number',
    min: 1,
    max: 500,
    required: true,
    default: 70,
  },
  {
    name: 'available',
    label: 'Available for scheduling',
    type: 'checkbox',
    default: true,
    full: true,
  },
];

function SummaryItem({ label, value, note, accent }) {
  return (
    <div className="tt-room-summary-item">
      <div className={`tt-room-summary-icon tt-room-accent-${accent}`}>
        <span />
      </div>
      <div className="min-w-0">
        <p className="tt-room-summary-label">{label}</p>
        <p className="tt-room-summary-value">{value}</p>
        <p className="tt-room-summary-note">{note}</p>
      </div>
    </div>
  );
}

function RoomType({ type }) {
  const normalized = String(type || '').toLowerCase();

  return (
    <span className={`tt-room-type tt-room-type-${normalized}`}>
      <span />
      {formatEnum(type)}
    </span>
  );
}

export default function ClassroomsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const rooms = useFetch(listClassrooms);
  const [typeFilter, setTypeFilter] = useState('');
  const [editor, setEditor] = useState(null);

  if (rooms.loading && !rooms.data) return <Spinner />;
  if (rooms.error && !rooms.data) {
    return <ErrorState message={rooms.error} onRetry={rooms.refetch} />;
  }

  const allRooms = rooms.data ?? [];
  const visible = allRooms.filter(
    (r) => !typeFilter || r.roomType === typeFilter
  );

  const classroomCount = allRooms.filter(
    (r) => r.roomType === 'CLASSROOM'
  ).length;

  const labCount = allRooms.filter(
    (r) => r.roomType === 'LAB'
  ).length;

  const availableCount = allRooms.filter((r) => r.available).length;

  const totalCapacity = allRooms.reduce(
    (sum, room) => sum + (Number(room.capacity) || 0),
    0
  );

  const columns = [
    {
      key: 'roomCode',
      header: 'Room',
      render: (r) => (
        <div className="tt-room-identity">
          <span className="tt-room-code">{r.roomCode}</span>
          <span className="tt-room-name">{r.name}</span>
        </div>
      ),
    },
    {
      key: 'roomType',
      header: 'Room type',
      render: (r) => <RoomType type={r.roomType} />,
    },
    {
      key: 'capacity',
      header: 'Seating capacity',
      render: (r) => (
        <div className="tt-room-capacity">
          <strong>{r.capacity}</strong>
          <span>seats</span>
        </div>
      ),
    },
    {
      key: 'available',
      header: 'Availability',
      searchable: false,
      render: (r) => (
        <div className="tt-room-availability">
          <StatusBadge
            status={r.available ? 'ACTIVE' : 'INACTIVE'}
            label={r.available ? 'Available' : 'Unavailable'}
          />
        </div>
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="tt-room-actions">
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

  return (
    <>
      <PageHeader
        title="Classroom & Lab Management"
        description="Manage academic spaces, seating capacity and room availability for efficient timetable generation."
        actions={
          <Button onClick={() => setEditor({ row: null })}>
            + Add room
          </Button>
        }
      />

      <section className="tt-room-summary">
        <SummaryItem
          label="Total spaces"
          value={allRooms.length}
          note="Registered rooms"
          accent="teal"
        />
        <SummaryItem
          label="Classrooms"
          value={classroomCount}
          note="Lecture and tutorial spaces"
          accent="blue"
        />
        <SummaryItem
          label="Laboratories"
          value={labCount}
          note="Practical learning spaces"
          accent="amber"
        />
        <SummaryItem
          label="Total capacity"
          value={totalCapacity.toLocaleString('en-IN')}
          note={`${availableCount} spaces currently available`}
          accent="green"
        />
      </section>

      <Card
        className="tt-room-card"
        title="Academic infrastructure"
        actions={
          <select
            className={`${inputClass} tt-room-filter`}
            value={typeFilter}
            onChange={(e) => setTypeFilter(e.target.value)}
          >
            <option value="">All room types</option>
            {ROOM_TYPE_OPTIONS.map((o) => (
              <option key={o.value} value={o.value}>
                {o.label}
              </option>
            ))}
          </select>
        }
      >
        <div className="tt-room-section-intro">
          <div>
            <h3>Room directory</h3>
            <p>
              View and manage classrooms and laboratories used by the
              timetable generator.
            </p>
          </div>

          <span className="tt-room-record-count">
            {visible.length} {visible.length === 1 ? 'space' : 'spaces'}
          </span>
        </div>

        <DataTable
          columns={columns}
          rows={visible}
          searchPlaceholder="Search by room code or name..."
          emptyTitle="No rooms found"
          emptyMessage="Add a room or change the room type filter."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit room' : 'Add room'}
          fields={FIELDS}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) {
              await updateClassroom(editor.row.id, values);
            } else {
              await createClassroom(values);
            }

            notify('Room saved.');
            rooms.refetch();
          }}
        />
      )}
    </>
  );
}
