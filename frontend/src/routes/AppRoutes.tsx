import { Navigate, Route, Routes } from 'react-router-dom';
import { AppShell } from '../layouts/AppShell';
import { AuthLayout } from '../layouts/AuthLayout';
import { AdminPage } from '../pages/AdminPage';
import { BusinessDetailPage } from '../pages/BusinessDetailPage';
import { DashboardPage } from '../pages/DashboardPage';
import { DealDetailPage } from '../pages/DealDetailPage';
import { DealsPage } from '../pages/DealsPage';
import { HomePage } from '../pages/HomePage';
import { ListingDetailPage } from '../pages/ListingDetailPage';
import { ListingFormPage } from '../pages/ListingFormPage';
import { LoginPage } from '../pages/LoginPage';
import { MarketplacePage } from '../pages/MarketplacePage';
import { MatchesPage } from '../pages/MatchesPage';
import { MyListingsPage } from '../pages/MyListingsPage';
import { MyRequirementsPage } from '../pages/MyRequirementsPage';
import { OfferHistoryPage } from '../pages/OfferHistoryPage';
import { OffersPage } from '../pages/OffersPage';
import { ProfilePage } from '../pages/ProfilePage';
import { RegisterPage } from '../pages/RegisterPage';
import { RequirementFormPage } from '../pages/RequirementFormPage';
import { AdminRoute } from './AdminRoute';
import { ProtectedRoute } from './ProtectedRoute';

export function AppRoutes() {
  return (
    <Routes>
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<LoginPage />} />
        <Route path="/register" element={<RegisterPage />} />
      </Route>

      <Route element={<ProtectedRoute />}>
        <Route element={<AppShell />}>
          <Route index element={<HomePage />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/marketplace" element={<MarketplacePage />} />
          <Route path="/listings" element={<MyListingsPage />} />
          <Route path="/listings/new" element={<ListingFormPage />} />
          <Route path="/listings/:id" element={<ListingDetailPage />} />
          <Route path="/listings/:id/edit" element={<ListingFormPage />} />
          <Route path="/businesses/:id" element={<BusinessDetailPage />} />
          <Route path="/requirements" element={<MyRequirementsPage />} />
          <Route path="/requirements/new" element={<RequirementFormPage />} />
          <Route path="/requirements/:id/edit" element={<RequirementFormPage />} />
          <Route path="/matches" element={<MatchesPage />} />
          <Route path="/offers" element={<OffersPage />} />
          <Route path="/offers/:id" element={<OfferHistoryPage />} />
          <Route path="/deals" element={<DealsPage />} />
          <Route path="/deals/:id" element={<DealDetailPage />} />
          <Route path="/profile" element={<ProfilePage />} />
          <Route element={<AdminRoute />}>
            <Route path="/admin" element={<AdminPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
