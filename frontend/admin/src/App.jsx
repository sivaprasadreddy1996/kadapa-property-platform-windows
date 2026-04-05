import React, { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route, Navigate, Link, useNavigate } from 'react-router-dom';
import { Toaster } from 'react-hot-toast';
import './admin.css';

const Dashboard    = lazy(() => import('./pages/Dashboard'));
const Listings     = lazy(() => import('./pages/Listings'));
const AuditLogs    = lazy(() => import('./pages/AuditLogs'));
const Analytics    = lazy(() => import('./pages/Analytics'));
const AdminLogin   = lazy(() => import('./pages/AdminLogin'));

function RequireAdmin({ children }) {
  const token = localStorage.getItem('adminToken');
  const role  = localStorage.getItem('adminRole');
  if (!token || role !== 'ADMIN') return <Navigate to="/login" replace />;
  return children;
}

function Sidebar() {
  const navigate = useNavigate();
  const logout = () => { localStorage.clear(); navigate('/login'); };
  return (
    <aside className="sidebar">
      <div className="sidebar-brand">Kadapa<span>Admin</span></div>
      <nav className="sidebar-nav">
        <Link to="/">Dashboard</Link>
        <Link to="/listings">Listings</Link>
        <Link to="/analytics">Analytics</Link>
        <Link to="/audit">Audit Logs</Link>
      </nav>
      <button className="sidebar-logout" onClick={logout}>Logout</button>
    </aside>
  );
}

function AdminLayout({ children }) {
  return (
    <div className="admin-layout">
      <Sidebar />
      <main className="admin-main">{children}</main>
    </div>
  );
}

export default function AdminApp() {
  return (
    <BrowserRouter>
      <Suspense fallback={<div className="admin-loading">Loading...</div>}>
        <Routes>
          <Route path="/login" element={<AdminLogin />} />
          <Route path="/" element={<RequireAdmin><AdminLayout><Dashboard /></AdminLayout></RequireAdmin>} />
          <Route path="/listings" element={<RequireAdmin><AdminLayout><Listings /></AdminLayout></RequireAdmin>} />
          <Route path="/analytics" element={<RequireAdmin><AdminLayout><Analytics /></AdminLayout></RequireAdmin>} />
          <Route path="/audit" element={<RequireAdmin><AdminLayout><AuditLogs /></AdminLayout></RequireAdmin>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </Suspense>
      <Toaster position="top-right" />
    </BrowserRouter>
  );
}
