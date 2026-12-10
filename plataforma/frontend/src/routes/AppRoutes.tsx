import { Route, Routes } from 'react-router-dom';
import { AppShell } from '../components/AppShell';
import { AdminInvitesPage } from '../pages/AdminInvitesPage';
import { ForbiddenPage } from '../pages/ForbiddenPage';
import { HomePage } from '../pages/HomePage';
import { LoginPage } from '../pages/LoginPage';
import { NotFoundPage } from '../pages/NotFoundPage';
import { RegisterPage } from '../pages/RegisterPage';
import { StudentHomePage } from '../pages/StudentHomePage';
import { TeacherHomePage } from '../pages/TeacherHomePage';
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
          path="/professor"
          element={
            <ProtectedRoute allowedRoles={['TEACHER']}>
              <TeacherHomePage />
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
