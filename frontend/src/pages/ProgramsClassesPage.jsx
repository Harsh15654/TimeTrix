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
import { createProgram, deleteProgram, listDepartments, listPrograms, updateProgram } from '../services/programService.js';
import { listSubjects } from '../services/subjectService.js';
import { classLabel, toOptions } from '../utils/format.js';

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
    { name: 'durationSemesters', label: 'Duration (semesters)', type: 'number', min: 1, max: 12, required: true, default: 4 },
  ];

  const classFields = [
    {
      name: 'programId',
      label: 'Program',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(programs.data ?? [], (p) => p.name),
    },
    { name: 'semester', label: 'Semester', type: 'number', min: 1, max: 12, required: true },
    { name: 'section', label: 'Section (optional)', placeholder: 'A', hint: 'Leave empty when the class has no section.' },
    { name: 'studentStrength', label: 'Student strength', type: 'number', min: 1, required: true, default: 60 },
    { name: 'batchCount', label: 'Number of batches', type: 'number', min: 1, max: 6, required: true, default: 3 },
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
      const [subjects, assigned] = await Promise.all([listSubjects(), getClassSubjects(row.id)]);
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
    { key: 'code', header: 'Code' },
    { key: 'name', header: 'Name' },
    { key: 'departmentName', header: 'Department' },
    { key: 'durationSemesters', header: 'Semesters' },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex gap-1">
          <Button variant="ghost" onClick={() => setProgramEditor({ row: r })}>
            Edit
          </Button>
          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete program ${r.name}? Programs with classes cannot be deleted.`,
                action: () => deleteProgram(r.id),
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
      accessor: (r) => classLabel(r),
      render: (r) => <span className="font-medium text-slate-800">{classLabel(r)}</span>,
    },
    { key: 'programName', header: 'Program' },
    { key: 'studentStrength', header: 'Strength' },
    { key: 'batchCount', header: 'Batches' },
    { key: 'homeClassroomCode', header: 'Home room' },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex flex-wrap gap-1">
          <Button variant="ghost" onClick={() => setClassEditor({ row: r })}>
            Edit
          </Button>
          <Button variant="ghost" onClick={() => openClassSubjects(r)}>
            Subjects
          </Button>
          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete class ${classLabel(r)}?`,
                action: () => deleteClass(r.id),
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
  if (programs.error && !programs.data) return <ErrorState message={programs.error} onRetry={programs.refetch} />;

  return (
    <>
      <PageHeader
        title="Programs and Classes"
        description="A class is identified by its program, semester and optional section."
      />

      <Card
        title="Academic programs"
        actions={<Button onClick={() => setProgramEditor({ row: null })}>Add program</Button>}
      >
        <DataTable
          columns={programColumns}
          rows={programs.data ?? []}
          showSearch={false}
          emptyTitle="No programs yet"
          emptyMessage="Add a program before creating classes."
        />
      </Card>

      <Card
        title="Classes"
        actions={
          <>
            <select
              className={`${inputClass} w-56`}
              value={programFilter}
              onChange={(event) => setProgramFilter(event.target.value)}
            >
              <option value="">All programs</option>
              {(programs.data ?? []).map((p) => (
                <option key={p.id} value={p.id}>
                  {p.name}
                </option>
              ))}
            </select>
            <Button onClick={() => setClassEditor({ row: null })}>Add class</Button>
          </>
        }
      >
        <DataTable
          columns={classColumns}
          rows={classes.data ?? []}
          searchPlaceholder="Search classes..."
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
            if (programEditor.row) await updateProgram(programEditor.row.id, values);
            else await createProgram(values);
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
            if (classEditor.row) await updateClass(classEditor.row.id, values);
            else await createClass(values);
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
