
import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import { inputClass } from '../components/FormField.jsx';
import FormField from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { EmptyState, ErrorState, Spinner } from '../components/StateViews.jsx';
import useFetch from '../hooks/useFetch.js';
import { getErrorMessage } from '../services/api.js';
import {
  getActiveConflicts,
  getConflicts,
  getGeneration,
  listGenerations,
} from '../services/timetableService.js';
import { formatDay } from '../utils/format.js';

const COLUMNS = [
  {
    key: 'code',
    header: 'Code',
    render: (r) => (
      <span className="font-mono text-xs">{r.code}</span>
    ),
  },
  { key: 'message', header: 'Message' },
  { key: 'classCode', header: 'Class' },
  { key: 'facultyCode', header: 'Faculty' },
  { key: 'roomCode', header: 'Room' },
  {
    key: 'dayOfWeek',
    header: 'Day',
    render: (r) =>
      r.dayOfWeek ? formatDay(r.dayOfWeek) : '-',
  },
  { key: 'periodNumber', header: 'Period' },
];

function CollegeWideCheck() {
  const [loading, setLoading] = useState(false);
  const [rows, setRows] = useState(null);
  const [error, setError] = useState('');

  const run = async () => {
    setLoading(true);
    setError('');
    setRows(null);

    try {
      setRows(await getActiveConflicts());
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  return (
    <Card title="College-wide check (all active timetables)">
      <p className="mb-4 text-sm text-slate-600">
        Validate all active class timetables together for faculty,
        room and batch clashes.
      </p>

      <Button onClick={run} disabled={loading}>
        {loading ? 'Checking...' : 'Run college-wide check'}
      </Button>

      <div className="mt-4">
        {loading && (
          <Spinner label="Validating all active timetables..." />
        )}

        {error && (
          <ErrorState message={error} onRetry={run} />
        )}

        {rows && rows.length === 0 && (
          <div className="rounded-lg bg-emerald-50 p-6 text-center text-emerald-800">
            0 conflicts reported by the active-conflicts endpoint.
          </div>
        )}

        {rows?.length > 0 && (
          <>
            <p className="mb-2 text-sm font-semibold text-red-700">
              {rows.length} conflict(s) found
            </p>

            <DataTable
              columns={COLUMNS}
              rows={rows}
              searchPlaceholder="Search conflicts..."
            />
          </>
        )}
      </div>
    </Card>
  );
}

export default function ConflictReportPage() {
  const [params, setParams] = useSearchParams();

  const history = useFetch(listGenerations);

  const activeId =
    history.data?.find((g) => g.active)?.id ??
    history.data?.[0]?.id ??
    '';

  const selectedId = params.get('generationId') || activeId;

  const details = useFetch(
    () =>
      selectedId
        ? getGeneration(selectedId)
        : Promise.resolve(null),
    [selectedId]
  );

  const conflicts = useFetch(
    () =>
      selectedId
        ? getConflicts(selectedId)
        : Promise.resolve([]),
    [selectedId]
  );

  if (history.loading && !history.data) {
    return <Spinner />;
  }

  if (history.error && !history.data) {
    return (
      <ErrorState
        message={history.error}
        onRetry={history.refetch}
      />
    );
  }

  if (!history.data?.length) {
    return (
      <>
        <PageHeader title="Conflict Report" />
        <EmptyState
          title="No timetable generated yet"
          message="Generate a timetable first, then return here."
        />
      </>
    );
  }

  // Selected generation details
  const detail = details.data;
  const report = detail?.report;
  const notSaved = detail && detail.status !== 'SUCCESS';

  // Conflict data
  const conflictRows = conflicts.data ?? [];

  // Summary statistics
  const conflictStats = [
    {
      label: 'Selected timetable',
      value: selectedId ? `#${selectedId}` : '—',
      note: 'Generation record',
    },
    {
      label: 'Generation status',
      value: detail?.status ?? (details.loading ? 'Loading' : '—'),
      note: 'Stored generation result',
    },
    {
      label: 'Detected conflicts',
      value: conflicts.loading
        ? 'Loading'
        : notSaved
          ? 'N/A'
          : conflictRows.length,
      note: notSaved
        ? 'No saved timetable to validate'
        : 'Independent validation',
    },
    {
      label: 'Timetable status',
      value: detail?.active ? 'Active' : 'Inactive',
      note: 'Current activation state',
    },
  ];

  return (
    <>
      <PageHeader
        title="Conflict Report"
        description="Independent validation results for a stored timetable. An active timetable should always show zero conflicts."
      />

      {/* Summary cards */}
      <section
        className="tt-conflict-stats"
        aria-label="Conflict report summary"
      >
        {conflictStats.map((stat) => (
          <article
            className="tt-conflict-stat"
            key={stat.label}
          >
            <p className="tt-conflict-stat-label">
              {stat.label}
            </p>

            <p className="tt-conflict-stat-value">
              {stat.value}
            </p>

            <p className="tt-conflict-stat-note">
              {stat.note}
            </p>
          </article>
        ))}
      </section>

      {/* College-wide validation */}
      <CollegeWideCheck />

      {/* Timetable selection */}
      <Card>
        <div className="flex flex-wrap items-end gap-4">
          <FormField label="Timetable">
            <select
              className={`${inputClass} w-96`}
              value={selectedId}
              onChange={(e) =>
                setParams({ generationId: e.target.value })
              }
            >
              {history.data.map((g) => (
                <option key={g.id} value={g.id}>
                  #{g.id} · {g.academicSession} · {g.status}
                  {g.active ? ' (active)' : ''}
                </option>
              ))}
            </select>
          </FormField>

          {detail && (
            <div className="flex items-center gap-2 text-sm text-slate-600">
              Status
              <StatusBadge status={detail.status} />

              {detail.active && (
                <StatusBadge
                  status="ACTIVE"
                  label="Active timetable"
                />
              )}
            </div>
          )}
        </div>
      </Card>

      {/* Generation failure report */}
      {notSaved && (
        <Card title="Generation failure report">
          <p className="font-semibold text-red-700">
            {report?.reasonCode ?? 'FAILED'}
          </p>

          <p className="mt-1 text-sm text-slate-700">
            {report?.message ??
              'This generation did not produce a valid timetable.'}
          </p>

          {report?.blockingSessions?.length > 0 && (
            <ul className="mt-3 list-disc space-y-1 pl-5 text-sm text-slate-700">
              {report.blockingSessions.map((b) => (
                <li key={b.sessionKey}>
                  <span className="font-mono">
                    {b.sessionKey}
                  </span>
                  {' - '}
                  {b.reason}
                </li>
              ))}
            </ul>
          )}

          <p className="mt-4 text-sm text-slate-500">
            No entries were saved for this run. The previously
            active timetable, if any, remains in use.
          </p>
        </Card>
      )}

      {/* Validation results */}
      <Card title="Validation results">
        {conflicts.loading ? (
          <Spinner label="Validating timetable..." />
        ) : conflicts.error ? (
          <ErrorState
            message={conflicts.error}
            onRetry={conflicts.refetch}
          />
        ) : notSaved ? (
          <EmptyState
            title="No entries to validate"
            message="A failed generation has no saved timetable."
          />
        ) : conflicts.data?.length === 0 ? (
          <div className="rounded-lg bg-emerald-50 p-6 text-center text-emerald-800">
            No conflicts detected. Timetable is valid.
          </div>
        ) : (
          <DataTable
            columns={COLUMNS}
            rows={conflicts.data ?? []}
            searchPlaceholder="Search conflicts..."
          />
        )}

        {selectedId && (
          <Link
            to={`/timetable?generationId=${selectedId}`}
            className="mt-4 inline-block text-sm text-indigo-600 hover:underline"
          >
            Open this timetable
          </Link>
        )}
      </Card>
    </>
  );
}
