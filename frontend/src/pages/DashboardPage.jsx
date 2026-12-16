import { Link } from 'react-router-dom';
import Card, { StatCard } from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { EmptyState, ErrorState, Spinner } from '../components/StateViews.jsx';
import Button from '../components/Button.jsx';
import useFetch from '../hooks/useFetch.js';
import { getDashboardSummary } from '../services/dashboardService.js';
import { formatDateTime } from '../utils/format.js';

const QUICK_ACTIONS = [
  { to: '/generate', number: '01', label: 'Generate timetable', hint: 'Create a schedule from current teaching assignments', action: 'Create', icon: '✳' },
  { to: '/timetable', number: '02', label: 'View timetable', hint: 'Review class, faculty and classroom schedules', action: 'Open', icon: '▦' },
  { to: '/conflicts', number: '03', label: 'Scheduling conflicts', hint: 'Review validation results and unresolved clashes', action: 'Review', icon: '⌁' },
  { to: '/availability', number: '04', label: 'Faculty availability', hint: 'Manage unavailable days and time periods', action: 'Manage', icon: '◷' },
];

const ACTIVITY_COLUMNS = [
  { key: 'id', header: 'Reference' },
  { key: 'academicSession', header: 'Academic session' },
  { key: 'status', header: 'Status', render: (r) => <StatusBadge status={r.status} /> },
  { key: 'scheduled', header: 'Scheduled sessions', render: (r) => `${r.scheduledSessions} / ${r.totalSessions}` },
  { key: 'generatedAt', header: 'Generated on', render: (r) => formatDateTime(r.generatedAt) },
];

function MetricIcon({ type }) {
  const paths = {
    faculty: <><circle cx="9" cy="8" r="3"/><path d="M3.5 19v-1.3A4.7 4.7 0 0 1 8.2 13h1.6a4.7 4.7 0 0 1 4.7 4.7V19M16 5.5a3 3 0 0 1 0 5.8M17 13.5a4 4 0 0 1 3.5 4V19"/></>,
    classes: <><rect x="3" y="4" width="18" height="16" rx="2"/><path d="M8 4v16M12 8h5m-5 4h5m-5 4h3"/></>,
    subjects: <><path d="M6 3.5h8l4 4V20a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4.5a1 1 0 0 1 1-1Z"/><path d="M14 3.5V8h4M8 12h8m-8 4h8"/></>,
    rooms: <><rect x="4" y="3" width="16" height="18" rx="1.5"/><path d="M8 7h2m4 0h2M8 11h2m4 0h2M9 21v-5h6v5"/></>,
  };
  return <span className="tt-metric-icon"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.65" strokeLinecap="round" strokeLinejoin="round">{paths[type]}</svg></span>;
}

function MetricCard({ label, value, hint, index, icon }) {
  return (
    <div className="tt-metric-card group">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-[10px] font-bold uppercase tracking-[0.15em] text-[#7D8B91]">{label}</p>
          <p className="mt-4 text-[35px] font-semibold leading-none tracking-[-0.055em] text-[#172B45] tabular-nums">{value ?? 0}</p>
        </div>
        <MetricIcon type={icon}/>
      </div>
      <div className="mt-5 flex items-center justify-between border-t border-[#EEF0EC] pt-3">
        <span className="text-[11px] text-[#7C898E]">{hint}</span>
        <span className="text-[10px] font-medium tabular-nums text-[#A2AAA7]">{index}</span>
      </div>
    </div>
  );
}

export default function DashboardPage() {
  const summary = useFetch(getDashboardSummary);

  if (summary.loading && !summary.data) return <Spinner label="Loading academic overview…" />;
  if (summary.error && !summary.data) return <ErrorState message={summary.error} onRetry={summary.refetch} />;

  const {
    totalFaculty,
    totalClasses,
    totalSubjects,
    totalClassrooms,
    activeGeneration,
    recentGenerations = [],
  } = summary.data || {};

  const scheduled = Number(activeGeneration?.scheduledSessions ?? 0);
  const total = Number(activeGeneration?.totalSessions ?? 0);
  const progress = total > 0 ? Math.min(100, Math.round((scheduled / total) * 100)) : 0;

  return (
    <div className="tt-dashboard">
      <PageHeader
        title="Dashboard"
        description="Monitor academic resources and timetable activity across your institution."
        actions={<Button variant="secondary" onClick={summary.refetch}>↻ <span className="ml-1">Refresh dashboard</span></Button>}
      />

      <section aria-label="Academic resource summary" className="grid gap-3.5 sm:grid-cols-2 xl:grid-cols-4">
        <MetricCard label="Faculty members" value={totalFaculty} hint="Faculty records" index="01" icon="faculty"/>
        <MetricCard label="Classes" value={totalClasses} hint="Configured class groups" index="02" icon="classes"/>
        <MetricCard label="Subjects" value={totalSubjects} hint="Academic subjects" index="03" icon="subjects"/>
        <MetricCard label="Classrooms & labs" value={totalClassrooms} hint="Teaching spaces" index="04" icon="rooms"/>
      </section>

      <section className="mt-5 grid gap-4 xl:grid-cols-[1.18fr_0.92fr]">
        <section className="tt-current-panel">
          <div className="relative z-10 flex flex-wrap items-start justify-between gap-4">
            <div>
              <p className="tt-panel-kicker"><span/>Timetable status</p>
              <h2 className="mt-5 text-[23px] font-semibold tracking-[-0.035em] text-white">Current timetable</h2>
              <p className="mt-1 text-[13px] text-[#B4C8C9]">Latest timetable generation</p>
            </div>
            {activeGeneration && <StatusBadge status={activeGeneration.status}/>}
          </div>

          {activeGeneration ? (
            <div className="relative z-10 mt-7">
              <p className="text-[9px] font-bold uppercase tracking-[0.18em] text-[#9BB6B9]">Academic session</p>
              <div className="mt-2 flex flex-wrap items-end justify-between gap-3">
                <p className="text-[25px] font-semibold tracking-[-0.04em] text-white">{activeGeneration.academicSession}</p>
                <p className="text-[12px] font-medium text-[#D0E0DC] tabular-nums">{scheduled} of {total} sessions scheduled</p>
              </div>
              <div className="mt-5 h-[7px] overflow-hidden rounded-full bg-white/10">
                <div className="h-full rounded-full bg-[#A7D3BC] transition-[width] duration-500" style={{ width: `${progress}%` }}/>
              </div>
              <div className="mt-2 flex flex-wrap justify-between gap-2 text-[10px] text-[#AFC4C4]">
                <span>{progress}% scheduled</span>
                <span>Last generated: {formatDateTime(activeGeneration.generatedAt)}</span>
              </div>
              <div className="mt-6 flex flex-wrap gap-2">
                <Link to="/timetable" className="tt-panel-primary">View timetable <span aria-hidden="true">↗</span></Link>
                <Link to="/conflicts" className="tt-panel-secondary">Check conflicts</Link>
              </div>
            </div>
          ) : (
            <div className="relative z-10 mt-6">
              <EmptyState title="No timetable generated" message="Generate a timetable to see the latest scheduling status here."/>
              <Link to="/generate" className="tt-panel-primary mt-4 inline-flex">Generate timetable <span aria-hidden="true">↗</span></Link>
            </div>
          )}
          <div className="tt-panel-orbit" aria-hidden="true"/>
        </section>

        <section className="tt-actions-panel">
          <div className="flex items-end justify-between gap-3 border-b border-[#ECEFEA] px-5 py-5 sm:px-6">
            <div>
              <p className="text-[9px] font-bold uppercase tracking-[0.18em] text-[#82908F]">Workspace shortcuts</p>
              <h2 className="mt-1.5 text-[19px] font-semibold tracking-[-0.035em] text-[#172B45]">Common tasks</h2>
            </div>
            <span className="pb-0.5 text-[10px] text-[#9AA5A2]">Quick access</span>
          </div>
          <div className="px-5 sm:px-6">
            {QUICK_ACTIONS.map((action) => (
              <Link key={action.to} to={action.to} className="tt-action-row group">
                <span className="tt-action-number">{action.number}</span>
                <span className="min-w-0 flex-1">
                  <span className="block text-[13px] font-semibold text-[#263D50] transition-colors group-hover:text-[#347D70]">{action.label}</span>
                  <span className="mt-1 block text-[11px] leading-[1.55] text-[#87938F]">{action.hint}</span>
                </span>
                <span className="tt-action-arrow" aria-hidden="true">↗</span>
              </Link>
            ))}
          </div>
        </section>
      </section>

      <section className="mt-5">
        <Card title="Recent timetable activity" className="tt-activity-card">
          <DataTable
            columns={ACTIVITY_COLUMNS}
            rows={recentGenerations}
            showSearch={false}
            emptyTitle="No timetable activity"
            emptyMessage="Completed timetable generations will appear here."
          />
        </Card>
      </section>
    </div>
  );
}
