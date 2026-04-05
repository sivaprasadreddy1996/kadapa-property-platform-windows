import React, { useEffect, useState } from 'react';
import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, LineChart, Line } from 'recharts';
import { adminApi } from '../api';

const KPI = ({ label, value, color }) => (
  <div className="kpi-card" style={{ borderTop: `4px solid ${color}` }}>
    <span className="kpi-val">{Number(value || 0).toLocaleString('en-IN')}</span>
    <span className="kpi-label">{label}</span>
  </div>
);

export default function Dashboard() {
  const [kpis, setKpis]       = useState({});
  const [heatmap, setHeatmap] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([adminApi.getKpis(), adminApi.getHeatmap()])
      .then(([k, h]) => { setKpis(k.data); setHeatmap(h.data.slice(0, 8)); })
      .catch(console.error)
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <div className="admin-loading">Loading dashboard...</div>;

  return (
    <div className="admin-page">
      <h1 className="page-title">Platform Dashboard</h1>

      <div className="kpi-grid">
        <KPI label="Total Listings"    value={kpis.totalListings}   color="#185FA5" />
        <KPI label="Active Listings"   value={kpis.activeListings}  color="#1D9E75" />
        <KPI label="Sold"              value={kpis.soldListings}     color="#a32d2d" />
        <KPI label="Total Users"       value={kpis.totalUsers}       color="#7F77DD" />
        <KPI label="Buyers"            value={kpis.buyerCount}       color="#185FA5" />
        <KPI label="Agents"            value={kpis.agentCount}       color="#EF9F27" />
        <KPI label="Total Enquiries"   value={kpis.totalEnquiries}   color="#1D9E75" />
        <KPI label="New (24h)"         value={kpis.newEnquiries24h}  color="#D85A30" />
        <KPI label="Listings Today"    value={kpis.listingsToday}    color="#185FA5" />
        <KPI label="Total Views"       value={kpis.totalViews}       color="#534AB7" />
      </div>

      <div className="chart-row">
        <div className="chart-card">
          <h3>Listings by Mandal</h3>
          <ResponsiveContainer width="100%" height={240}>
            <BarChart data={heatmap}>
              <XAxis dataKey="mandal" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="listing_count" fill="#185FA5" radius={[4,4,0,0]} name="Listings" />
            </BarChart>
          </ResponsiveContainer>
        </div>

        <div className="chart-card">
          <h3>Avg Price/sq.yd by Mandal (₹)</h3>
          <ResponsiveContainer width="100%" height={240}>
            <BarChart data={heatmap}>
              <XAxis dataKey="mandal" tick={{ fontSize: 11 }} />
              <YAxis tick={{ fontSize: 11 }} />
              <Tooltip formatter={(v) => `₹${Number(v).toLocaleString('en-IN')}`} />
              <Bar dataKey="avg_price_sqyd" fill="#1D9E75" radius={[4,4,0,0]} name="₹/sq.yd" />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>

      <div className="quick-actions">
        <h3>Quick Actions</h3>
        <div className="action-grid">
          <a href="/listings" className="action-btn">Review Pending Listings</a>
          <a href="/audit"    className="action-btn">View Audit Logs</a>
          <a href="/analytics" className="action-btn">Price Trend Analysis</a>
        </div>
      </div>
    </div>
  );
}
