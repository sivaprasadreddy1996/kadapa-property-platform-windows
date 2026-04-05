import React, { useState, useEffect } from 'react';
import toast from 'react-hot-toast';
import { adminApi } from '../api';

const STATUS_TABS = ['PENDING_REVIEW', 'ACTIVE', 'REJECTED', 'SOLD'];

export default function Listings() {
  const [tab, setTab]           = useState('PENDING_REVIEW');
  const [properties, setProps]  = useState([]);
  const [loading, setLoading]   = useState(true);
  const [rejectReason, setReason] = useState('');
  const [rejectingId, setRejId]   = useState(null);

  const load = () => {
    setLoading(true);
    adminApi.searchProperties({ status: tab === 'ALL' ? undefined : tab, size: 50 })
      .then(r => setProps(r.data.content || []))
      .catch(() => toast.error('Failed to load'))
      .finally(() => setLoading(false));
  };

  useEffect(load, [tab]);

  const approve = async (id) => {
    try {
      await adminApi.approveProperty(id);
      toast.success('Listing approved and now live!');
      load();
    } catch { toast.error('Failed to approve'); }
  };

  const reject = async () => {
    try {
      await adminApi.rejectProperty(rejectingId, rejectReason);
      toast.success('Listing rejected');
      setRejId(null); setReason('');
      load();
    } catch { toast.error('Failed to reject'); }
  };

  const formatPrice = (p) => {
    const n = Number(p);
    if (n >= 10000000) return `₹${(n/10000000).toFixed(2)}Cr`;
    if (n >= 100000)   return `₹${(n/100000).toFixed(2)}L`;
    return `₹${n.toLocaleString('en-IN')}`;
  };

  return (
    <div className="admin-page">
      <h1 className="page-title">Listings Management</h1>

      <div className="tab-bar">
        {STATUS_TABS.map(t => (
          <button key={t} className={`tab-btn ${tab === t ? 'active' : ''}`}
            onClick={() => setTab(t)}>
            {t.replace('_', ' ')}
          </button>
        ))}
      </div>

      {loading ? <div className="admin-loading">Loading...</div> : (
        <div className="listings-table-wrap">
          <table className="admin-table">
            <thead>
              <tr>
                <th>Property</th>
                <th>Type</th>
                <th>Price</th>
                <th>Mandal</th>
                <th>Agent</th>
                <th>RERA</th>
                <th>Created</th>
                {tab === 'PENDING_REVIEW' && <th>Actions</th>}
              </tr>
            </thead>
            <tbody>
              {properties.length === 0 ? (
                <tr><td colSpan={8} className="empty-cell">No listings found</td></tr>
              ) : properties.map(p => (
                <tr key={p.id}>
                  <td>
                    <div className="listing-title">{p.title}</div>
                    <div className="listing-addr">{p.area}</div>
                  </td>
                  <td><span className="badge-type">{p.type}</span></td>
                  <td className="price-cell">{formatPrice(p.price)}</td>
                  <td>{p.mandal}</td>
                  <td className="agent-cell">{p.agentId?.slice(0,8)}…</td>
                  <td>{p.reraNumber || <span className="no-rera">—</span>}</td>
                  <td>{new Date(p.createdAt).toLocaleDateString('en-IN')}</td>
                  {tab === 'PENDING_REVIEW' && (
                    <td>
                      <div className="action-row">
                        <button className="btn-approve" onClick={() => approve(p.id)}>Approve</button>
                        <button className="btn-reject"  onClick={() => setRejId(p.id)}>Reject</button>
                      </div>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {rejectingId && (
        <div className="modal-overlay" onClick={() => setRejId(null)}>
          <div className="modal" onClick={e => e.stopPropagation()}>
            <h3>Reject Listing</h3>
            <textarea value={rejectReason} onChange={e => setReason(e.target.value)}
              placeholder="Reason for rejection (shown to agent)..." rows={4} />
            <div className="modal-actions">
              <button className="btn-reject" onClick={reject}>Confirm Reject</button>
              <button className="btn-cancel" onClick={() => setRejId(null)}>Cancel</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
