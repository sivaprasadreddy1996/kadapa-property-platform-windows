import React, { useState, useEffect } from 'react';
import { LineChart, Line, BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer, CartesianGrid, Legend } from 'recharts';
import { adminApi } from '../api';

const MANDALS = ['Kadapa','Proddutur','Jammalamadugu','Rajampet','Badvel','Mydukur','Pulivendula'];
const TYPES   = ['PLOT','HOUSE','FLAT','COMMERCIAL','FARM'];

export default function Analytics() {
  const [mandal,  setMandal]  = useState('Kadapa');
  const [type,    setType]    = useState('PLOT');
  const [trend,   setTrend]   = useState([]);
  const [index,   setIndex]   = useState([]);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    adminApi.getAreaIndex().then(r => setIndex(r.data)).catch(console.error);
  }, []);

  useEffect(() => {
    setLoading(true);
    adminApi.getPriceTrend(mandal, type)
      .then(r => setTrend((r.data || []).map(d => ({
        month: new Date(d.month).toLocaleDateString('en-IN', { month: 'short', year: '2-digit' }),
        avg:   Math.round(Number(d.avg_price_sqyd)),
        count: Number(d.sample_count)
      }))))
      .catch(console.error)
      .finally(() => setLoading(false));
  }, [mandal, type]);

  const filteredIndex = index.filter(i => i.property_type === type);

  return (
    <div className="admin-page">
      <h1 className="page-title">Market Analytics</h1>

      <div className="filter-row">
        <select value={mandal} onChange={e => setMandal(e.target.value)}>
          {MANDALS.map(m => <option key={m}>{m}</option>)}
        </select>
        <select value={type} onChange={e => setType(e.target.value)}>
          {TYPES.map(t => <option key={t}>{t}</option>)}
        </select>
      </div>

      <div className="chart-card full">
        <h3>Price Trend — {mandal} / {type} (₹ per sq.yd)</h3>
        {loading ? (
          <div className="admin-loading">Loading...</div>
        ) : trend.length === 0 ? (
          <p className="no-data">No data yet. Add listings to see trends.</p>
        ) : (
          <ResponsiveContainer width="100%" height={280}>
            <LineChart data={trend}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e8e6df" />
              <XAxis dataKey="month" tick={{ fontSize: 12 }} />
              <YAxis tick={{ fontSize: 12 }} tickFormatter={v => `₹${(v/1000).toFixed(0)}K`} />
              <Tooltip formatter={(v, n) => n === 'avg' ? `₹${v.toLocaleString('en-IN')}/sqyd` : v} />
              <Legend />
              <Line type="monotone" dataKey="avg" stroke="#185FA5" strokeWidth={2.5} dot={{ r: 4 }} name="Avg ₹/sqyd" />
              <Line type="monotone" dataKey="count" stroke="#1D9E75" strokeWidth={1.5} dot={{ r: 3 }} name="Samples" />
            </LineChart>
          </ResponsiveContainer>
        )}
      </div>

      <div className="chart-card full">
        <h3>Area Price Index — {type}</h3>
        <table className="admin-table">
          <thead>
            <tr><th>Mandal</th><th>Area</th><th>Avg ₹/sq.yd</th><th>Samples</th><th>Updated</th></tr>
          </thead>
          <tbody>
            {filteredIndex.length === 0 ? (
              <tr><td colSpan={5} className="empty-cell">No data yet</td></tr>
            ) : filteredIndex.map((row, i) => (
              <tr key={i}>
                <td>{row.mandal}</td>
                <td>{row.area || '—'}</td>
                <td className="price-cell">₹{Number(row.avg_price_sqyd).toLocaleString('en-IN')}</td>
                <td>{row.sample_count}</td>
                <td>{new Date(row.computed_at).toLocaleDateString('en-IN')}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
