import React, { useEffect, Suspense, lazy } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { Toaster } from 'react-hot-toast';
import './i18n';
import { useAuthStore } from './store/authStore';
import Navbar from './components/layout/Navbar';
import './styles/global.css';

const HomePage           = lazy(() => import('./pages/HomePage'));
const LoginPage          = lazy(() => import('./pages/LoginPage'));
const PropertyDetailPage = lazy(() => import('./pages/PropertyDetailPage'));
const PurchaseJourneyPage = lazy(() => import('./pages/PurchaseJourneyPage'));
const SearchPage         = lazy(() => import('./pages/SearchPage'));
const AgentDashboard     = lazy(() => import('./pages/AgentDashboard'));
const AddPropertyPage    = lazy(() => import('./pages/AddPropertyPage'));
const WishlistPage       = lazy(() => import('./pages/WishlistPage'));

const queryClient = new QueryClient({
  defaultOptions: { queries: { staleTime: 60_000, retry: 2 } },
});

function PrivateRoute({ children, roles }) {
  const { isAuthenticated, user } = useAuthStore();
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (roles && !roles.includes(user?.role)) return <Navigate to="/" replace />;
  return children;
}

function PageLoader() {
  return <div className="page-loader"><div className="spinner" /></div>;
}

export default function App() {
  const { isAuthenticated, fetchMe } = useAuthStore();

  useEffect(() => {
    if (isAuthenticated) fetchMe();
  }, []);

  return (
    <QueryClientProvider client={queryClient}>
      <BrowserRouter>
        <Navbar />
        <main className="main-content">
          <Suspense fallback={<PageLoader />}>
            <Routes>
              <Route path="/"                  element={<HomePage />} />
              <Route path="/login"             element={<LoginPage />} />
              <Route path="/property/:id"      element={<PropertyDetailPage />} />
              <Route path="/property/:id/purchase-journey" element={<PrivateRoute><PurchaseJourneyPage /></PrivateRoute>} />
              <Route path="/search"            element={<SearchPage />} />
              <Route path="/wishlist"          element={<PrivateRoute><WishlistPage /></PrivateRoute>} />
              <Route path="/agent/dashboard"   element={<PrivateRoute roles={['AGENT','SELLER','ADMIN']}><AgentDashboard /></PrivateRoute>} />
              <Route path="/agent/add-property" element={<PrivateRoute roles={['AGENT','SELLER','ADMIN']}><AddPropertyPage /></PrivateRoute>} />
              <Route path="*"                  element={<Navigate to="/" replace />} />
            </Routes>
          </Suspense>
        </main>
        <Toaster position="top-right" toastOptions={{ duration: 4000 }} />
      </BrowserRouter>
    </QueryClientProvider>
  );
}
