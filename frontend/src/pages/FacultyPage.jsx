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

export default function FacultyPage() {
  const { notify } = useNotification();
  const remove = useDelete();
  const faculty = useFetch(listFaculty);
  const departments = useFetch(listDepartments);

  const [editor, setEditor] = useState(null); // null = closed; { row: null (create) | facultyRow }
  const [assignment, setAssignment] = useState(null); // { row, options, selectedIds }

  const fields = [
    { name: 'employeeCode', label: 'Employee code', required: true, placeholder: 'FAC11' },
    { name: 'fullName', label: 'Full name', required: true, full: true },
    { name: 'email', label: 'Email', type: 'email' },
    { name: 'designation', label: 'Designation', placeholder: 'Assistant Professor' },
    {
      name: 'departmentId',
      label: 'Department',
      type: 'select',
      valueType: 'number',
      required: true,
      options: toOptions(departments.data ?? [], (d) => d.name),
    },
    { name: 'maxWeeklyPeriods', label: 'Max weekly periods', type: 'number', min: 1, max: 40, required: true, default: 18 },
    { name: 'active', label: 'Active (available for scheduling)', type: 'checkbox', default: true, full: true },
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
    { key: 'employeeCode', header: 'Code' },
    { key: 'fullName', header: 'Name' },
    { key: 'departmentName', header: 'Department' },
    { key: 'designation', header: 'Designation' },
    { key: 'maxWeeklyPeriods', header: 'Max periods' },
    {
      key: 'active',
      header: 'Status',
      searchable: false,
      render: (r) => <StatusBadge status={r.active ? 'ACTIVE' : 'INACTIVE'} label={r.active ? 'Active' : 'Inactive'} />,
    },
    {
      key: 'actions',
      header: 'Actions',
      searchable: false,
      render: (r) => (
        <div className="flex flex-wrap gap-1">
          <Button variant="ghost" onClick={() => setEditor({ row: r })}>
            Edit
          </Button>
          <Button variant="ghost" onClick={() => openSubjects(r)}>
            Subjects
          </Button>
          <Button
            variant="dangerGhost"
            onClick={() =>
              remove({
                message: `Delete ${r.fullName}?\nFaculty referenced by generated timetables cannot be deleted.`,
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

  return (
    <>
      <PageHeader
        title="Faculty Management"
        description="Maintain faculty records, subject eligibility and workload limits."
        actions={<Button onClick={() => setEditor({ row: null })}>Add faculty</Button>}
      />

      <Card>
        <DataTable
          columns={columns}
          rows={faculty.data ?? []}
          searchPlaceholder="Search by code, name or department..."
          emptyTitle="No faculty yet"
          emptyMessage="Add a faculty member to begin."
        />
      </Card>

      {editor && (
        <FormModal
          title={editor.row ? 'Edit faculty' : 'Add faculty'}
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
          description="Select every subject this faculty member is eligible to teach."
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
