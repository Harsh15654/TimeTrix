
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

function SummaryItem({ label, value, note, accent = 'teal' }) {
  return (
    <div className="tt-subject-summary-item">
      <div className={`tt-subject-summary-icon tt-subject-accent-${accent}`}>
        <span />
      </div>
      <div className="min-w-0">
        <p className="tt-subject-summary-label">{label}</p>
        <p className="tt-subject-summary-value">{value}</p>
        <p className="tt-subject-summary-note">{note}</p>
      </div>
    </div>
  );
}

function WorkloadCell({ row }) {
  const total =
    (Number(row.lectureHours) || 0) +
    (Number(row.tutorialHours) || 0) +
    (Number(row.practicalHours) || 0);

  return (
    <div className="tt-subject-workload">
      <strong>{total}</strong>
      <span>periods / week</span>
    </div>
  );
}

export default function SubjectsPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const subjects = useFetch(listSubjects);
  const departments = useFetch(listDepartments);
  const [editor, setEditor] = useState(null);

  const rows = subjects.data ?? [];

  const theoryCount = rows.filter((s) => s.subjectType === 'THEORY').length;
  const practicalCount = rows.filter((s) => s.subjectType === 'PRACTICAL').length;
  const mixedCount = rows.filter((s) => s.subjectType === 'MIXED').length;
  const schedulableCount = rows.filter((s) => s.schedulable).length;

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
    {
      name: 'schedulable',
      label: 'Include in timetable generation',
      type: 'checkbox',
      default: true,
    },
  ];

  const columns = [
    {
      key: 'code',
      header: 'Subject',
      render: (r) => (
        <div className="tt-subject-identity">
          <span className="tt-subject-code">{r.code}</span>
          <span className="tt-subject-name">{r.name}</span>
        </div>
      ),
    },
    {
      key: 'lectureHours',
      header: 'L',
      render: (r) => <span className="tt-subject-hour">{r.lectureHours}</span>,
    },
    {
      key: 'tutorialHours',
      header: 'T',
      render: (r) => <span className="tt-subject-hour">{r.tutorialHours}</span>,
    },
    {
      key: 'practicalHours',
      header: 'P',
      render: (r) => <span className="tt-subject-hour">{r.practicalHours}</span>,
    },
    {
      key: 'weekly',
      header: 'Weekly workload',
      accessor: (r) => r.lectureHours + r.tutorialHours + r.practicalHours,
      searchable: false,
      render: (r) => <WorkloadCell row={r} />,
    },
    {
      key: 'subjectType',
      header: 'Subject type',
      render: (r) => (
        <span className={`tt-subject-type tt-subject-type-${String(r.subjectType).toLowerCase()}`}>
          {formatEnum(r.subjectType)}
        </span>
      ),
    },
    {
      key: 'requiresLab',
      header: 'Lab',
      searchable: false,
      render: (r) => (
        <span className={`tt-subject-lab ${r.requiresLab ? 'is-required' : ''}`}>
          <span />
          {r.requiresLab ? 'Required' : 'Not required'}
        </span>
      ),
    },
    {
      key: 'schedulable',
      header: 'Generation',
      searchable: false,
      render: (r) => (
        <StatusBadge
          status={r.schedulable ? 'ACTIVE' : 'INACTIVE'}
          label={r.schedulable ? 'Included' : 'Excluded'}
        />
      ),
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="tt-subject-actions">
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
  if (subjects.error && !subjects.data) {
    return <ErrorState message={subjects.error} onRetry={subjects.refetch} />;
  }

  return (
    <>
      <PageHeader
        title="Subject Management"
        description="Organise academic subjects, define weekly L–T–P workload and configure practical requirements for timetable generation."
        actions={
          <Button onClick={() => setEditor({ row: null })}>
            + Add subject
          </Button>
        }
      />

      <section className="tt-subject-summary">
        <SummaryItem
          label="Total subjects"
          value={rows.length}
          note="Registered subjects"
          accent="teal"
        />
        <SummaryItem
          label="Theory"
          value={theoryCount}
          note="Lecture-based"
          accent="blue"
        />
        <SummaryItem
          label="Practical"
          value={practicalCount + mixedCount}
          note={`${practicalCount} practical · ${mixedCount} mixed`}
          accent="amber"
        />
        <SummaryItem
          label="In generation"
          value={schedulableCount}
          note="Available for scheduling"
          accent="green"
        />
      </section>

      <Card
        className="tt-subject-card"
        title="Academic subjects"
        actions={
          <span className="tt-subject-record-count">
            {rows.length} {rows.length === 1 ? 'subject' : 'subjects'}
          </span>
        }
      >
        <div className="tt-subject-section-intro">
          <div>
            <h3>Subject directory</h3>
            <p>Manage subject codes, workload distribution and scheduling eligibility.</p>
          </div>
          <div className="tt-subject-legend">
            <span><i className="tt-legend-theory" /> Theory</span>
            <span><i className="tt-legend-practical" /> Practical</span>
            <span><i className="tt-legend-mixed" /> Mixed</span>
          </div>
        </div>

        <DataTable
          columns={columns}
          rows={rows}
          searchPlaceholder="Search by subject code or name..."
          emptyTitle="No subjects yet"
          emptyMessage="Add your first subject to start building the academic subject directory."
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
