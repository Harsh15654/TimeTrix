
import { useEffect, useMemo, useState } from 'react';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import FormField, { inputClass } from '../components/FormField.jsx';
import Modal from '../components/Modal.jsx';
import PageHeader from '../components/PageHeader.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';
import useDelete from '../hooks/useDelete.js';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import { getErrorMessage } from '../services/api.js';
import { listClasses, getClassSubjects } from '../services/classService.js';
import { listFaculty, getFacultySubjects } from '../services/facultyService.js';
import {
  createTeachingAssignment,
  deleteTeachingAssignment,
  listTeachingAssignments,
  updateTeachingAssignment,
} from '../services/teachingAssignmentService.js';
import { classLabel, formatEnum } from '../utils/format.js';

const SESSION_TYPES = ['LECTURE', 'TUTORIAL', 'PRACTICAL'];

const emptyForm = {
  classId: '',
  subjectId: '',
  facultyId: '',
  sessionType: 'LECTURE',
  weeklyHours: 1,
  batchNo: 0,
  notes: '',
};

export default function TeachingAssignmentsPage() {
  const { notify } = useNotification();
  const remove = useDelete();

  const classes = useFetch(listClasses);
  const faculty = useFetch(listFaculty);

  const [classFilter, setClassFilter] = useState('');

  const assignments = useFetch(
    () => listTeachingAssignments(
      classFilter ? { classId: Number(classFilter) } : {}
    ),
    [classFilter]
  );

  const [editor, setEditor] = useState(null);
  const [form, setForm] = useState(emptyForm);
  const [classSubjects, setClassSubjects] = useState([]);
  const [eligibleFaculty, setEligibleFaculty] = useState([]);
  const [loadingOptions, setLoadingOptions] = useState(false);
  const [saving, setSaving] = useState(false);
  const [formError, setFormError] = useState('');
  const [bulkOpen, setBulkOpen] = useState(false);
  const [bulkClassId, setBulkClassId] = useState('');
  const [bulkSubjects, setBulkSubjects] = useState([]);
  const [bulkRows, setBulkRows] = useState([]);
  const [bulkLoading, setBulkLoading] = useState(false);
  const [bulkSaving, setBulkSaving] = useState(false);
  const [bulkErrors, setBulkErrors] = useState([]);

  const selectedSubject = classSubjects.find(
    (subject) => Number(subject.id) === Number(form.subjectId)
  );

  const autoHours = !selectedSubject
    ? 0
    : form.sessionType === 'LECTURE'
      ? Number(selectedSubject.lectureHours ?? 0)
      : form.sessionType === 'TUTORIAL'
        ? Number(selectedSubject.tutorialHours ?? 0)
        : Number(selectedSubject.practicalHours ?? 0);

  useEffect(() => {
    let cancelled = false;

    async function loadClassSubjects() {
      if (!editor || !form.classId) {
        setClassSubjects([]);
        return;
      }

      setLoadingOptions(true);
      try {
        const mapped = await getClassSubjects(Number(form.classId));
        if (!cancelled) {
          setClassSubjects(mapped);
          if (form.subjectId && !mapped.some(
            (subject) => Number(subject.id) === Number(form.subjectId)
          )) {
            setForm((prev) => ({ ...prev, subjectId: '', facultyId: '' }));
            setEligibleFaculty([]);
          }
        }
      } catch (error) {
        if (!cancelled) setFormError(getErrorMessage(error));
      } finally {
        if (!cancelled) setLoadingOptions(false);
      }
    }

    loadClassSubjects();
    return () => { cancelled = true; };
  }, [editor, form.classId]);

  useEffect(() => {
    let cancelled = false;

    async function loadEligibleFaculty() {
      if (!editor || !form.subjectId) {
        setEligibleFaculty([]);
        return;
      }

      setLoadingOptions(true);
      try {
        const activeFaculty = (faculty.data ?? []).filter((person) => person.active);
        const checks = await Promise.all(activeFaculty.map(async (person) => {
          const subjects = await getFacultySubjects(Number(person.id));
          return subjects.some((subject) => Number(subject.id) === Number(form.subjectId))
            ? person
            : null;
        }));

        if (!cancelled) {
          const matches = checks.filter(Boolean);
          setEligibleFaculty(matches);
          if (form.facultyId && !matches.some(
            (person) => Number(person.id) === Number(form.facultyId)
          )) {
            setForm((prev) => ({ ...prev, facultyId: '' }));
          }
        }
      } catch (error) {
        if (!cancelled) setFormError(getErrorMessage(error));
      } finally {
        if (!cancelled) setLoadingOptions(false);
      }
    }

    loadEligibleFaculty();
    return () => { cancelled = true; };
  }, [editor, form.subjectId, faculty.data]);

  const openBulk = () => {
    setBulkClassId(classFilter || classes.data?.[0]?.id || '');
    setBulkSubjects([]);
    setBulkRows([]);
    setBulkErrors([]);
    setBulkOpen(true);
  };

  useEffect(() => {
    let cancelled = false;
    async function loadBulkOptions() {
      if (!bulkOpen || !bulkClassId) {
        setBulkSubjects([]);
        setBulkRows([]);
        return;
      }
      setBulkLoading(true);
      setBulkErrors([]);
      try {
        const [mapped, existingAssignments] = await Promise.all([
          getClassSubjects(Number(bulkClassId)),
          listTeachingAssignments({ classId: Number(bulkClassId) }),
        ]);
        const activeFaculty = (faculty.data ?? []).filter((person) => person.active);
        const eligibility = await Promise.all(activeFaculty.map(async (person) => ({
          person,
          subjects: await getFacultySubjects(Number(person.id)),
        })));
        if (cancelled) return;
        const bySubject = {};
        eligibility.forEach(({ person, subjects }) => {
          subjects.forEach((subject) => {
            const key = Number(subject.id);
            bySubject[key] = bySubject[key] || [];
            bySubject[key].push(person);
          });
        });
        setBulkSubjects(mapped);

        const selectedClass = (classes.data ?? []).find(
          (item) => Number(item.id) === Number(bulkClassId)
        );
        const batchCount = Math.max(1, Number(selectedClass?.batchCount ?? 1));
        const rows = [];
        mapped.forEach((subject) => {
          const sessionDefinitions = [
            { sessionType: 'LECTURE', hours: Number(subject.lectureHours ?? 0), batches: [0] },
            { sessionType: 'TUTORIAL', hours: Number(subject.tutorialHours ?? 0), batches: Array.from({ length: batchCount }, (_, i) => i + 1) },
            { sessionType: 'PRACTICAL', hours: Number(subject.practicalHours ?? 0), batches: Array.from({ length: batchCount }, (_, i) => i + 1) },
          ];
          sessionDefinitions.forEach(({ sessionType, hours, batches }) => {
            if (hours <= 0) return;
            batches.forEach((batchNo) => {
              const alreadyAssigned = existingAssignments.some((assignment) =>
                Number(assignment.subjectId) === Number(subject.id) &&
                assignment.sessionType === sessionType &&
                (Number(assignment.batchNo ?? 0) === batchNo ||
                  (batchNo > 0 && Number(assignment.batchNo ?? 0) === 0))
              );
              // Show only missing work. A batch-0 tutorial/practical assignment
              // covers every batch, so those rows are already complete too.
              if (alreadyAssigned) return;
              rows.push({
                key: `${subject.id}-${sessionType}-B${batchNo}`,
                subjectId: String(subject.id),
                sessionType,
                weeklyHours: hours,
                facultyId: '',
                batchNo,
                notes: '',
                eligibleFaculty: bySubject[Number(subject.id)] || [],
                include: true,
              });
            });
          });
        });
        setBulkRows(rows);
      } catch (error) {
        if (!cancelled) setBulkErrors([`Could not load remaining assignments: ${getErrorMessage(error)}`]);
      } finally {
        if (!cancelled) setBulkLoading(false);
      }
    }
    loadBulkOptions();
    return () => { cancelled = true; };
  }, [bulkOpen, bulkClassId, faculty.data, classes.data]);

  const updateBulkRow = (key, field, value) => {
    setBulkRows((prev) => prev.map((row) => row.key === key ? { ...row, [field]: value } : row));
  };

  const saveBulk = async (event) => {
    event.preventDefault();
    const selected = bulkRows.filter((row) => row.include);
    if (!bulkClassId || !selected.length) {
      setBulkErrors(['Select at least one assignment row to save.']);
      return;
    }
    const invalid = selected.filter((row) => !row.facultyId || !row.weeklyHours ||
      !row.eligibleFaculty.some((person) => Number(person.id) === Number(row.facultyId)) ||
      (row.sessionType === 'PRACTICAL' && Number(row.weeklyHours) % 2 !== 0));
    if (invalid.length) {
      setBulkErrors(invalid.map((row) => {
        const subject = bulkSubjects.find((item) => Number(item.id) === Number(row.subjectId));
        return `${subject?.code || 'Subject'} / ${formatEnum(row.sessionType)}: choose an eligible faculty${row.sessionType === 'PRACTICAL' ? ' and ensure practical hours are even' : ''}.`;
      }));
      return;
    }
    setBulkSaving(true);
    setBulkErrors([]);
    let saved = 0;
    const failures = [];
    for (const row of selected) {
      const subject = bulkSubjects.find((item) => Number(item.id) === Number(row.subjectId));
      try {
        await createTeachingAssignment({
          classId: Number(bulkClassId),
          subjectId: Number(row.subjectId),
          facultyId: Number(row.facultyId),
          sessionType: row.sessionType,
          weeklyHours: Number(row.weeklyHours),
          batchNo: row.sessionType === 'LECTURE' ? 0 : Number(row.batchNo || 0),
          notes: row.notes?.trim() || null,
        });
        saved += 1;
      } catch (error) {
        failures.push(`${subject?.code || 'Subject'} / ${formatEnum(row.sessionType)}: ${getErrorMessage(error)}`);
      }
    }
    setBulkSaving(false);
    assignments.refetch();
    if (failures.length) {
      setBulkErrors([`${saved} assignment(s) saved. ${failures.length} failed:`, ...failures]);
      if (saved > 0) notify(`${saved} bulk assignment(s) saved; ${failures.length} need attention.`);
    } else {
      notify(`${saved} teaching assignment(s) saved successfully.`);
      setBulkOpen(false);
    }
  };

  const openCreate = () => {
    setForm({ ...emptyForm, classId: classes.data?.[0]?.id ?? '' });
    setClassSubjects([]);
    setEligibleFaculty([]);
    setFormError('');
    setEditor({ row: null });
  };

  const openEdit = (row) => {
    setForm({
      classId: row.classId,
      subjectId: row.subjectId,
      facultyId: row.facultyId,
      sessionType: row.sessionType,
      weeklyHours: row.weeklyHours,
      batchNo: row.batchNo ?? 0,
      notes: row.notes ?? '',
    });
    setClassSubjects([]);
    setEligibleFaculty([]);
    setFormError('');
    setEditor({ row });
  };

  const closeEditor = () => {
    if (saving) return;
    setEditor(null);
    setFormError('');
  };

  const setField = (name, value) => {
    setForm((prev) => ({
      ...prev,
      [name]: value,
      ...(name === 'classId' ? { subjectId: '', facultyId: '' } : {}),
      ...(name === 'subjectId' ? { facultyId: '' } : {}),
    }));

    if (name === 'classId' || name === 'subjectId') setEligibleFaculty([]);
    if (name === 'classId') setClassSubjects([]);
    setFormError('');
  };

  const save = async (event) => {
    event.preventDefault();
    setFormError('');

    if (!form.classId || !form.subjectId || !form.facultyId) {
      setFormError(
        'Class, subject and faculty are required.'
      );
      return;
    }

    if (!autoHours || autoHours < 1) {
      setFormError(
        `The selected subject has no ${formatEnum(form.sessionType)} hours in its L-T-P configuration.`
      );
      return;
    }

    if (
      form.facultyId &&
      !eligibleFaculty.some(
        (person) => Number(person.id) === Number(form.facultyId)
      )
    ) {
      setFormError(
        'Selected faculty is not marked eligible for this subject, or the subject is not mapped to this class.'
      );
      return;
    }

    const body = {
      classId: Number(form.classId),
      subjectId: Number(form.subjectId),
      facultyId: Number(form.facultyId),
      sessionType: form.sessionType,
      weeklyHours: autoHours,
      batchNo: form.sessionType === 'LECTURE' ? 0 : Number(form.batchNo || 0),
      notes: form.notes.trim() || null,
    };

    setSaving(true);

    try {
      if (editor.row) {
        await updateTeachingAssignment(editor.row.id, body);
      } else {
        await createTeachingAssignment(body);
      }

      notify(
        `Teaching assignment ${
          editor.row ? 'updated' : 'created'
        } successfully.`
      );

      setEditor(null);
      assignments.refetch();
    } catch (error) {
      setFormError(getErrorMessage(error));
    } finally {
      setSaving(false);
    }
  };
    const assignmentRows = assignments.data ?? [];

  const assignmentStats = [
    {
      label: 'Total assignments',
      value: assignmentRows.length,
      note: 'All recorded allocations',
    },
    {
      label: 'Lecture assignments',
      value: assignmentRows.filter((r) => r.sessionType === 'LECTURE').length,
      note: 'Theory teaching sessions',
    },
    {
      label: 'Practical assignments',
      value: assignmentRows.filter((r) => r.sessionType === 'PRACTICAL').length,
      note: 'Lab and batch sessions',
    },
    {
      label: 'Tutorial assignments',
      value: assignmentRows.filter((r) => r.sessionType === 'TUTORIAL').length,
      note: 'Tutorial teaching sessions',
    },
  ];

  const columns = [
    { key: 'classCode', header: 'Class' },
    { key: 'subjectCode', header: 'Subject code' },
    { key: 'subjectName', header: 'Subject' },
    { key: 'facultyCode', header: 'Faculty code' },
    { key: 'facultyName', header: 'Faculty' },
    {
      key: 'sessionType',
      header: 'Session',
      render: (r) => formatEnum(r.sessionType),
    },
    { key: 'weeklyHours', header: 'Weekly hours' },
    {
      key: 'batchNo',
      header: 'Batch',
      render: (r) =>
        r.batchNo > 0
          ? `Batch ${r.batchNo}`
          : 'All / no batch',
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex gap-1">
          <Button
            variant="ghost"
            onClick={() => openEdit(r)}
          >
            Edit
          </Button>

          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete ${r.subjectCode} assigned to ${r.facultyName}?`,
                action: () => deleteTeachingAssignment(r.id),
                onDone: assignments.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  const loading =
    classes.loading ||
    faculty.loading ||
    assignments.loading;

  if (loading && !assignments.data) {
    return (
      <Spinner label="Loading teaching assignment data..." />
    );
  }

  if (assignments.error && !assignments.data) {
    return (
      <ErrorState
        message={assignments.error}
        onRetry={assignments.refetch}
      />
    );
  }

  return (
    <>
      <PageHeader
        title="Teaching Assignments"
        description="Assign an eligible faculty member to teach a subject for a specific class, session type and weekly workload."
        actions={
          <div className="flex flex-wrap gap-2">
            <Button variant="secondary" onClick={openBulk} disabled={!classes.data?.length || faculty.loading}>
              Bulk assign class
            </Button>
            <Button onClick={openCreate} disabled={!classes.data?.length}>
              Add assignment
            </Button>
          </div>
        }
      />
      <section className="tt-assignment-stats" aria-label="Assignment summary">
        {assignmentStats.map((stat) => (
          <article className="tt-assignment-stat" key={stat.label}>
            <p className="tt-assignment-stat-label">{stat.label}</p>
            <p className="tt-assignment-stat-value">{stat.value}</p>
            <p className="tt-assignment-stat-note">{stat.note}</p>
          </article>
        ))}
      </section>
      <Card
        title="Assignment records"
        actions={
          <select
            className={`${inputClass} min-w-52`}
            value={classFilter}
            onChange={(e) => setClassFilter(e.target.value)}
          >
            <option value="">All classes</option>

            {(classes.data ?? []).map((c) => (
              <option key={c.id} value={c.id}>
                {classLabel(c)}
              </option>
            ))}
          </select>
        }
      >
        {assignments.loading && !assignments.data ? (
          <Spinner />
        ) : (
          <DataTable
            columns={columns}
            rows={assignments.data ?? []}
            searchPlaceholder="Search class, subject or faculty..."
            emptyTitle="No teaching assignments yet"
            emptyMessage="Create assignments after mapping subjects to classes and setting faculty subject eligibility."
          />
        )}
      </Card>

      {bulkOpen && (
        <Modal
          title="Bulk Teaching Assignment"
          onClose={() => !bulkSaving && setBulkOpen(false)}
          wide
          footer={
            <>
              <Button variant="secondary" onClick={() => setBulkOpen(false)} disabled={bulkSaving}>Cancel</Button>
              <Button type="submit" form="bulk-teaching-assignment-form" disabled={bulkSaving || bulkLoading || !bulkRows.length}>
                {bulkSaving ? 'Saving assignments...' : 'Save selected assignments'}
              </Button>
            </>
          }
        >
          <form id="bulk-teaching-assignment-form" onSubmit={saveBulk} className="grid gap-4">
            <FormField label="Class" required>
              <select className={inputClass} value={bulkClassId} onChange={(e) => setBulkClassId(e.target.value)}>
                <option value="">Select class</option>
                {(classes.data ?? []).map((c) => <option key={c.id} value={c.id}>{classLabel(c)} — {c.programName}</option>)}
              </select>
            </FormField>
            {bulkErrors.length > 0 && <div className="rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700 space-y-1">{bulkErrors.map((error, index) => <div key={index}>{error}</div>)}</div>}
            {bulkLoading ? <Spinner label="Loading mapped subjects and eligible faculty..." /> : (
              <div className="space-y-3">
                <p className="text-sm text-slate-600">Only unassigned subject/session/batch combinations are shown. Tutorials and practicals are listed separately for every configured class batch. Faculty options are filtered by subject eligibility.</p>
                {bulkRows.map((row) => {
                  const subject = bulkSubjects.find((item) => Number(item.id) === Number(row.subjectId));
                  return (
                    <div key={row.key} className="grid gap-3 rounded-xl border border-slate-200 p-3 sm:grid-cols-[auto_minmax(0,1.3fr)_minmax(0,1fr)_110px_90px] sm:items-end">
                      <label className="flex items-center gap-2 text-sm"><input type="checkbox" checked={row.include} onChange={(e) => updateBulkRow(row.key, 'include', e.target.checked)} /> Include</label>
                      <div className="min-w-0"><div className="text-xs text-slate-500">Subject · {formatEnum(row.sessionType)} · {row.batchNo === 0 ? 'Whole class' : `Batch ${row.batchNo}`}</div><div className="truncate text-sm font-medium">{subject?.code} — {subject?.name}</div></div>
                      <FormField label="Eligible faculty"><select className={inputClass} value={row.facultyId} onChange={(e) => updateBulkRow(row.key, 'facultyId', e.target.value)} disabled={!row.eligibleFaculty.length}><option value="">{row.eligibleFaculty.length ? 'Select faculty' : 'No eligible faculty'}</option>{row.eligibleFaculty.map((person) => <option key={person.id} value={person.id}>{person.employeeCode} — {person.fullName}</option>)}</select></FormField>
                      <FormField label="Weekly hours"><input className={inputClass} value={row.weeklyHours} readOnly disabled /></FormField>
                      <FormField label="Batch"><input className={inputClass} value={row.batchNo === 0 ? 'Whole class' : `Batch ${row.batchNo}`} readOnly disabled /></FormField>
                    </div>
                  );
                })}
                {!bulkRows.length && <div className="rounded-xl bg-slate-50 p-4 text-sm text-slate-600">All mapped subject sessions and batches already have assignments, or no assignable hours are configured for this class.</div>}
              </div>
            )}
          </form>
        </Modal>
      )}

      {editor && (
        <Modal
          title={
            editor.row
              ? 'Edit teaching assignment'
              : 'Create teaching assignment'
          }
          onClose={closeEditor}
          wide
          footer={
            <>
              <Button
                variant="secondary"
                onClick={closeEditor}
                disabled={saving}
              >
                Cancel
              </Button>

              <Button
                type="submit"
                form="teaching-assignment-form"
                disabled={saving || loadingOptions}
              >
                {saving ? 'Saving...' : 'Save assignment'}
              </Button>
            </>
          }
        >
          <form
            id="teaching-assignment-form"
            onSubmit={save}
            className="grid gap-4 sm:grid-cols-2"
          >
            {formError && (
              <div className="sm:col-span-2 rounded-xl border border-red-200 bg-red-50 p-3 text-sm text-red-700">
                {formError}
              </div>
            )}

            <FormField label="Class" required>
              <select
                className={inputClass}
                value={form.classId}
                onChange={(e) =>
                  setField('classId', e.target.value)
                }
                required
              >
                <option value="">Select class</option>

                {(classes.data ?? []).map((c) => (
                  <option key={c.id} value={c.id}>
                    {classLabel(c)} — {c.programName}
                  </option>
                ))}
              </select>
            </FormField>

            <FormField
              label="Subject"
              required
              hint="Only subjects mapped to the selected class are shown."
            >
              <select
                className={inputClass}
                value={form.subjectId}
                onChange={(e) => setField('subjectId', e.target.value)}
                disabled={!form.classId || loadingOptions}
                required
              >
                <option value="">
                  {loadingOptions && !classSubjects.length ? 'Loading subjects...' : 'Select subject'}
                </option>
                {classSubjects.map((subject) => (
                  <option key={subject.id} value={subject.id}>
                    {subject.code} — {subject.name}
                  </option>
                ))}
              </select>
            </FormField>

            <FormField
              label="Faculty"
              required
              hint={form.subjectId
                ? 'Only active faculty eligible for this subject are shown.'
                : 'Select a subject first to see eligible faculty.'}
            >
              <select
                className={inputClass}
                value={form.facultyId}
                onChange={(e) => setField('facultyId', e.target.value)}
                disabled={!form.subjectId || loadingOptions}
                required
              >
                <option value="">
                  {!form.subjectId
                    ? 'Select subject first'
                    : loadingOptions
                      ? 'Finding eligible faculty...'
                      : eligibleFaculty.length
                        ? 'Select eligible faculty'
                        : 'No eligible faculty found'}
                </option>
                {eligibleFaculty.map((person) => (
                  <option key={person.id} value={person.id}>
                    {person.employeeCode} — {person.fullName}
                  </option>
                ))}
              </select>
            </FormField>

            <FormField label="Session type" required>
              <select
                className={inputClass}
                value={form.sessionType}
                onChange={(e) =>
                  setField('sessionType', e.target.value)
                }
              >
                {SESSION_TYPES.map((type) => (
                  <option key={type} value={type}>
                    {formatEnum(type)}
                  </option>
                ))}
              </select>
            </FormField>

            <FormField
              label="Weekly hours"
              required
              hint="Calculated automatically from the selected subject's L-T-P values."
            >
              <input
                className={inputClass}
                value={form.subjectId ? autoHours : ''}
                readOnly
                disabled
              />
            </FormField>

            <FormField
              label="Batch number"
              hint="0 means no specific batch; use 1, 2, 3... for a practical batch."
            >
              <input
                className={inputClass}
                type="number"
                min="0"
                max="6"
                value={form.batchNo}
                onChange={(e) =>
                  setField('batchNo', e.target.value)
                }
              />
            </FormField>

            <FormField
              label="Notes"
              hint="Optional, maximum 200 characters."
            >
              <input
                className={inputClass}
                maxLength="200"
                value={form.notes}
                onChange={(e) =>
                  setField('notes', e.target.value)
                }
                placeholder="Optional assignment note"
              />
            </FormField>
          </form>
        </Modal>
      )}
    </>
  );
}
