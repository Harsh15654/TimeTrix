export const DAY_ORDER = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'];

export function formatDay(day) {
  if (!day) return '';
  return day.charAt(0) + day.slice(1).toLowerCase();
}

export function formatEnum(value) {
  if (!value) return '';
  return value.replaceAll('_', ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
}

// Backend returns LocalTime as "09:00:00". The UI shows "09:00".
export function formatTime(value) {
  return value ? String(value).slice(0, 5) : '';
}

export function formatDateTime(value) {
  return value ? new Date(value).toLocaleString() : '-';
}

// Builds the class label, for example PA-S3 or PA-S3-A.
export function classLabel(c) {
  if (!c) return '';
  return `${c.programCode}-S${c.semester}${c.section ? `-${c.section}` : ''}`;
}

export function toOptions(items, labelFn, valueKey = 'id') {
  return items.map((item) => ({ value: item[valueKey], label: labelFn(item) }));
}

export const DAY_OPTIONS = DAY_ORDER.slice(0, 6).map((d) => ({ value: d, label: formatDay(d) }));
export const ROOM_TYPE_OPTIONS = ['CLASSROOM', 'LAB', 'SEMINAR_HALL'].map((v) => ({ value: v, label: formatEnum(v) }));
export const SUBJECT_TYPE_OPTIONS = [
  { value: 'THEORY', label: 'Theory' },
  { value: 'PRACTICAL', label: 'Practical' },
  { value: 'THEORY_PRACTICAL', label: 'Mixed' },
];
export const SLOT_TYPE_OPTIONS = ['TEACHING', 'BREAK', 'LUNCH'].map((v) => ({ value: v, label: formatEnum(v) }));

export const SESSION_LETTER = { LECTURE: 'L', TUTORIAL: 'T', PRACTICAL: 'P' };
