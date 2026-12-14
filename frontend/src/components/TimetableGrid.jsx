import { DAY_ORDER, SESSION_LETTER, formatDay, formatEnum, formatTime } from '../utils/format.js';
import { EmptyState } from './StateViews.jsx';

const BLOCK_COLORS = [
  'border-indigo-500 bg-indigo-50',
  'border-emerald-500 bg-emerald-50',
  'border-amber-500 bg-amber-50',
  'border-rose-500 bg-rose-50',
  'border-sky-500 bg-sky-50',
  'border-violet-500 bg-violet-50',
];

// Entries that belong to the same practical block (same blockId) share a colour.
function colorFor(entry) {
  if (entry.blockId == null) {
    return 'border-slate-400 bg-white';
  }

  const blockId = String(entry.blockId);

  const hash = [...blockId].reduce(
    (sum, ch) => sum + ch.charCodeAt(0),
    0
  );

  return BLOCK_COLORS[hash % BLOCK_COLORS.length];
}
// One row per period number. A row is a break row only if no slot for that period is teaching.
function buildPeriods(slots) {
  const numbers = [...new Set(slots.map((s) => s.periodNumber))].sort((a, b) => a - b);
  return numbers.map((n) => {
    const group = slots.filter((s) => s.periodNumber === n);
    const teaching = group.some((s) => s.slotType === 'TEACHING');
    const sample = group[0];
    return {
      periodNumber: n,
      startTime: sample.startTime,
      endTime: sample.endTime,
      slotType: teaching ? 'TEACHING' : sample.slotType,
    };
  });
}

// Week mode: one column per weekday. Day mode: one column per class.
function buildColumns(mode, slots, entries) {
  if (mode === 'day') {
    const classes = new Map();
    entries.forEach((e) => classes.set(e.classId, e.classCode));
    return [...classes.entries()]
      .sort((a, b) => String(a[1]).localeCompare(String(b[1])))
      .map(([id, label]) => ({ key: String(id), header: label, match: (e) => e.classId === id }));
  }
  return DAY_ORDER.filter((d) => slots.some((s) => s.dayOfWeek === d)).map((d) => ({
    key: d,
    header: formatDay(d),
    match: (e) => e.dayOfWeek === d,
  }));
}

export default function TimetableGrid({ mode = 'week', slots, entries, showClass = false }) {
  if (entries.length === 0) {
    return <EmptyState title="No timetable entries" message="Nothing is scheduled for this selection." />;
  }

  const periods = buildPeriods(slots);
  const columns = buildColumns(mode, slots, entries);

  return (
    <div className="overflow-x-auto rounded-lg border border-slate-200">
      <table className="min-w-full border-collapse text-sm">
        <thead className="bg-slate-50">
          <tr>
            <th className="w-36 border-b border-slate-200 p-3 text-left font-semibold text-slate-600">Period</th>
            {columns.map((column) => (
              <th
                key={column.key}
                className="whitespace-nowrap border-b border-slate-200 p-3 text-left font-semibold text-slate-600"
              >
                {column.header}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {periods.map((period) =>
            period.slotType !== 'TEACHING' ? (
              <tr key={period.periodNumber} className="bg-slate-100">
                <td colSpan={columns.length + 1} className="p-2 text-center text-xs font-medium uppercase tracking-wide text-slate-500">
                  {formatTime(period.startTime)} - {formatTime(period.endTime)} · {formatEnum(period.slotType)}
                </td>
              </tr>
            ) : (
              <tr key={period.periodNumber} className="align-top">
                <td className="whitespace-nowrap border-b border-slate-100 p-3 text-xs text-slate-500">
                  <div className="font-semibold text-slate-700">Period {period.periodNumber}</div>
                  {formatTime(period.startTime)} - {formatTime(period.endTime)}
                </td>
                {columns.map((column) => (
                  <td key={column.key} className="min-w-44 border-b border-slate-100 p-2">
                    <div className="space-y-1">
                      {entries
                        .filter((e) => e.periodNumber === period.periodNumber && column.match(e))
                        .map((e) => (
                          <div key={e.id} className={`rounded border-l-4 p-2 text-xs ${colorFor(e)}`}>
                            <div className="font-semibold text-slate-800">
                              {e.subjectCode}{' '}
                              <span className="font-normal text-slate-500">({SESSION_LETTER[e.sessionType]})</span>
                            </div>
                            <div className="text-slate-600">
                              {e.batchNo > 0 ? `Batch ${e.batchNo}` : 'Whole class'} · {e.classroomCode}
                            </div>
                            <div className="text-slate-600">
                              {e.facultyCode}
                              {showClass ? ` · ${e.classCode}` : ''}
                            </div>
                          </div>
                        ))}
                    </div>
                  </td>
                ))}
              </tr>
            )
          )}
        </tbody>
      </table>
    </div>
  );
}
