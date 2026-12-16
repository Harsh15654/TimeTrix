import { useState } from 'react';
import AssignmentModal from '../components/AssignmentModal.jsx';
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
import { getErrorMessage } from '../services/api.js';
import {
  createFaculty,
  deleteFaculty,
  getFacultySubjects,
  listFaculty,
  setFacultySubjects,
  updateFaculty,
} from '../services/facultyService.js';
import { listDepartments } from '../services/programService.js';
import { listSubjects } from '../services/subjectService.js';
import { toOptions } from '../utils/format.js';

function FacultyCode({ children }) {
  return <span className="tt-faculty-code">{children || '—'}</span>;
}

export default function FacultyPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const faculty = useFetch(listFaculty);
  const departments = useFetch(listDepartments);

  const [editor, setEditor] = useState(null);
  const [assignment, setAssignment] = useState(null);

  const fields = [
    { name: 'employeeCode', label: 'Employee code', required: true, placeholder: 'FAC11', hint: 'Use a unique code to identify this faculty member.' },
    { name: 'fullName', label: 'Full name', required: true, full: true, placeholder: 'Enter faculty member name' },
    { name: 'email', label: 'Email address', type: 'email', placeholder: 'name@institution.edu' },
    { name: 'designation', label: 'Designation', placeholder: 'Assistant Professor' },
    {
      name: 'departmentId',
      label: 'Department',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(departments.data ?? [], (d) => d.name),
    },
    { name: 'maxWeeklyPeriods', label: 'Maximum weekly periods', type: 'number', min: 1, max: 40, required: true, default: 18, hint: 'Maximum teaching periods assigned in one week.' },
    { name: 'active', label: 'Available for scheduling', type: 'checkbox', default: true, full: true },
  ];

  const openSubjects = async (row) => {
    try {
      const [subjects, assigned] = await Promise.all([listSubjects(), getFacultySubjects(row.id)]);
      setAssignment({
        row,
        options: subjects.map((s) => ({ id: s.id, label: s.code, sub: s.name })),
        selectedIds: assigned.map((s) => s.id),
      });
    } catch (err) {
      notify(getErrorMessage(err), 'error');
    }
  };

  const columns = [
    {
      key: 'employeeCode',
      header: 'Faculty ID',
      render: (r) => <FacultyCode>{r.employeeCode}</FacultyCode>,
    },
    {
      key: 'fullName',
      header: 'Faculty member',
      render: (r) => (
        <div className="min-w-[150px]">
          <p className="font-semibold text-[#20384D]">{r.fullName || '—'}</p>
          {r.email && <p className="mt-0.5 text-[13px] text-[#87948F]">{r.email}</p>}
        </div>
      ),
    },
    { key: 'departmentName', header: 'Department' },
    { key: 'designation', header: 'Designation' },
    {
      key: 'maxWeeklyPeriods',
      header: 'Weekly limit',
      render: (r) => <span className="font-medium tabular-nums text-[#40566B]">{r.maxWeeklyPeriods ?? '—'} <span className="text-[11px] font-normal text-[#89958F]">periods</span></span>,
    },
    {
      key: 'active',
      header: 'Availability',
      searchable: false,
      render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} label={r.active ? 'Active' : 'Inactive'} />,
    },
    {
      key: 'actions',
      header: 'Manage',
      searchable: false,
      render: (r) => (
        <div className="flex min-w-[190px] items-center gap-1.5">
          <Button className="tt-table-action" variant="ghost" title={`Edit ${r.fullName}`} onClick={() => setEditor({ row: r })}>Edit</Button>
          <Button className="tt-table-action" variant="ghost" title={`Manage eligible subjects for ${r.fullName}`} onClick={() => openSubjects(r)}>Subjects</Button>
          <Button
            className="tt-table-action tt-table-action-danger"
            variant="dangerGhost"
            title={`Delete ${r.fullName}`}
            onClick={() =>
              remove({
                message: `Delete ${r.fullName}?\\nFaculty referenced by generated timetables cannot be deleted.`,
                action: () => deleteFaculty(r.id),
                onDone: faculty.refetch,
              })
            }
          >
            Delete
          </Button>
        </div>
      ),
    },
  ];

  if (faculty.loading && !faculty.data) return <Spinner />;
  if (faculty.error && !faculty.data) return <ErrorState message={faculty.error} onRetry={faculty.refetch} />;

  const facultyRows = faculty.data ?? [];
  const activeCount = facultyRows.filter((member) => member.active).length;

  return (
    <>
      <PageHeader
        title="Faculty Management"
        description="Maintain faculty profiles, teaching eligibility and weekly workload limits."
        actions={<Button onClick={() => setEditor({ row: null })}><span aria-hidden="true" className="text-base leading-none">＋</span> Add faculty member</Button>}
      />

      <div className="tt-faculty-summary" aria-label="Faculty summary">
        <div className="tt-faculty-summary-item">
          <span className="tt-faculty-summary-icon" aria-hidden="true">◎</span>
          <div><p className="tt-faculty-summary-label">Total faculty</p><p className="tt-faculty-summary-value">{facultyRows.length}</p></div>
        </div>
        <span className="tt-faculty-summary-divider" />
        <div className="tt-faculty-summary-item">
          <span className="tt-faculty-summary-icon tt-faculty-summary-icon-active" aria-hidden="true">✓</span>
          <div><p className="tt-faculty-summary-label">Available for scheduling</p><p className="tt-faculty-summary-value">{activeCount}</p></div>
        </div>
        <div className="tt-faculty-summary-note">Faculty directory <span>·</span> Academic records</div>
      </div>

      <Card className="tt-faculty-card">
        <div className="tt-faculty-card-heading">
          <div>
            <p className="tt-faculty-eyebrow">Directory</p>
            <h2>Faculty records</h2>
            <p>View and manage faculty details and subject eligibility.</p>
          </div>
          <span className="tt-faculty-count">{facultyRows.length} {facultyRows.length === 1 ? 'member' : 'members'}</span>
        </div>
        <DataTable
          columns={columns}
          rows={facultyRows}
          searchPlaceholder="Search by faculty ID, name or department"
          emptyTitle="No faculty records found"
          emptyMessage="Add a faculty member to start building your academic directory."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit faculty profile' : 'Add faculty member'}
          fields={fields}
          initialValues={editor.row ?? {}}
          onClose={() => setEditor(null)}
          onSubmit={async (values) => {
            if (editor.row) await updateFaculty(editor.row.id, values);
            else await createFaculty(values);
            notify(`Faculty ${editor.row ? 'updated' : 'created'} successfully.`);
            faculty.refetch();
          }}
        />
      )}

      {assignment && (
        <AssignmentModal
          title={`Eligible subjects: ${assignment.row.fullName}`}
          description="Select the subjects this faculty member is qualified to teach."
          options={assignment.options}
          initialSelectedIds={assignment.selectedIds}
          onClose={() => setAssignment(null)}
          onSave={async (ids) => {
            await setFacultySubjects(assignment.row.id, ids);
            notify('Eligible subjects updated.');
          }}
        />
      )}
    </>
  );
}
