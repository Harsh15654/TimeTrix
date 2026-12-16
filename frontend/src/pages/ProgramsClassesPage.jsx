
import { useState } from 'react';
import AssignmentModal from '../components/AssignmentModal.jsx';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import FormModal from '../components/FormModal.jsx';
import PageHeader from '../components/PageHeader.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';
import { inputClass } from '../components/FormField.jsx';
import useDelete from '../hooks/useDelete.js';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import { getErrorMessage } from '../services/api.js';
import {
  createClass,
  deleteClass,
  getClassSubjects,
  listClasses,
  setClassSubjects,
  updateClass,
} from '../services/classService.js';
import { listClassrooms } from '../services/classroomService.js';
import {
  createProgram,
  deleteProgram,
  listDepartments,
  listPrograms,
  updateProgram,
} from '../services/programService.js';
import { listSubjects } from '../services/subjectService.js';
import { classLabel, toOptions } from '../utils/format.js';

function SummaryItem({ icon, label, value, note }) {
  return (
    <div className="tt-program-summary-item">
      <span className="tt-program-summary-icon" aria-hidden="true">{icon}</span>
      <div className="min-w-0">
        <p className="tt-program-summary-label">{label}</p>
        <p className="tt-program-summary-value">{value}</p>
        <p className="tt-program-summary-note">{note}</p>
      </div>
    </div>
  );
}

export default function ProgramsClassesPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const [programFilter, setProgramFilter] = useState('');

  const programs = useFetch(listPrograms);
  const departments = useFetch(listDepartments);
  const classrooms = useFetch(listClassrooms);
  const classes = useFetch(() => listClasses(programFilter), [programFilter]);

  const [programEditor, setProgramEditor] = useState(null);
  const [classEditor, setClassEditor] = useState(null);
  const [assignment, setAssignment] = useState(null);

  const programRows = programs.data ?? [];
  const classRows = classes.data ?? [];
  const totalStudents = classRows.reduce(
    (total, row) => total + (Number(row.studentStrength) || 0),
    0
  );

  const programFields = [
    {
      name: 'departmentId',
      label: 'Department',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(departments.data ?? [], (d) => d.name),
    },
    { name: 'code', label: 'Program code', required: true, placeholder: 'PD' },
    { name: 'name', label: 'Program name', required: true, full: true },
    {
      name: 'durationSemesters',
      label: 'Duration (semesters)',
      type: 'number',
      min: 1,
      max: 12,
      required: true,
      default: 4,
    },
  ];

  const classFields = [
    {
      name: 'programId',
      label: 'Program',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(programRows, (p) => p.name),
    },
    { name: 'semester', label: 'Semester', type: 'number', min: 1, max: 12, required: true },
    {
      name: 'section',
      label: 'Section (optional)',
      placeholder: 'A',
      hint: 'Leave empty when the class has no section.',
    },
    {
      name: 'studentStrength',
      label: 'Student strength',
      type: 'number',
      min: 1,
      required: true,
      default: 60,
    },
    {
      name: 'batchCount',
      label: 'Number of batches',
      type: 'number',
      min: 1,
      max: 6,
      required: true,
      default: 3,
    },
    {
      name: 'homeClassroomId',
      label: 'Home classroom',
      type: 'select',
      valueType: 'number',
      options: toOptions(classrooms.data ?? [], (r) => `${r.roomCode} - ${r.name}`),
    },
  ];

  const openClassSubjects = async (row) => {
    try {
      const [subjects, assigned] = await Promise.all([
        listSubjects(),
        getClassSubjects(row.id),
      ]);

      setAssignment({
        row,
        options: subjects.map((s) => ({ id: s.id, label: s.code, sub: s.name })),
        selectedIds: assigned.map((s) => s.id),
      });
    } catch (err) {
      notify(getErrorMessage(err), 'error');
    }
  };

  const programColumns = [
    {
      key: 'code',
      header: 'Program code',
      render: (row) => <span className="tt-program-code">{row.code || '—'}</span>,
    },
    {
      key: 'name',
      header: 'Program name',
      render: (row) => (
        <span className="tt-program-primary-text">{row.name || '—'}</span>
      ),
    },
    { key: 'departmentName', header: 'Department' },
    {
      key: 'durationSemesters',
      header: 'Duration',
      render: (row) => (
        <span className="tt-program-number">
          {row.durationSemesters ?? '—'}
          <span> semesters</span>
        </span>
      ),
    },
    {
      key: 'actions',
      header: 'Manage',
      searchable: false,
      render: (row) => (
        <div className="tt-program-row-actions">
          <Button
            className="tt-program-action"
            variant="ghost"
            title={`Edit ${row.name}`}
            onClick={() => setProgramEditor({ row })}
          >
            Edit
          </Button>
          <Button
            className="tt-program-action tt-program-action-danger"
            variant="dangerGhost"
            title={`Delete ${row.name}`}
            onClick={() =>
              remove({
                message: `Delete program ${row.name}? Programs with classes cannot be deleted.`,
                action: () => deleteProgram(row.id),
                onDone: programs.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  const classColumns = [
    {
      key: 'label',
      header: 'Class',
      accessor: (row) => classLabel(row),
      render: (row) => (
        <span className="tt-program-primary-text">{classLabel(row)}</span>
      ),
    },
    { key: 'programName', header: 'Program' },
    {
      key: 'studentStrength',
      header: 'Students',
      render: (row) => (
        <span className="tt-program-number">
          {row.studentStrength ?? '—'}
          <span> students</span>
        </span>
      ),
    },
    {
      key: 'batchCount',
      header: 'Batches',
      render: (row) => (
        <span className="tt-program-number">
          {row.batchCount ?? '—'}
          <span> batches</span>
        </span>
      ),
    },
    { key: 'homeClassroomCode', header: 'Home classroom' },
    {
      key: 'actions',
      header: 'Manage',
      searchable: false,
      render: (row) => (
        <div className="tt-program-row-actions">
          <Button
            className="tt-program-action"
            variant="ghost"
            title={`Edit ${classLabel(row)}`}
            onClick={() => setClassEditor({ row })}
          >
            Edit
          </Button>
          <Button
            className="tt-program-action"
            variant="ghost"
            title={`Manage subjects for ${classLabel(row)}`}
            onClick={() => openClassSubjects(row)}
          >
            Subjects
          </Button>
          <Button
            className="tt-program-action tt-program-action-danger"
            variant="dangerGhost"
            title={`Delete ${classLabel(row)}`}
            onClick={() =>
              remove({
                message: `Delete class ${classLabel(row)}?`,
                action: () => deleteClass(row.id),
                onDone: classes.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  if (programs.loading && !programs.data) return <Spinner />;
  if (programs.error && !programs.data) {
    return <ErrorState message={programs.error} onRetry={programs.refetch} />;
  }

  return (
    <>
      <PageHeader
        title="Programs and Classes"
        description="Organise academic programs, manage class sections and maintain student capacity."
      />

      <section className="tt-programs-summary" aria-label="Academic overview">
        <SummaryItem
          icon="▤"
          label="Academic programs"
          value={programRows.length}
          note="Registered programs"
        />
        <span className="tt-program-summary-divider" />
        <SummaryItem
          icon="▦"
          label="Classes"
          value={classRows.length}
          note={programFilter ? 'Filtered classes' : 'Across all programs'}
        />
        <span className="tt-program-summary-divider" />
        <SummaryItem
          icon="◎"
          label="Student capacity"
          value={totalStudents.toLocaleString('en-IN')}
          note="Students across listed classes"
        />
        <div className="tt-program-summary-caption">
          Academic records <span>·</span> Program structure
        </div>
      </section>

      <Card
        className="tt-academic-card"
        title="Academic programs"
        actions={
          <Button onClick={() => setProgramEditor({ row: null })}>
            <span aria-hidden="true" className="text-base leading-none">＋</span>
            Add program
          </Button>
        }
      >
        <div className="tt-academic-section-intro">
          <p>Manage the degree programs offered by your institution.</p>
          <span className="tt-academic-record-count">
            {programRows.length} {programRows.length === 1 ? 'program' : 'programs'}
          </span>
        </div>

        <DataTable
          columns={programColumns}
          rows={programRows}
          showSearch={false}
          emptyTitle="No programs yet"
          emptyMessage="Add a program before creating classes."
        />
      </Card>

      <Card
        className="tt-academic-card"
        title="Classes"
        actions={
          <>
            <label className="tt-program-filter">
              <span className="sr-only">Filter classes by program</span>
              <select
                className={inputClass}
                value={programFilter}
                onChange={(event) => setProgramFilter(event.target.value)}
              >
                <option value="">All programs</option>
                {programRows.map((program) => (
                  <option key={program.id} value={program.id}>
                    {program.name}
                  </option>
                ))}
              </select>
            </label>
            <Button onClick={() => setClassEditor({ row: null })}>
              <span aria-hidden="true" className="text-base leading-none">＋</span>
              Add class
            </Button>
          </>
        }
      >
        <div className="tt-academic-section-intro">
          <p>Organise semesters, sections, student strength and classroom allocation.</p>
          <span className="tt-academic-record-count">
            {classRows.length} {classRows.length === 1 ? 'class' : 'classes'}
          </span>
        </div>

        <DataTable
          columns={classColumns}
          rows={classRows}
          searchPlaceholder="Search by class, program or classroom"
          emptyTitle="No classes found"
          emptyMessage="Add a class or change the program filter."
        />
      </Card>

      {programEditor && (
        <FormModal
          title={programEditor.row ? 'Edit program' : 'Add program'}
          fields={programFields}
          initialValues={programEditor.row ?? {}}
          onClose={() => setProgramEditor(null)}
          onSubmit={async (values) => {
            if (programEditor.row) {
              await updateProgram(programEditor.row.id, values);
            } else {
              await createProgram(values);
            }
            notify('Program saved.');
            programs.refetch();
          }}
        />
      )}

      {classEditor && (
        <FormModal
          title={classEditor.row ? 'Edit class' : 'Add class'}
          fields={classFields}
          initialValues={classEditor.row ?? {}}
          onClose={() => setClassEditor(null)}
          onSubmit={async (values) => {
            if (classEditor.row) {
              await updateClass(classEditor.row.id, values);
            } else {
              await createClass(values);
            }
            notify('Class saved.');
            classes.refetch();
          }}
        />
      )}

      {assignment && (
        <AssignmentModal
          title={`Subjects for ${classLabel(assignment.row)}`}
          description="Select the subjects this class studies. Weekly workload is taken from each subject's L-T-P values."
          options={assignment.options}
          initialSelectedIds={assignment.selectedIds}
          onClose={() => setAssignment(null)}
          onSave={async (ids) => {
            await setClassSubjects(assignment.row.id, ids);
            notify('Subject mapping updated.');
          }}
        />
      )}
    </>
  );
}
