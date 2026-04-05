import React, { useState, useEffect } from 'react';
import { adminApi } from '../api';

const ENTITY_COLORS = {
  PROPERTY: '#185FA5',
  ENQUIRY:  '#1D9E75',
  PAYMENT:  '#EF9F27',
  VISIT:    '#7F77DD',
  USER:     '#D85A30',
};

export default function AuditLogs() {
  const [logs,    setLogs]    = useState([]);
  const [page,    setPage]    = useState(0);
  const [total,   setTotal]   = useState(0);
  const [loading, setLoading] = useState(true);
  const [search,  setSearch]  = useState({ entityType: '', entityId: '' });

  const load = () => {
    setLoading(true);
    adminApi.getAuditLogs(page)
      .then(r => {
        setLogs(r.data.content || []);
        setTotal(r.data.totalPages || 0);
      })
      .catch(console.error)
      .finally(() => setLoading(false));
  };

  useEffect(load, [page]);

  const searchEntity = () => {
    if (!search.entityType || !search.entityId) return;
    setLoading(true);
    adminApi.getEntityAudit(search.entityType, search.entityId)
      .then(r => { setLogs(r.data || []); setTotal(1); })
      .catch(console.error)
      .finally(() => setLoading(false));
  };

  const fmtDate = (ts) => ts ? new Date(ts).toLocaleString('en-IN') : '—';

  return (
    <div className="admin-page">
      <h1 className="page-title">Audit Logs — RERA Compliance</h1>

      {/* Entity search */}
      <div className="filter-row">
        <select value={search.entityType}
          onChange={e => setSearch(s => ({ ...s, entityType: e.target.value }))}>
          <option value="">All Types</option>
          {['PROPERTY','ENQUIRY','PAYMENT','VISIT','USER'].map(t =>
            <option key={t}>{t}</option>)}
        </select>
        <input type="text" placeholder="Entity ID (property/enquiry ID)"
          value={search.entityId}
          onChange={e => setSearch(s => ({ ...s, entityId: e.target.value }))}
          className="search-input"
          onKeyDown={e => e.key === 'Enter' && searchEntity()} />
        <button className="btn-primary" onClick={searchEntity}>Search</button>
        <button className="btn-secondary" onClick={() => { setSearch({ entityType:'', entityId:'' }); load(); }}>
          Reset
        </button>
      </div>

      {loading ? (
        <div className="admin-loading">Loading audit logs...</div>
      ) : (
        <>
          <div className="audit-count">{logs.length} entries</div>
          <div className="audit-table-wrap">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Timestamp</th>
                  <th>Entity</th>
                  <th>Action</th>
                  <th>Actor</th>
                  <th>Role</th>
                  <th>RERA No.</th>
                  <th>Details</th>
                </tr>
              </thead>
              <tbody>
                {logs.length === 0 ? (
                  <tr><td colSpan={7} className="empty-cell">No audit logs found</td></tr>
                ) : logs.map(log => (
                  <tr key={log.id}>
                    <td className="ts-cell">{fmtDate(log.ts)}</td>
                    <td>
                      <span className="entity-badge"
                        style={{ background: ENTITY_COLORS[log.entityType] || '#888' }}>
                        {log.entityType}
                      </span>
                      <div className="entity-id">{log.entityId?.slice(0,12)}…</div>
                    </td>
                    <td><span className="action-badge">{log.action}</span></td>
                    <td className="actor-cell">{log.actorId ? log.actorId.slice(0,8)+'…' : 'SYSTEM'}</td>
                    <td><span className="role-badge">{log.actorRole || '—'}</span></td>
                    <td>{log.reraNumber || <span className="muted">—</span>}</td>
                    <td>
                      {log.newValue && (
                        <details>
                          <summary className="details-toggle">View</summary>
                          <pre className="log-json">
                            {JSON.stringify(JSON.parse(log.newValue), null, 2).slice(0, 300)}
                          </pre>
                        </details>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          {/* Pagination */}
          <div className="pagination">
            <button disabled={page === 0} onClick={() => setPage(p => p - 1)}>← Prev</button>
            <span>Page {page + 1} of {total || 1}</span>
            <button disabled={page >= total - 1} onClick={() => setPage(p => p + 1)}>Next →</button>
          </div>
        </>
      )}
    </div>
  );
}
