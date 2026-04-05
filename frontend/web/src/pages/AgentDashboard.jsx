import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { propertyApi, purchaseJourneyApi } from '../api';
import PropertyCard from '../components/property/PropertyCard';

const STATUS_TABS = ['ALL', 'ACTIVE', 'PENDING_REVIEW', 'SOLD', 'INACTIVE'];

const formatLabel = (value) => {
  if (!value) return 'Not set';
  return value
    .toString()
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
};

const formatPrice = (amount) => {
  const numericValue = Number(amount);
  if (!numericValue) return 'Rs. 0';
  if (numericValue >= 10000000) return `Rs. ${(numericValue / 10000000).toFixed(2)} Cr`;
  if (numericValue >= 100000) return `Rs. ${(numericValue / 100000).toFixed(2)} L`;
  return `Rs. ${numericValue.toLocaleString('en-IN')}`;
};

export default function AgentDashboard() {
  const { t } = useTranslation();
  const [activeTab, setActiveTab] = useState('ALL');

  const { data: listings = [], isLoading } = useQuery({
    queryKey: ['agent-listings'],
    queryFn: () => propertyApi.getMyListings().then(r => r.data),
  });

  const { data: featureFlags } = useQuery({
    queryKey: ['propertyFeatureFlags'],
    queryFn: () => propertyApi.getFeatureFlags().then((response) => response.data),
  });

  const { data: journeys = [], isLoading: journeysLoading } = useQuery({
    queryKey: ['purchaseJourneysMine'],
    enabled: Boolean(featureFlags?.purchaseJourneyEnabled),
    queryFn: () => purchaseJourneyApi.getMine().then((response) => response.data),
  });

  const filtered = activeTab === 'ALL'
    ? listings
    : listings.filter(p => p.status === activeTab);

  const activeJourneys = journeys.filter((journey) => journey.status === 'ACTIVE');
  const totalDealValue = activeJourneys.reduce((sum, journey) => sum + Number(journey.agreedPrice || 0), 0);
  const registrationClosures = activeJourneys.filter((journey) => ['REGISTRATION', 'COMPLETED'].includes(journey.stage)).length;
  const upcomingPayments = activeJourneys.filter((journey) => journey.milestones?.some((milestone) => milestone.status !== 'PAID')).length;

  const stats = {
    total: listings.length,
    active: listings.filter(p => p.status === 'ACTIVE').length,
    sold: listings.filter(p => p.status === 'SOLD').length,
    pending: listings.filter(p => p.status === 'PENDING_REVIEW').length,
    totalViews: listings.reduce((s, p) => s + (p.viewsCount || 0), 0),
    totalEnquiries: listings.reduce((s, p) => s + (p.enquiriesCount || 0), 0),
  };

  return (
    <div className="dashboard-page">
      <div className="dashboard-header">
        <h1>Agent Dashboard</h1>
        <Link to="/agent/add-property" className="btn-primary">+ {t('addProperty')}</Link>
      </div>

      {/* Stats cards */}
      <div className="stats-row">
        <div className="stat-box">
          <span className="stat-num">{stats.total}</span>
          <span className="stat-label">Total Listings</span>
        </div>
        <div className="stat-box active">
          <span className="stat-num">{stats.active}</span>
          <span className="stat-label">Active</span>
        </div>
        <div className="stat-box sold">
          <span className="stat-num">{stats.sold}</span>
          <span className="stat-label">Sold</span>
        </div>
        <div className="stat-box views">
          <span className="stat-num">{stats.totalViews}</span>
          <span className="stat-label">Total Views</span>
        </div>
        <div className="stat-box enquiries">
          <span className="stat-num">{stats.totalEnquiries}</span>
          <span className="stat-label">Enquiries</span>
        </div>
      </div>

      {featureFlags?.purchaseJourneyEnabled && (
        <section className="dashboard-deals-panel">
          <div className="section-heading">
            <div>
              <span className="section-kicker">Deal pipeline</span>
              <h2 className="section-title">Active purchase journeys from buyer decision to registration</h2>
            </div>
            <div className="dashboard-deal-stats">
              <div className="dashboard-deal-stat">
                <label>Active deals</label>
                <strong>{activeJourneys.length}</strong>
              </div>
              <div className="dashboard-deal-stat">
                <label>Deal value</label>
                <strong>{formatPrice(totalDealValue)}</strong>
              </div>
              <div className="dashboard-deal-stat">
                <label>At registration</label>
                <strong>{registrationClosures}</strong>
              </div>
              <div className="dashboard-deal-stat">
                <label>Pending payments</label>
                <strong>{upcomingPayments}</strong>
              </div>
            </div>
          </div>

          {journeysLoading ? (
            <div className="loading-grid">
              {[...Array(3)].map((_, index) => <div key={index} className="skeleton-card" />)}
            </div>
          ) : activeJourneys.length === 0 ? (
            <div className="empty-state">
              <p>No buyers have started a purchase workflow yet.</p>
              <span className="results-subcopy">Once a buyer decides to proceed, agreement, legal and milestone tracking will appear here.</span>
            </div>
          ) : (
            <div className="dashboard-deals-grid">
              {activeJourneys.slice(0, 6).map((journey) => {
                const nextMilestone = journey.milestones?.find((milestone) => milestone.status !== 'PAID');
                return (
                  <article key={journey.id} className="dashboard-deal-card">
                    <div className="dashboard-deal-top">
                      <div>
                        <span className="section-kicker">Current stage</span>
                        <h3>{journey.propertyTitle}</h3>
                      </div>
                      <span className={`purchase-milestone-status status-${journey.stage.toLowerCase()}`}>{formatLabel(journey.stage)}</span>
                    </div>
                    <div className="dashboard-deal-grid">
                      <div>
                        <label>Buyer</label>
                        <strong>{journey.buyerName || 'Buyer'}</strong>
                        <span>{journey.buyerMobile || 'Mobile pending'}</span>
                      </div>
                      <div>
                        <label>Agreed price</label>
                        <strong>{formatPrice(journey.agreedPrice)}</strong>
                        <span>{journey.propertyAddress || 'Address pending'}</span>
                      </div>
                      <div>
                        <label>Next payment</label>
                        <strong>{nextMilestone?.label || 'All milestones done'}</strong>
                        <span>{nextMilestone ? formatPrice(nextMilestone.amount) : 'Ready for registration closure'}</span>
                      </div>
                      <div>
                        <label>Registration target</label>
                        <strong>{journey.registrationTargetDate || 'Not scheduled'}</strong>
                        <span>{journey.notificationsEnabled ? 'Buyer reminders enabled' : 'Notifications paused'}</span>
                      </div>
                    </div>
                    <div className="dashboard-deal-actions">
                      <Link to={`/property/${journey.propertyId}/purchase-journey?journeyId=${journey.id}`} className="btn-primary">
                        Open deal workspace
                      </Link>
                      <Link to={`/property/${journey.propertyId}`} className="btn-secondary">
                        View listing
                      </Link>
                    </div>
                  </article>
                );
              })}
            </div>
          )}
        </section>
      )}

      {/* Tab filter */}
      <div className="tab-bar">
        {STATUS_TABS.map(tab => (
          <button
            key={tab}
            className={`tab-btn ${activeTab === tab ? 'active' : ''}`}
            onClick={() => setActiveTab(tab)}
          >
            {tab.replace('_', ' ')}
          </button>
        ))}
      </div>

      {/* Listings grid */}
      {isLoading ? (
        <div className="loading-grid">
          {[...Array(4)].map((_, i) => <div key={i} className="skeleton-card" />)}
        </div>
      ) : filtered.length === 0 ? (
        <div className="empty-state">
          <p>No listings found.</p>
          <Link to="/agent/add-property" className="btn-primary">Add your first property</Link>
        </div>
      ) : (
        <div className="cards-grid">
          {filtered.map(p => (
            <div key={p.id} className="agent-card-wrap">
              <PropertyCard property={p} />
              <div className="agent-card-actions">
                <Link to={`/agent/edit/${p.id}`} className="btn-sm">Edit</Link>
                {p.status === 'ACTIVE' && (
                  <button className="btn-sm btn-sold"
                    onClick={() => propertyApi.markSold(p.id).then(() => window.location.reload())}>
                    Mark Sold
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
