import { lazy, Suspense } from 'react';
import { Navigate, Route, Routes } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import {
  CaregiverOnlyRoute,
  PatientOnlyRoute,
  ProtectedRoute,
  PublicOnlyRoute,
} from '../components/RouteGuards';
import { AppLayout } from '../layouts/AppLayout';

const WelcomePage = lazy(() => import('../pages/WelcomePage').then((m) => ({ default: m.WelcomePage })));
const LoginPage = lazy(() => import('../pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const RegisterPage = lazy(() => import('../pages/RegisterPage').then((m) => ({ default: m.RegisterPage })));
const ForgotPasswordPage = lazy(() => import('../pages/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })));
const DesignSystemPage = lazy(() => import('../pages/DesignSystemPage').then((m) => ({ default: m.DesignSystemPage })));

const PatientDashboardPage = lazy(() => import('../pages/PatientDashboardPage').then((m) => ({ default: m.PatientDashboardPage })));
const SchedulePage = lazy(() => import('../pages/SchedulePage').then((m) => ({ default: m.SchedulePage })));
const RemindersPage = lazy(() => import('../pages/RemindersPage').then((m) => ({ default: m.RemindersPage })));
const DailyCheckInPage = lazy(() => import('../pages/DailyCheckInPage').then((m) => ({ default: m.DailyCheckInPage })));
const CompanionPage = lazy(() => import('../pages/CompanionPage').then((m) => ({ default: m.CompanionPage })));
const MemoriesPage = lazy(() => import('../pages/MemoriesPage').then((m) => ({ default: m.MemoriesPage })));
const AlbumPage = lazy(() => import('../pages/AlbumPage').then((m) => ({ default: m.AlbumPage })));
const VoiceMemoriesPage = lazy(() => import('../pages/VoiceMemoriesPage').then((m) => ({ default: m.VoiceMemoriesPage })));
const MemoryDetailsPage = lazy(() => import('../pages/MemoryDetailsPage').then((m) => ({ default: m.MemoryDetailsPage })));
const ImportantPeoplePage = lazy(() => import('../pages/ImportantPeoplePage').then((m) => ({ default: m.ImportantPeoplePage })));
const SafePlacesPage = lazy(() => import('../pages/SafePlacesPage').then((m) => ({ default: m.SafePlacesPage })));
const PreferencesPage = lazy(() => import('../pages/PreferencesPage').then((m) => ({ default: m.PreferencesPage })));
const HelpfulInfoPage = lazy(() => import('../pages/HelpfulInfoPage').then((m) => ({ default: m.HelpfulInfoPage })));
const GamesPage = lazy(() => import('../pages/GamesPage').then((m) => ({ default: m.GamesPage })));
const ProgressPage = lazy(() => import('../pages/ProgressPage').then((m) => ({ default: m.ProgressPage })));
const FamilyPage = lazy(() => import('../pages/FamilyPage').then((m) => ({ default: m.FamilyPage })));
const SupportPage = lazy(() => import('../pages/SupportPage').then((m) => ({ default: m.SupportPage })));

const CaregiverDashboardPage = lazy(() => import('../pages/CaregiverDashboardPage').then((m) => ({ default: m.CaregiverDashboardPage })));
const MedicationsPage = lazy(() => import('../pages/MedicationsPage').then((m) => ({ default: m.MedicationsPage })));
const AppointmentsPage = lazy(() => import('../pages/AppointmentsPage').then((m) => ({ default: m.AppointmentsPage })));

const NotificationsPage = lazy(() => import('../pages/NotificationsPage').then((m) => ({ default: m.NotificationsPage })));
const ProfilePage = lazy(() => import('../pages/ProfilePage').then((m) => ({ default: m.ProfilePage })));
const SettingsPage = lazy(() => import('../pages/SettingsPage').then((m) => ({ default: m.SettingsPage })));
const PrivacyPage = lazy(() => import('../pages/PrivacyPage').then((m) => ({ default: m.PrivacyPage })));
const AboutPage = lazy(() => import('../pages/AboutPage').then((m) => ({ default: m.AboutPage })));

function PageLoader() {
  return (
    <div className="min-h-[45vh] flex flex-col items-center justify-center gap-2.5 text-[#B6C5E0]">
      <Loader2 className="h-7 w-7 animate-spin text-[#38BFFF]" />
      <span className="text-xs font-semibold">Loading view...</span>
    </div>
  );
}

export function AppRoutes() {
  return (
    <Suspense fallback={<PageLoader />}>
      <Routes>
        <Route path="/design-system" element={<DesignSystemPage />} />

        <Route element={<PublicOnlyRoute />}>
          <Route path="/" element={<WelcomePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/register" element={<RegisterPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
        </Route>

        <Route element={<ProtectedRoute />}>
          <Route element={<AppLayout />}>
            <Route element={<PatientOnlyRoute />}>
              <Route path="/home" element={<PatientDashboardPage />} />
              <Route path="/daily-check-in" element={<DailyCheckInPage />} />
              <Route path="/companion" element={<CompanionPage />} />
              <Route path="/companion/history" element={<CompanionPage historyMode />} />
              <Route path="/games" element={<GamesPage />} />
              <Route path="/games/play" element={<GamesPage />} />
            </Route>

            <Route element={<CaregiverOnlyRoute />}>
              <Route path="/caregiver/dashboard" element={<CaregiverDashboardPage />} />
              <Route path="/caregiver/medications" element={<MedicationsPage />} />
              <Route path="/caregiver/appointments" element={<AppointmentsPage />} />
              <Route path="/caregiver/family-updates" element={<FamilyPage />} />
            </Route>

            {/* Shared Patient + Caregiver Care Routes (matching Android CaregiverScreen) */}
            <Route path="/schedule" element={<SchedulePage />} />
            <Route path="/reminders" element={<RemindersPage />} />
            <Route path="/memories" element={<MemoriesPage />} />
            <Route path="/memories/album" element={<AlbumPage />} />
            <Route path="/memories/voice" element={<VoiceMemoriesPage />} />
            <Route path="/memories/add" element={<MemoriesPage openAddInitially />} />
            <Route path="/memories/:id" element={<MemoryDetailsPage />} />
            <Route path="/people" element={<ImportantPeoplePage />} />
            <Route path="/places" element={<SafePlacesPage />} />
            <Route path="/preferences" element={<PreferencesPage />} />
            <Route path="/helpful-info" element={<HelpfulInfoPage />} />
            <Route path="/progress" element={<ProgressPage />} />
            <Route path="/family" element={<FamilyPage />} />
            <Route path="/family/updates" element={<FamilyPage updatesOnly />} />
            <Route path="/support" element={<SupportPage />} />

            <Route path="/notifications" element={<NotificationsPage />} />
            <Route path="/profile" element={<ProfilePage />} />
            <Route path="/settings" element={<SettingsPage />} />
            <Route path="/privacy" element={<PrivacyPage />} />
            <Route path="/about" element={<AboutPage />} />
          </Route>
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Suspense>
  );
}
