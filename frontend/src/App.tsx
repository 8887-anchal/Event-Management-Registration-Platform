import React, { lazy, Suspense } from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { ToastProvider } from './context/ToastContext';
import { Navbar } from './components/common/Navbar';
import { PageLoader } from './components/common/UiStates';
import { HomePage } from './pages/HomePage';
import { LoginPage } from './pages/LoginPage';
import { SignupPage } from './pages/SignupPage';
import { PublicEventPage } from './pages/PublicEventPage';
import { TicketConfirmationPage } from './pages/TicketConfirmationPage';

// Organizer and admin screens load on demand, so public visitors download less.
const DashboardPage = lazy(() => import('./pages/DashboardPage').then((m) => ({ default: m.DashboardPage })));
const EventCreateWizard = lazy(() => import('./pages/EventCreateWizard').then((m) => ({ default: m.EventCreateWizard })));
const EventManagePage = lazy(() => import('./pages/EventManagePage').then((m) => ({ default: m.EventManagePage })));
const AdminPanelPage = lazy(() => import('./pages/AdminPanelPage').then((m) => ({ default: m.AdminPanelPage })));

const RequireOrg: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { organization, loading } = useAuth();
  if (loading) return <PageLoader />;
  if (!organization) return <Navigate to="/login" replace />;
  if (organization.role === 'PLATFORM_ADMIN') return <Navigate to="/admin" replace />;
  return <>{children}</>;
};

const RequireAdmin: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const { organization, loading } = useAuth();
  if (loading) return <PageLoader />;
  if (!organization || organization.role !== 'PLATFORM_ADMIN') return <Navigate to="/admin/login" replace />;
  return <>{children}</>;
};

export const App: React.FC = () => {
  return (
    <ToastProvider>
      <AuthProvider>
        <BrowserRouter>
          <div className="min-h-screen flex flex-col bg-slate-50">
            <Navbar />
            <main className="flex-1">
              <Suspense fallback={<PageLoader />}>
                <Routes>
                  <Route path="/" element={<HomePage />} />
                  <Route path="/login" element={<LoginPage />} />
                  <Route path="/signup" element={<SignupPage />} />
                  <Route path="/admin/login" element={<LoginPage isAdmin />} />

                  <Route path="/event/:slug" element={<PublicEventPage />} />
                  <Route path="/tickets/:registrationCode" element={<TicketConfirmationPage />} />

                  <Route
                    path="/dashboard"
                    element={
                      <RequireOrg>
                        <DashboardPage />
                      </RequireOrg>
                    }
                  />
                  <Route
                    path="/events/new"
                    element={
                      <RequireOrg>
                        <EventCreateWizard />
                      </RequireOrg>
                    }
                  />
                  <Route
                    path="/events/:eventId/manage"
                    element={
                      <RequireOrg>
                        <EventManagePage />
                      </RequireOrg>
                    }
                  />
                  <Route
                    path="/admin"
                    element={
                      <RequireAdmin>
                        <AdminPanelPage />
                      </RequireAdmin>
                    }
                  />
                  <Route path="*" element={<Navigate to="/" replace />} />
                </Routes>
              </Suspense>
            </main>
          </div>
        </BrowserRouter>
      </AuthProvider>
    </ToastProvider>
  );
};

export default App;
