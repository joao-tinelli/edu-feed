import { Navigate, Route, Routes } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { AdminInvitesPage } from '../pages/AdminInvitesPage';
import { AdminVlmCallsPage } from '../pages/AdminVlmCallsPage';
import { AssessmentEditorPage } from '../pages/AssessmentEditorPage';
import { AssessmentSheetsPage } from '../pages/AssessmentSheetsPage';
import { ClassroomAssessmentsPage } from '../pages/ClassroomAssessmentsPage';
import { ClassroomDetailPage } from '../pages/ClassroomDetailPage';
import { ForbiddenPage } from '../pages/ForbiddenPage';
import { HomePage } from '../pages/HomePage';
import { LoginPage } from '../pages/LoginPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { RegisterPage } from '../pages/RegisterPage';
import { SheetReviewPage } from '../pages/SheetReviewPage';
import { StudentHomePage } from '../pages/StudentHomePage';
import { TeacherClassroomsPage } from '../pages/TeacherClassroomsPage';
import { ProtectedRoute } from './ProtectedRoute';

export function AppRoutes() {
  return (
    <AppShell>
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
        <Route path="/cadastro" element={<RegisterPage />} />
        <Route path="/acesso-negado" element={<ForbiddenPage />} />
        <Route
          path="/admin/convites"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <AdminInvitesPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/admin/chamadas-vlm"
          element={
            <ProtectedRoute allowedRoles={['ADMIN']}>
              <AdminVlmCallsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <Navigate to="/professor/turmas" replace />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/turmas"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <TeacherClassroomsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/turmas/:classroomId"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <ClassroomDetailPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/turmas/:classroomId/avaliacoes"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <ClassroomAssessmentsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/avaliacoes/:assessmentId"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <AssessmentEditorPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/avaliacoes/:assessmentId/folhas"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <AssessmentSheetsPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/professor/folhas/:sheetId/revisao"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <SheetReviewPage />
            </ProtectedRoute>
          }
        />
        <Route
          path="/aluno"
          element={
            <ProtectedRoute allowedRoles={['STUDENT']}>
              <StudentHomePage />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<NotFoundPage />} />
      </Routes>
    </AppShell>
  );
}
