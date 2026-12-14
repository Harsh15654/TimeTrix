import { Link } from 'react-router-dom';
import Card, { StatCard } from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { EmptyState, ErrorState, Spinner } from '../components/StateViews.jsx';
import useFetch from '../hooks/useFetch.js';
import { getDashboardSummary } from '../services/dashboardService.js';
import { formatDateTime } from '../utils/format.js';

const QUICK_ACTIONS = [
  { to: '/generate', label: 'Generate timetable', hint: 'Run the scheduling engine' },
  { to: '/timetable', label: 'View timetable', hint: 'Class, faculty, room and day views' },
  { to: '/conflicts', label: 'Conflict report', hint: 'Validate a stored timetable' },
  { to: '/availability', label: 'Faculty availability', hint: 'Mark unavailable periods' },
];

const ACTIVITY_COLUMNS = [
  { key: 'id', header: 'ID' },
  { key: 'academicSession', header: 'Session' },
  { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
  { key: 'scheduled', header: 'Scheduled', render: (r) => `${r.scheduledSessions} / ${r.totalSessions}` },
  { key: 'generatedAt', header: 'Generated at', render: (r) => formatDateTime(r.generatedAt) },
];

export default function DashboardPage() {
  const summary = useFetch(getDashboardSummary);

  if (summary.loading && !summary.data) return <Spinner />;
  if (summary.error && !summary.data) return <ErrorState message={summary.error} onRetry={summary.refetch} />;

  const {
    totalFaculty,
    totalClasses,
    totalSubjects,
    totalClassrooms,
    activeGeneration,
    recentGenerations = [],
  } = summary.data;

  return (
    <>
      <PageHeader title="Dashboard" description="Overview of master data and timetable generation status." />

      <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard label="Faculty" value={totalFaculty} />
        <StatCard label="Classes" value={totalClasses} />
        <StatCard label="Subjects" value={totalSubjects} />
        <StatCard label="Classrooms and labs" value={totalClassrooms} />
      </div>

      <div className="mt-6 grid gap-6 xl:grid-cols-3">
        <Card title="Active timetable">
          {activeGeneration ? (
            <div className="space-y-3 text-sm">
              <div className="flex justify-between">
                <span className="text-slate-500">Session</span>
                <span className="font-medium">{activeGeneration.academicSession}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Status</span>
                <StatusBadge status={activeGeneration.status} />
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Scheduled sessions</span>
                <span>
                  {activeGeneration.scheduledSessions} / {activeGeneration.totalSessions}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-500">Generated</span>
                <span>{formatDateTime(activeGeneration.generatedAt)}</span>
              </div>
            </div>
          ) : (
            <EmptyState title="No active timetable" message="Generate a timetable to activate it." />
          )}
        </Card>

        <Card title="Quick actions">
          <div className="grid gap-3">
            {QUICK_ACTIONS.map((action) => (
              <Link
                key={action.to}
                to={action.to}
                className="rounded-lg border border-slate-200 px-4 py-3 hover:border-indigo-300 hover:bg-indigo-50"
              >
                <span className="block text-sm font-medium text-slate-800">{action.label}</span>
                <span className="block text-xs text-slate-500">{action.hint}</span>
              </Link>
            ))}
          </div>
        </Card>

        <Card title="Recent timetable activity" className="xl:col-span-3">
          <DataTable
            columns={ACTIVITY_COLUMNS}
            rows={recentGenerations}
            showSearch={false}
            emptyTitle="No generations yet"
            emptyMessage="Run the generator to see activity here."
          />
        </Card>
      </div>
    </>
  );
}
