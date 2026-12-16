
import { useState } from 'react';
import { Link } from 'react-router-dom';

import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import FormField, { inputClass } from '../components/FormField.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import ReadinessPanel from '../components/ReadinessPanel.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';

import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';

import { getErrorMessage } from '../services/api.js';
import { generateTimetable, listGenerations } from '../services/timetableService.js';
import { listPrograms } from '../services/programService.js';
import { listClasses } from '../services/classService.js';

import { classLabel, formatDateTime } from '../utils/format.js';

function Metric({ label, value }) {
  return (
    <div className="rounded-lg bg-slate-50 p-3">
      <dt className="text-xs text-slate-500">{label}</dt>
      <dd className="mt-1 text-lg font-semibold text-slate-800">
        {value}
      </dd>
    </div>
  );
}

const MODES = [
  {
    value: 'WHOLE_COLLEGE',
    title: 'Whole College',
    description: 'Generate timetables for all college classes jointly.',
  },
  {
    value: 'PROGRAM',
    title: 'Program Wise',
    description: 'Generate timetables for all classes of a selected program.',
  },
  {
    value: 'INDIVIDUAL',
    title: 'Individual',
    description: 'Generate a timetable for one selected class.',
  },
];

export default function GenerateTimetablePage() {
  const { notify } = useNotification();

  const history = useFetch(listGenerations);
  const programs = useFetch(listPrograms);

  const [academicSession, setAcademicSession] = useState('2026-27 ODD');
  const [generationMode, setGenerationMode] = useState('WHOLE_COLLEGE');
  const [programId, setProgramId] = useState('');
  const [classId, setClassId] = useState('');
  const [replaceExisting, setReplaceExisting] = useState(false);

  const [running, setRunning] = useState(false);
  const [result, setResult] = useState(null);

  const classes = useFetch(
    () =>
      generationMode === 'INDIVIDUAL' && programId
        ? listClasses(programId)
        : Promise.resolve([]),
    [generationMode, programId]
  );

  const handleModeChange = (mode) => {
    setGenerationMode(mode);
    setProgramId('');
    setClassId('');
    setReplaceExisting(false);
    setResult(null);
  };

  const run = async () => {
    if (!academicSession.trim()) {
      notify('Enter an academic session label.', 'error');
      return;
    }

    if (
      (generationMode === 'PROGRAM' ||
        generationMode === 'INDIVIDUAL') &&
      !programId
    ) {
      notify('Please select a program.', 'error');
      return;
    }

    if (generationMode === 'INDIVIDUAL' && !classId) {
      notify('Please select a class.', 'error');
      return;
    }

    const selectedProgram = (programs.data ?? []).find(
      (p) => String(p.id) === String(programId)
    );

    const selectedClass = (classes.data ?? []).find(
      (c) => String(c.id) === String(classId)
    );

    if (replaceExisting) {
      let scope = 'the entire college';

      if (generationMode === 'PROGRAM') {
        scope = `program ${selectedProgram?.name}`;
      } else if (generationMode === 'INDIVIDUAL') {
        scope = `class ${selectedClass ? classLabel(selectedClass) : classId}`;
      }

      const confirmed = window.confirm(
        `You have enabled replacement for ${scope}.\n\n` +
        'Existing active timetables within this scope may be archived and replaced.\n\n' +
        'Do you want to continue?'
      );

      if (!confirmed) return;
    }

    const request = {
      academicSession: academicSession.trim(),
      mode: generationMode,
      replaceExisting,
    };

    if (generationMode === 'PROGRAM') {
      request.programId = Number(programId);
    }

    if (generationMode === 'INDIVIDUAL') {
      request.classIds = [Number(classId)];
    }

    setRunning(true);
    setResult(null);

    try {
      const response = await generateTimetable(request);

      setResult(response.data);

      notify(
        response.ok
          ? 'Timetable generated and activated.'
          : 'Generation failed. Review the report below.',
        response.ok ? 'success' : 'error'
      );
    } catch (err) {
      notify(getErrorMessage(err), 'error');
    } finally {
      setRunning(false);
      history.refetch();
    }
  };
  const generationRows = history.data ?? [];

  const generationStats = [
    {
      label: 'Total generations',
      value: generationRows.length,
      note: 'All generation attempts',
    },
    {
      label: 'Successful',
      value: generationRows.filter((r) => r.status === 'SUCCESS').length,
      note: 'Successfully generated',
    },
    {
      label: 'Active timetables',
      value: generationRows.filter((r) => r.active).length,
      note: 'Currently active',
    },
    {
      label: 'Other results',
      value: generationRows.filter((r) => r.status !== 'SUCCESS').length,
      note: 'Non-successful attempts',
    },
  ];
  const historyColumns = [
    { key: 'id', header: 'ID' },
    { key: 'academicSession', header: 'Session' },
    { key: 'mode', header: 'Mode' },
    {
      key: 'status',
      header: 'Status',
      render: (r) => <StatusBadge status={r.status} />,
    },
    {
      key: 'active',
      header: 'Active',
      searchable: false,
      render: (r) => (r.active ? 'Yes' : '-'),
    },
    {
      key: 'scheduled',
      header: 'Scheduled',
      accessor: (r) => `${r.scheduledSessions}/${r.totalSessions}`,
    },
    {
      key: 'durationMs',
      header: 'Duration',
      render: (r) =>
        r.durationMs != null ? `${r.durationMs} ms` : '-',
    },
    {
      key: 'generatedAt',
      header: 'Generated',
      render: (r) => formatDateTime(r.generatedAt),
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex gap-3 text-sm">
          <Link
            className="text-indigo-600 hover:underline"
            to={`/timetable?generationId=${r.id}`}
          >
            View
          </Link>
          <Link
            className="text-indigo-600 hover:underline"
            to={`/conflicts?generationId=${r.id}`}
          >
            Conflicts
          </Link>
        </div>
      ),
    },
  ];

  return (
    <>
      <PageHeader
        title="Generate Timetable"
        description="Generate college-wide, program-wise or individual class timetables using the constraint solver."
      />
            <section className="tt-generation-stats" aria-label="Generation summary">
        {generationStats.map((stat) => (
          <article className="tt-generation-stat" key={stat.label}>
            <p className="tt-generation-stat-label">{stat.label}</p>
            <p className="tt-generation-stat-value">{stat.value}</p>
            <p className="tt-generation-stat-note">{stat.note}</p>
          </article>
        ))}
      </section>

      <Card title="Generation Configuration">
        <div className="space-y-6">

          <FormField
            label="Academic Session"
            hint="Example: 2026-27 ODD"
          >
            <input
              className={`${inputClass} w-full sm:w-80`}
              value={academicSession}
              onChange={(e) => setAcademicSession(e.target.value)}
              maxLength={20}
              disabled={running}
            />
          </FormField>

          <div>
            <h3 className="mb-3 text-sm font-semibold text-slate-800">
              Select Generation Mode
            </h3>

            <div className="grid gap-3 md:grid-cols-3">
              {MODES.map((mode) => (
                <button
                  key={mode.value}
                  type="button"
                  disabled={running}
                  onClick={() => handleModeChange(mode.value)}
                  className={`rounded-xl border p-4 text-left transition ${
                    generationMode === mode.value
                      ? 'border-indigo-600 bg-indigo-50 ring-1 ring-indigo-600'
                      : 'border-slate-200 bg-white hover:border-indigo-300'
                  }`}
                >
                  <div className="flex items-center justify-between">
                    <span className="font-semibold text-slate-800">
                      {mode.title}
                    </span>

                    <span
                      className={`h-4 w-4 rounded-full border-2 ${
                        generationMode === mode.value
                          ? 'border-indigo-600 bg-indigo-600'
                          : 'border-slate-300'
                      }`}
                    />
                  </div>

                  <p className="mt-2 text-sm text-slate-500">
                    {mode.description}
                  </p>
                </button>
              ))}
            </div>
          </div>

          {(generationMode === 'PROGRAM' ||
            generationMode === 'INDIVIDUAL') && (
            <FormField label="Select Program" required>
              {programs.loading && !programs.data ? (
                <Spinner label="Loading programs..." />
              ) : programs.error && !programs.data ? (
                <ErrorState
                  message={programs.error}
                  onRetry={programs.refetch}
                />
              ) : (
                <select
                  className={`${inputClass} w-full sm:w-96`}
                  value={programId}
                  disabled={running}
                  onChange={(e) => {
                    setProgramId(e.target.value);
                    setClassId('');
                  }}
                >
                  <option value="">Choose a program</option>

                  {(programs.data ?? []).map((p) => (
                    <option key={p.id} value={p.id}>
                      {p.code} - {p.name}
                    </option>
                  ))}
                </select>
              )}
            </FormField>
          )}

          {generationMode === 'INDIVIDUAL' && programId && (
            <FormField label="Select Class" required>
              {classes.loading && !classes.data ? (
                <Spinner label="Loading classes..." />
              ) : classes.error && !classes.data ? (
                <ErrorState
                  message={classes.error}
                  onRetry={classes.refetch}
                />
              ) : (
                <select
                  className={`${inputClass} w-full sm:w-96`}
                  value={classId}
                  disabled={running}
                  onChange={(e) => setClassId(e.target.value)}
                >
                  <option value="">Choose a class</option>

                  {(classes.data ?? []).map((c) => (
                    <option key={c.id} value={c.id}>
                      {classLabel(c)}
                    </option>
                  ))}
                </select>
              )}

              {classes.data?.length === 0 && !classes.loading && (
                <p className="mt-2 text-sm text-amber-600">
                  No classes found for this program.
                </p>
              )}
            </FormField>
          )}

          <div className="rounded-lg border border-amber-200 bg-amber-50 p-4">
            <label className="flex cursor-pointer items-start gap-3">
              <input
                type="checkbox"
                className="mt-1 h-4 w-4"
                checked={replaceExisting}
                disabled={running}
                onChange={(e) =>
                  setReplaceExisting(e.target.checked)
                }
              />

              <span>
                <span className="font-medium text-amber-900">
                  Replace existing active timetables
                </span>

                <span className="mt-1 block text-sm text-amber-800">
                  Old timetables within the selected generation scope
                  will be archived if the new generation succeeds.
                  This action requires confirmation.
                </span>
              </span>
            </label>
          </div>

          <ReadinessPanel
            academicSession={academicSession}
            mode={generationMode}
            programId={programId}
            classId={classId}
            disabled={running}
          />

          <Button
            onClick={run}
            disabled={
              running ||
              ((generationMode === 'PROGRAM' ||
                generationMode === 'INDIVIDUAL') &&
                (!programId || programs.loading)) ||
              (generationMode === 'INDIVIDUAL' &&
                (!classId || classes.loading))
            }
          >
            {running ? 'Generating...' : 'Generate Timetable'}
          </Button>

          {running && (
            <Spinner label="Searching for a valid timetable arrangement. Please wait..." />
          )}
        </div>
      </Card>

      {result && (
        <Card title="Last Generation Result">
          <div className="flex flex-wrap items-center gap-3">
            <StatusBadge status={result.status} />

            <span className="text-sm text-slate-600">
              Generation #{result.generationId}
            </span>

            {result.mode && (
              <span className="text-sm text-slate-600">
                Mode: {result.mode}
              </span>
            )}
          </div>

          {result.scopeCodes?.length > 0 && (
            <p className="mt-3 text-sm text-slate-600">
              Generated scope: {result.scopeCodes.join(', ')}
            </p>
          )}

          <dl className="mt-4 grid grid-cols-2 gap-4 sm:grid-cols-4">
            <Metric
              label="Sessions Scheduled"
              value={`${result.scheduledSessions ?? 0} / ${result.totalSessions ?? 0}`}
            />

            <Metric
              label="Teaching Periods"
              value={result.totalPeriods ?? '-'}
            />

            <Metric
              label="Solver Nodes"
              value={result.solverNodes ?? '-'}
            />

            <Metric
              label="Duration"
              value={
                result.durationMs != null
                  ? `${result.durationMs} ms`
                  : '-'
              }
            />
          </dl>

          {result.status === 'SUCCESS' && (
            <Link
              to={`/timetable?generationId=${result.generationId}`}
              className="mt-4 inline-block text-sm font-medium text-indigo-600 hover:underline"
            >
              Open this timetable
            </Link>
          )}

          {result.status !== 'SUCCESS' && (
            <div className="mt-4 rounded-lg border border-red-200 bg-red-50 p-4">
              <p className="font-semibold text-red-700">
                {result.reasonCode}
              </p>

              <p className="mt-1 text-sm text-red-700">
                {result.message}
              </p>

              {result.blockingSessions?.length > 0 && (
                <>
                  <p className="mt-3 text-sm font-medium text-red-800">
                    Blocking Sessions
                  </p>

                  <ul className="mt-1 list-disc space-y-1 pl-5 text-sm text-red-800">
                    {result.blockingSessions.map((b, index) => (
                      <li key={b.sessionKey ?? index}>
                        <span className="font-mono">
                          {b.sessionKey}
                        </span>
                        {' - '}
                        {b.reason}
                      </li>
                    ))}
                  </ul>
                </>
              )}

              <Link
                to="/conflicts"
                className="mt-3 inline-block text-sm font-medium text-red-700 hover:underline"
              >
                Open conflict report
              </Link>
            </div>
          )}
        </Card>
      )}

      <Card title="Generation History">
        {history.loading && !history.data ? (
          <Spinner />
        ) : history.error && !history.data ? (
          <ErrorState
            message={history.error}
            onRetry={history.refetch}
          />
        ) : (
          <DataTable
            columns={historyColumns}
            rows={history.data ?? []}
            searchPlaceholder="Search generation history..."
            emptyTitle="No generations yet"
            emptyMessage="Run the generator to create the first timetable."
          />
        )}
      </Card>
    </>
  );
}
