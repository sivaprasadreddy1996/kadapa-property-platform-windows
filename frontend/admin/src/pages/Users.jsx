import React, { useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import axios from 'axios';
import toast from 'react-hot-toast';

const api = axios.create({ baseURL: 'http://localhost:8080' });
api.interceptors.request.use(c => {
  const t = localStorage.getItem('adminToken');
  if (t) c.headers.Authorization = `Bearer ${t}`;
  return c;
});

export default function UsersPage() {
  const [search, setSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');

  const { data: users = [], refetch } = useQuery({
    queryKey: ['admin-users'],
    queryFn: () => api.get('/api/v1/users/all').then(r => r.data).catch(() => []),
  });

  const filtered = users.filter(u =>
    (!search || u.mobile?.includes(search) || u.name?.toLowerCase().includes(search.toLowerCase())) &&
    (!roleFilter || u.role === roleFilter)
  );

  const toggleActive = async (userId, active) => {
    try {
      await api.patch(`/api/v1/users/${userId}/status`, { active: !active });
      toast.success(active ? 'User suspended' : 'User activated');
      refetch();
    } catch { toast.error('Failed'); }
  };

  return (
    <div style={styles.page}>
      <h1 style={styles.title}>User Management</h1>
      <div style={styles.toolbar}>
        <input style={styles.searchInput} placeholder="Search by name or mobile..."
          value={search} onChange={e => setSearch(e.target.value)} />
        <select style={styles.select} value={roleFilter} onChange={e => setRoleFilter(e.target.value)}>
          <option value="">All Roles</option>
          <option value="BUYER">Buyers</option>
          <option value="SELLER">Sellers</option>
          <option value="AGENT">Agents</option>
          <option value="ADMIN">Admins</option>
        </select>
        <span style={styles.count}>{filtered.length} users</span>
      </div>

      <div style={styles.tableWrap}>
        <table style={styles.table}>
          <thead>
            <tr style={styles.thead}>
              <th>Name</th><th>Mobile</th><th>Role</th>
              <th>KYC</th><th>Joined</th><th>Status</th><th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {filtered.map(u => (
              <tr key={u.id} style={styles.row}>
                <td style={styles.td}>{u.name || '—'}</td>
                <td style={styles.td}>{u.mobile}</td>
                <td style={styles.td}>
                  <span style={{ ...styles.badge, background: roleColor(u.role) }}>{u.role}</span>
                </td>
                <td style={styles.td}>
                  <span style={{ ...styles.badge, background: u.aadhaarVerified ? '#1D9E75' : '#888' }}>
                    {u.aadhaarVerified ? 'Verified' : 'Pending'}
                  </span>
                </td>
                <td style={styles.td}>{u.createdAt ? new Date(u.createdAt).toLocaleDateString('en-IN') : '—'}</td>
                <td style={styles.td}>
                  <span style={{ ...styles.badge, background: u.active ? '#1D9E75' : '#E24B4A' }}>
                    {u.active ? 'Active' : 'Suspended'}
                  </span>
                </td>
                <td style={styles.td}>
                  <button style={styles.actionBtn} onClick={() => toggleActive(u.id, u.active)}>
                    {u.active ? 'Suspend' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}

const roleColor = r => ({ BUYER:'#185FA5', SELLER:'#854F0B', AGENT:'#0F6E56', ADMIN:'#533AB7' }[r] || '#888');

const styles = {
  page: { padding: 24 },
  title: { fontSize: 22, fontWeight: 600, marginBottom: 20 },
  toolbar: { display: 'flex', gap: 12, marginBottom: 16, alignItems: 'center' },
  searchInput: { flex: 1, padding: '8px 12px', border: '1.5px solid #d3d1c7', borderRadius: 8, fontSize: 14 },
  select: { padding: '8px 12px', border: '1.5px solid #d3d1c7', borderRadius: 8, fontSize: 14 },
  count: { color: '#888', fontSize: 13 },
  tableWrap: { overflowX: 'auto' },
  table: { width: '100%', borderCollapse: 'collapse' },
  thead: { background: '#f7f7f5' },
  row: { borderBottom: '1px solid #e8e6df' },
  td: { padding: '10px 14px', fontSize: 14 },
  badge: { color: '#fff', padding: '3px 8px', borderRadius: 12, fontSize: 11, fontWeight: 600 },
  actionBtn: { padding: '4px 12px', background: '#e6f1fb', color: '#185FA5', border: 'none',
               borderRadius: 6, cursor: 'pointer', fontSize: 12, fontWeight: 500 },
};
