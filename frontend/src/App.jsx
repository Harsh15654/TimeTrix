import { Navigate, Route, Routes } from 'react-router-dom';
import MainLayout from './layouts/MainLayout.jsx';
import DashboardPage from './pages/DashboardPage.jsx';
import FacultyPage from './pages/FacultyPage.jsx';
import ProgramsClassesPage from './pages/ProgramsClassesPage.jsx';
import SubjectsPage from './pages/SubjectsPage.jsx';
import ClassroomsPage from './pages/ClassroomsPage.jsx';
import TimeSlotsPage from './pages/TimeSlotsPage.jsx';
import AvailabilityPage from './pages/AvailabilityPage.jsx';
import GenerateTimetablePage from './pages/GenerateTimetablePage.jsx';
import ViewTimetablePage from './pages/ViewTimetablePage.jsx';
import ConflictReportPage from './pages/ConflictReportPage.jsx';
import TeachingAssignmentsPage from './pages/TeachingAssignmentsPage.jsx';
// ...


export default function App() {
  return (
    <Routes>
      <Route element={<MainLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="faculty" element={<FacultyPage />} />
        <Route path="programs-classes" element={<ProgramsClassesPage />} />
        <Route path="subjects" element={<SubjectsPage />} />
        <Route path="classrooms" element={<ClassroomsPage />} />
        <Route path="time-slots" element={<TimeSlotsPage />} />
        <Route path="availability" element={<AvailabilityPage />} />
        <Route path="teaching-assignments" element={<TeachingAssignmentsPage />} />
        <Route path="generate" element={<GenerateTimetablePage />} />
        <Route path="timetable" element={<ViewTimetablePage />} />
        <Route path="conflicts" element={<ConflictReportPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
        
      </Route>
    </Routes>
  );
}
