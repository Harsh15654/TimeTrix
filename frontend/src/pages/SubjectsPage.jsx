import { useState } from 'react';
import Button from '../components/Button.jsx';
import Card from '../components/Card.jsx';
import DataTable from '../components/DataTable.jsx';
import FormModal from '../components/FormModal.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { ErrorState, Spinner } from '../components/StateViews.jsx';
import useDelete from '../hooks/useDelete.js';
import useFetch from '../hooks/useFetch.js';
import useNotification from '../hooks/useNotification.js';
import { createSubject, deleteSubject, listSubjects, updateSubject } from '../services/subjectService.js';
import { listDepartments } from '../services/programService.js';
import { SUBJECT_TYPE_OPTIONS, formatEnum, toOptions } from '../utils/format.js';

export default function SubjectsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const subjects = useFetch(listSubjects);
  const departments = useFetch(listDepartments);
  const [editor, setEditor] = useState(null);

  const fields = [
    { name: 'code', label: 'Subject code', required: true, placeholder: 'SUB113' },
    { name: 'name', label: 'Subject name', required: true },
    {
      name: 'departmentId',
      label: 'Department',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(departments.data ?? [], (d) => d.name),
    },
    {
      name: 'lectureHours',
      label: 'Lecture hours (L)',
      type: 'number',
      min: 0,
      max: 10,
      required: true,
      default: 3,
      disabledWhen: (values) => values.subjectType === 'PRACTICAL',
    },
    {
      name: 'tutorialHours',
      label: 'Tutorial hours (T)',
      type: 'number',
      min: 0,
      max: 10,
      required: true,
      default: 1,
      disabledWhen: (values) => values.subjectType === 'PRACTICAL',
    },
    {
      name: 'practicalHours',
      label: 'Practical hours (P)',
      type: 'number',
      min: 0,
      max: 10,
      step: 2,
      required: true,
      default: 0,
      disabledWhen: (values) => values.subjectType === 'THEORY',
      onValueChange: (value, previous) => ({
        ...(previous.subjectType === 'MIXED'
          ? { requiresLab: Number(value) > 0 }
          : {}),
      }),
      hint: 'Must be even. Each practical block is 2 consecutive periods.',
    },
    {
      name: 'subjectType',
      label: 'Subject type',
      type: 'select',
      options: SUBJECT_TYPE_OPTIONS,
      required: true,
      default: 'THEORY',
      onValueChange: (value, previous) => {
        const currentPracticalHours = Number(previous.practicalHours) || 0;
        const currentLectureHours = Number(previous.lectureHours) || 0;
        const currentTutorialHours = Number(previous.tutorialHours) || 0;

        if (value === 'THEORY') {
          return {
            practicalHours: 0,
            requiresLab: false,
          };
        }

        if (value === 'PRACTICAL') {
          return {
            lectureHours: 0,
            tutorialHours: 0,
            practicalHours: currentPracticalHours > 0 ? currentPracticalHours : 2,
            requiresLab: true,
          };
        }

        // MIXED: restore sensible L/T defaults if switching from PRACTICAL,
        // and ensure the practical component starts with one valid 2-period block.
        return {
          lectureHours: currentLectureHours > 0 ? currentLectureHours : 3,
          tutorialHours: currentTutorialHours > 0 ? currentTutorialHours : 1,
          practicalHours: currentPracticalHours > 0 ? currentPracticalHours : 2,
          requiresLab: true,
        };
      },
    },
    {
      name: 'requiresLab',
      label: 'Requires laboratory',
      type: 'checkbox',
      default: false,
      disabledWhen: (values) =>
        values.subjectType === 'THEORY' || values.subjectType === 'PRACTICAL',
    },
    { name: 'schedulable', label: 'Include in timetable generation', type: 'checkbox', default: true },
  ];

  const columns = [
    { key: 'code', header: 'Code' },
    { key: 'name', header: 'Name' },
    { key: 'lectureHours', header: 'L' },
    { key: 'tutorialHours', header: 'T' },
    { key: 'practicalHours', header: 'P' },
    {
      key: 'weekly',
      header: 'Weekly periods',
      accessor: (r) => r.lectureHours + r.tutorialHours + r.practicalHours,
      searchable: false,
    },
    { key: 'subjectType', header: 'Type', render: (r) => formatEnum(r.subjectType) },
    { key: 'requiresLab', header: 'Lab', searchable: false, render: (r) => (r.requiresLab ? 'Yes' : 'No') },
    {
      key: 'schedulable',
      header: 'Scheduled',
      searchable: false,
      render: (r) => (
        <StatusBadge status={r.schedulable ? 'ACTIVE' : 'INACTIVE'} label={r.schedulable ? 'Yes' : 'No'} />
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex gap-1">
          <Button variant="ghost" onClick={() => setEditor({ row: r })}>
            Edit
          </Button>
          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete subject ${r.code}? Subjects used by classes or timetables cannot be deleted.`,
                action: () => deleteSubject(r.id),
                onDone: subjects.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  if (subjects.loading && !subjects.data) return <Spinner />;
  if (subjects.error && !subjects.data) return <ErrorState message={subjects.error} onRetry={subjects.refetch} />;

  return (
    <>
      <PageHeader
        title="Subject Management"
        description="Weekly workload is L + T + P periods. Practical hours are expanded into 2-period blocks."
        actions={<Button onClick={() => setEditor({ row: null })}>Add subject</Button>}
      />

      <Card>
        <DataTable
          columns={columns}
          rows={subjects.data ?? []}
          searchPlaceholder="Search by code or name..."
          emptyTitle="No subjects yet"
          emptyMessage="Add a subject to begin."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit subject' : 'Add subject'}
          fields={fields}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) await updateSubject(editor.row.id, values);
            else await createSubject(values);
            notify('Subject saved.');
            subjects.refetch();
          }}
        />
      )}
    </>
  );
}
