import { useState } from 'react';
import Button from './Button.jsx';
import StatusBadge from './StatusBadge.jsx';
import { Spinner } from './StateViews.jsx';
import { getErrorMessage } from '../services/api.js';
import { getReadiness } from '../services/timetableService.js';

function getIssueDetails(issue) {
  const parts = String(issue.entityKey ?? '').split('|');

  // Teaching-assignment keys are sent by ReadinessService as:
  // CLASS_CODE|SUBJECT_CODE|SESSION_TYPE|BATCH_NUMBER
  if (issue.entity === 'TeachingAssignment' && parts.length >= 3) {
    const [classCode, subjectCode, sessionType, batchPart] = parts;
    const requiredMatch = String(issue.message ?? '').match(/(?:covers|require[d]?)\s*\(?([0-9]+)\)?/i);
    const assignedMatch = String(issue.message ?? '').match(/Assigned hours\s*\((\d+)\)/i);
    const isMissing = issue.code === 'MISSING_ASSIGNMENT';
    const batchNumber = batchPart?.match(/^B(\d+)$/i)?.[1];

    return {
      classCode,
      subjectCode,
      sessionType,
      batch: batchNumber && Number(batchNumber) > 0 ? `Batch ${batchNumber}` : 'Whole class',
      requiredHours: requiredMatch?.[1] ?? null,
      assignedHours: isMissing ? '0' : (assignedMatch?.[1] ?? null),
    };
  }

  return null;
}

function IssueList({ title, items, tone }) {
  if (!items?.length) return null;
  const styles = tone === 'error'
    ? 'border-red-200 bg-red-50 text-red-800'
    : 'border-amber-200 bg-amber-50 text-amber-900';

  return (
    <div className={`mt-4 rounded-lg border p-4 ${styles}`}>
      <p className="text-sm font-semibold">{title} ({items.length})</p>
      <ul className="mt-2 max-h-96 space-y-3 overflow-y-auto text-sm">
        {items.map((issue, index) => {
          const details = getIssueDetails(issue);
          return (
            <li
              key={`${issue.code}-${issue.entityKey ?? ''}-${index}`}
              className="rounded-md border border-current/15 bg-white/70 p-3"
            >
              <p className="font-mono text-xs font-semibold">{issue.code}</p>
              {details && (
                <dl className="mt-2 grid grid-cols-2 gap-x-4 gap-y-2 sm:grid-cols-3">
                  <div>
                    <dt className="text-xs opacity-70">Class</dt>
                    <dd className="font-semibold">{details.classCode}</dd>
                  </div>
                  <div>
                    <dt className="text-xs opacity-70">Subject code</dt>
                    <dd className="font-semibold">{details.subjectCode}</dd>
                  </div>
                  <div>
                    <dt className="text-xs opacity-70">Session</dt>
                    <dd className="font-semibold">{details.sessionType}</dd>
                  </div>
                  <div>
                    <dt className="text-xs opacity-70">Coverage</dt>
                    <dd className="font-semibold">
                      {details.assignedHours != null ? `${details.assignedHours} / ` : ''}
                      {details.requiredHours != null ? `${details.requiredHours} required hours` : 'See details'}
                    </dd>
                  </div>
                  <div>
                    <dt className="text-xs opacity-70">Scope</dt>
                    <dd className="font-semibold">{details.batch}</dd>
                  </div>
                </dl>
              )}
              <p className="mt-2">{issue.message}</p>
              {!details && issue.entityKey && (
                <p className="mt-1 text-xs opacity-75">Reference: {issue.entityKey}</p>
              )}
            </li>
          );
        })}
      </ul>
    </div>
  );
}

function Count({ label, value }) {
  return (
    <div className="rounded-lg bg-slate-50 p-3">
      <dt className="text-xs text-slate-500">{label}</dt>
      <dd className="mt-1 text-lg font-semibold text-slate-800">{value ?? '-'}</dd>
    </div>
  );
}

export default function ReadinessPanel({ academicSession, mode, programId, classId, disabled }) {
  const [loading, setLoading] = useState(false);
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');

  const check = async () => {
    setLoading(true);
    setError('');
    setReport(null);

    const params = { academicSession: academicSession.trim(), mode };
    if (mode === 'PROGRAM' && programId) params.programId = Number(programId);
    if (mode === 'INDIVIDUAL' && classId) params.classIds = Number(classId);

    try {
      setReport(await getReadiness(params));
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setLoading(false);
    }
  };

  const canCheck = !disabled && !loading && academicSession.trim() &&
    (mode === 'WHOLE_COLLEGE' ||
      (mode === 'PROGRAM' && programId) ||
      (mode === 'INDIVIDUAL' && programId && classId));

  return (
    <div className="rounded-lg border border-slate-200 p-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-sm font-semibold text-slate-800">Readiness check</h3>
          <p className="text-sm text-slate-500">
            Check required data and warnings before starting timetable generation.
          </p>
        </div>
        <Button variant="secondary" onClick={check} disabled={!canCheck}>
          {loading ? 'Checking...' : 'Check readiness'}
        </Button>
      </div>

      {loading && <Spinner label="Checking data..." />}
      {error && <p className="mt-3 rounded-lg bg-red-50 p-3 text-sm text-red-700">{error}</p>}

      {report && (
        <div className="mt-4">
          <div className="flex flex-wrap items-center gap-3">
            <StatusBadge
              status={report.ready ? 'SUCCESS' : 'VALIDATION_ERROR'}
              label={report.ready ? 'READY TO GENERATE' : 'NOT READY'}
            />
            <span className="text-sm text-slate-600">
              {report.errors?.length ?? 0} error(s), {report.warnings?.length ?? 0} warning(s)
            </span>
          </div>
          <dl className="mt-3 grid grid-cols-2 gap-3 sm:grid-cols-4">
            <Count label="Classes" value={report.classCount} />
            <Count label="Subject links" value={report.subjectLinkCount} />
            <Count label="Teaching assignments" value={report.teachingAssignmentCount} />
            <Count label="Estimated sessions" value={report.totalRequiredSessionsEstimate} />
          </dl>
          <IssueList title="Errors (must be fixed)" items={report.errors} tone="error" />
          <IssueList title="Warnings" items={report.warnings} tone="warning" />
        </div>
      )}
    </div>
  );
}
