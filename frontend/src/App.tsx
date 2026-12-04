import { lazy, Suspense } from 'react';
import { BrowserRouter, Route, Routes } from 'react-router';
import { Layout } from './components/Layout';
import { RequireAuth } from './components/RequireAuth';
import { Spinner } from './components/ui';
import Home from './pages/Home';
import { LoginPage, RegisterPage } from './pages/AuthPages';
import NotFound from './pages/NotFound';

// Signed-in areas (and the charting library) load on demand to keep the landing page light.
const Dashboard = lazy(() => import('./pages/Dashboard'));
const LinkAnalytics = lazy(() => import('./pages/LinkAnalytics'));
const Settings = lazy(() => import('./pages/Settings'));
const Unlock = lazy(() => import('./pages/Unlock'));
const ForgotPasswordPage = lazy(() => import('./pages/AccountRecovery').then((m) => ({ default: m.ForgotPasswordPage })));
const ResetPasswordPage = lazy(() => import('./pages/AccountRecovery').then((m) => ({ default: m.ResetPasswordPage })));
const VerifyEmailPage = lazy(() => import('./pages/AccountRecovery').then((m) => ({ default: m.VerifyEmailPage })));
const About = lazy(() => import('./pages/legal').then((m) => ({ default: m.About })));
const Privacy = lazy(() => import('./pages/legal').then((m) => ({ default: m.Privacy })));
const Terms = lazy(() => import('./pages/legal').then((m) => ({ default: m.Terms })));

function PageFallback() {
  return (
    <div className="flex min-h-[50vh] items-center justify-center">
      <Spinner />
    </div>
  );
}

export function AppRoutes() {
  return (
    <Suspense fallback={<PageFallback />}>
      <Routes>
        <Route element={<Layout />}>
          <Route index element={<Home />} />
          <Route path="login" element={<LoginPage />} />
          <Route path="register" element={<RegisterPage />} />
          <Route path="about" element={<About />} />
          <Route path="privacy" element={<Privacy />} />
          <Route path="terms" element={<Terms />} />
          <Route path="unlock/:code" element={<Unlock />} />
          <Route path="forgot-password" element={<ForgotPasswordPage />} />
          <Route path="reset-password" element={<ResetPasswordPage />} />
          <Route path="verify-email" element={<VerifyEmailPage />} />
          <Route path="dashboard" element={<RequireAuth><Dashboard /></RequireAuth>} />
          <Route path="links/:id" element={<RequireAuth><LinkAnalytics /></RequireAuth>} />
          <Route path="settings" element={<RequireAuth><Settings /></RequireAuth>} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </Suspense>
  );
}

export default function App() {
  return (
    <BrowserRouter>
      <AppRoutes />
    </BrowserRouter>
  );
}
