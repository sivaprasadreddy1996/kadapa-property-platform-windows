import React, { useState } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import toast from 'react-hot-toast';
import { enquiryApi, propertyApi } from '../api';
import PropertyMap from '../components/map/PropertyMap';
import { useAuthStore } from '../store/authStore';

const formatLabel = (value) => {
  if (!value) return 'Not specified';
  return value
    .toString()
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
};

export default function PropertyDetailPage() {
  const { id } = useParams();
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuthStore();
  const [activePhoto, setActivePhoto] = useState(0);
  const [showEnquiry, setShowEnquiry] = useState(false);
  const [loanAmount, setLoanAmount] = useState('');

  const { data: property, isLoading } = useQuery({
    queryKey: ['property', id],
    queryFn: () => propertyApi.getById(id).then((response) => response.data),
  });

  const { data: featureFlags } = useQuery({
    queryKey: ['propertyFeatureFlags'],
    queryFn: () => propertyApi.getFeatureFlags().then((response) => response.data),
  });

  if (isLoading) return <div className="loading-page"><div className="spinner" /></div>;
  if (!property) return <div className="error-page">Property not found</div>;

  let photos = [];
  try {
    photos = property.mediaUrls ? JSON.parse(property.mediaUrls) : [];
  } catch {
    photos = [];
  }

  const allPhotos = property.thumbnailUrl
    ? [property.thumbnailUrl, ...photos]
    : photos;

  const formatPrice = (amount) => {
    const numericValue = Number(amount);
    if (!numericValue) return 'Price on request';
    if (numericValue >= 10000000) return `Rs. ${(numericValue / 10000000).toFixed(2)} Crore`;
    if (numericValue >= 100000) return `Rs. ${(numericValue / 100000).toFixed(2)} Lakh`;
    return `Rs. ${numericValue.toLocaleString('en-IN')}`;
  };

  const calcEmi = (principal) => {
    const monthlyRate = 8.5 / 12 / 100;
    const months = 240;
    if (!principal || principal <= 0) return 0;
    const emi = (principal * monthlyRate * Math.pow(1 + monthlyRate, months))
      / (Math.pow(1 + monthlyRate, months) - 1);
    return Math.round(emi).toLocaleString('en-IN');
  };

  const handleEnquire = (intentType = 'ENQUIRE') => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    setShowEnquiry(intentType);
  };

  const handleStartPurchaseJourney = () => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    if (!featureFlags?.purchaseJourneyEnabled) {
      toast.error('Purchase workflow is currently disabled.');
      return;
    }
    navigate(`/property/${id}/purchase-journey`);
  };

  const handleShare = () => {
    if (navigator.share) {
      navigator.share({ title: property.title, url: window.location.href });
    } else if (navigator.clipboard) {
      navigator.clipboard.writeText(window.location.href);
      toast.success('Link copied!');
    }
  };

  const overviewFacts = [
    { label: 'Property type', value: formatLabel(property.type) },
    property.areaSqyd ? { label: 'Area', value: `${Number(property.areaSqyd).toLocaleString('en-IN')} sq.yd` } : null,
    Number(property.bedrooms) > 0 ? { label: 'Bedrooms', value: property.bedrooms } : null,
    Number(property.bathrooms) > 0 ? { label: 'Bathrooms', value: property.bathrooms } : null,
    property.facingDirection ? { label: 'Facing', value: property.facingDirection } : null,
    property.reraNumber ? { label: 'RERA', value: property.reraNumber } : null,
    property.dharaniPattaNumber ? { label: 'Patta', value: property.dharaniPattaNumber } : null,
  ].filter(Boolean);

  const highlightFacts = [
    { label: 'Price', value: formatPrice(property.price) },
    property.pricePerSqyd
      ? { label: 'Rate', value: `Rs. ${Number(property.pricePerSqyd).toLocaleString('en-IN')} / ${t('sqyd')}` }
      : null,
    { label: 'Status', value: property.status === 'SOLD' ? 'Sold' : 'Available' },
    { label: 'Location', value: property.mandal || 'Kadapa' },
  ].filter(Boolean);

  const reasonsToConsider = [
    property.verified ? 'Verified listing information to support faster buyer confidence.' : 'Use a site visit and document validation before final decision.',
    property.facingDirection ? `${property.facingDirection} facing orientation highlighted in listing details.` : 'Orientation details can be confirmed during the site visit.',
    property.areaSqyd ? `Configured around ${Number(property.areaSqyd).toLocaleString('en-IN')} sq.yd of usable area.` : 'Area details can be validated directly with the seller or agent.',
    property.pricePerSqyd ? `Marketed at Rs. ${Number(property.pricePerSqyd).toLocaleString('en-IN')} per sq.yd for quick rate comparison.` : 'Compare this listing against nearby pricing before negotiation.',
  ];

  const documentItems = [
    property.reraNumber ? { label: 'RERA number', value: property.reraNumber } : null,
    property.dharaniPattaNumber ? { label: 'Patta number', value: property.dharaniPattaNumber } : null,
    property.landmark ? { label: 'Landmark', value: property.landmark } : null,
    property.address ? { label: 'Address', value: property.address } : null,
  ].filter(Boolean);
  const defaultLoanAmount = Math.round(Number(property.price || 0) * 0.8);

  return (
    <div className="detail-page detail-page--portal">
      <div className="detail-hero">
        <div className="photo-gallery">
          <div className="main-photo">
            <img src={allPhotos[activePhoto] || '/placeholder-property.svg'} alt={property.title} />
            {property.verified && <span className="badge badge-verified large">{t('verified')}</span>}
            {property.featured && <span className="badge badge-featured large">{t('featured')}</span>}
          </div>
          {allPhotos.length > 1 && (
            <div className="photo-thumbs">
              {allPhotos.map((url, index) => (
                <img
                  key={index}
                  src={url}
                  alt=""
                  className={index === activePhoto ? 'active' : ''}
                  onClick={() => setActivePhoto(index)}
                />
              ))}
            </div>
          )}
        </div>

        <section className="detail-summary-card">
          <div className="detail-summary-top">
            <div className="detail-chip-row">
              <span className="detail-chip">{formatLabel(property.type)}</span>
              {property.verified && <span className="detail-chip detail-chip-success">{t('verified')}</span>}
              {property.featured && <span className="detail-chip detail-chip-warm">{t('featured')}</span>}
            </div>
            <button className="btn-secondary btn-share" onClick={handleShare} type="button">{t('shareProperty')}</button>
          </div>

          <h1>{property.title}</h1>
          <p className="detail-location">
            {[property.landmark, property.area, property.mandal, property.district].filter(Boolean).join(', ')}
          </p>

          <div className="price-section">
            <span className="price-big">{formatPrice(property.price)}</span>
            {property.pricePerSqyd && (
              <span className="price-sqyd-tag">
                Rs. {Number(property.pricePerSqyd).toLocaleString('en-IN')}/{t('sqyd')}
              </span>
            )}
          </div>

          <div className="highlight-strip">
            {highlightFacts.map((fact) => (
              <div key={fact.label} className="highlight-item">
                <span>{fact.label}</span>
                <strong>{fact.value}</strong>
              </div>
            ))}
          </div>
        </section>
      </div>

      <div className="detail-content">
        <div className="detail-main">
          <section className="detail-panel">
            <div className="detail-panel-heading">
              <h2>Why this listing stands out</h2>
              <p>Structured like a modern property portal detail page, with quick-read facts first.</p>
            </div>
            <div className="detail-note-list">
              {reasonsToConsider.map((reason) => (
                <div key={reason} className="detail-note-item">{reason}</div>
              ))}
            </div>
          </section>

          <section className="detail-panel">
            <div className="detail-panel-heading">
              <h2>Property facts</h2>
            </div>
            <div className="specs-grid">
              {overviewFacts.map((fact) => (
                <div key={fact.label} className="spec-item">
                  <label>{fact.label}</label>
                  <span>{fact.value}</span>
                </div>
              ))}
            </div>
          </section>

          {property.description && (
            <section className="detail-panel detail-description">
              <h3>About this property</h3>
              <p>{property.description}</p>
            </section>
          )}

          <div className="emi-calculator detail-panel">
            <h3>Home Loan EMI Calculator</h3>
            <div className="emi-inputs">
              <div>
                <label>Loan Amount (Rs.)</label>
                <input
                  type="number"
                  value={loanAmount}
                  onChange={(event) => setLoanAmount(event.target.value)}
                  placeholder={defaultLoanAmount || 0}
                />
              </div>
              <div className="emi-result">
                <label>Monthly EMI (SBI ~8.5%, 20yr)</label>
                <span className="emi-value">Rs. {calcEmi(Number(loanAmount || defaultLoanAmount))}/month</span>
              </div>
            </div>
          </div>

          {property.latitude && property.longitude && (
            <section className="detail-panel detail-map">
              <h3>{t('viewOnMap')}</h3>
              <div className="map-card">
                <PropertyMap
                  properties={[property]}
                  center={[property.latitude, property.longitude]}
                  zoom={15}
                  height="300px"
                />
              </div>
            </section>
          )}

          {documentItems.length > 0 && (
            <section className="detail-panel">
              <div className="detail-panel-heading">
                <h2>Listing and document notes</h2>
              </div>
              <div className="document-grid">
                {documentItems.map((item) => (
                  <div key={item.label} className="document-card">
                    <label>{item.label}</label>
                    <span>{item.value}</span>
                  </div>
                ))}
              </div>
            </section>
          )}
        </div>

        <div className="detail-sidebar">
          <div className="enquiry-card">
            <div className="price-display">{formatPrice(property.price)}</div>
            <p className="enquiry-copy">
              Connect with the seller, plan a site visit and shortlist the right fit with complete context.
            </p>

            {property.status === 'SOLD' ? (
              <div className="sold-notice">This property has been sold</div>
            ) : (
              <>
                <button className="btn-primary btn-large" onClick={() => handleEnquire('ENQUIRE')} type="button">
                  {t('enquireNow')}
                </button>
                <button className="btn-secondary btn-large" onClick={() => handleEnquire('BOOK_VISIT')} type="button">
                  {t('bookVisit')}
                </button>
                {featureFlags?.purchaseJourneyEnabled && (!isAuthenticated || user?.role === 'BUYER') && (
                  <button className="btn-primary btn-large" onClick={handleStartPurchaseJourney} type="button">
                    Start End-To-End Purchase Workflow
                  </button>
                )}
              </>
            )}

            <div className="stat-row">
              <span>{property.viewsCount} views</span>
              <span>{property.enquiriesCount} enquiries</span>
            </div>

            <div className="sidebar-points">
              <span>Check title, approvals and road access before closure.</span>
              <span>Use the map and locality details to validate daily commute fit.</span>
              {featureFlags?.purchaseJourneyEnabled && (!isAuthenticated || user?.role === 'BUYER') && (
                <span>Use the purchase workflow to manage agreement, legal review, milestone payments and registration.</span>
              )}
              {featureFlags?.purchaseJourneyEnabled && isAuthenticated && user?.role !== 'BUYER' && (
                <span>Track active closings and buyer deal stages from the agent dashboard.</span>
              )}
            </div>
          </div>
        </div>
      </div>

      {showEnquiry && (
        <EnquiryModal property={property} user={user} intentType={showEnquiry} onClose={() => setShowEnquiry(false)} />
      )}
    </div>
  );
}

function EnquiryModal({ property, user, intentType, onClose }) {
  const [message, setMessage] = useState('');
  const [sent, setSent] = useState(false);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async () => {
    try {
      setSubmitting(true);
      await enquiryApi.create({
        propertyId: property.id,
        buyerName: user?.name || 'Buyer',
        buyerMobile: user?.mobile || '',
        propertyTitle: property.title,
        propertyAddress: [property.area, property.mandal, property.district].filter(Boolean).join(', '),
        message: message || `Hi, I am interested in this property and want to proceed with ${intentType === 'BOOK_VISIT' ? 'a site visit' : 'the next step'}.`,
        sourcePage: 'PROPERTY_DETAIL',
        intentType,
      });
      toast.success(intentType === 'BOOK_VISIT' ? 'Visit request sent.' : 'Enquiry sent! Agent will contact you shortly.');
      setSent(true);
      setTimeout(onClose, 1600);
    } catch (error) {
      if (error.response?.status === 409) {
        toast.error('You have already created an enquiry for this property.');
      } else {
        toast.error('Unable to send enquiry right now.');
      }
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal" onClick={(event) => event.stopPropagation()}>
        <h3>{intentType === 'BOOK_VISIT' ? 'Request Site Visit' : 'Send Enquiry'}</h3>
        <p className="modal-property">{property.title}</p>
        <textarea
          value={message}
          onChange={(event) => setMessage(event.target.value)}
          placeholder={intentType === 'BOOK_VISIT'
            ? 'Hi, I want to schedule a site visit for this property.'
            : 'Hi, I am interested in this property. Please contact me.'}
          rows={4}
        />
        {sent ? (
          <p className="success-msg">Enquiry sent!</p>
        ) : (
          <button className="btn-primary" onClick={handleSubmit} type="button" disabled={submitting}>
            {submitting ? 'Sending...' : intentType === 'BOOK_VISIT' ? 'Request visit' : 'Send enquiry'}
          </button>
        )}
        <button className="btn-link" onClick={onClose} type="button">Cancel</button>
      </div>
    </div>
  );
}
