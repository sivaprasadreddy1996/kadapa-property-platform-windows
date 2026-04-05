import React, { useState } from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';

const formatLabel = (value) => {
  if (!value) return 'Property';
  return value
    .toString()
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
};

export default function PropertyCard({ property, compact = false, layout = 'vertical' }) {
  const { t } = useTranslation();
  const [imageUnavailable, setImageUnavailable] = useState(false);
  const {
    id, title, price, areaSqyd, pricePerSqyd,
    thumbnailUrl, type, mandal, area, status,
    verified, featured, bedrooms, bathrooms,
    enquiriesCount, viewsCount,
  } = property;

  const formatPrice = (amount) => {
    if (!amount) return 'Price on request';
    const numericValue = Number(amount);
    if (numericValue >= 10000000) return `Rs. ${(numericValue / 10000000).toFixed(2)} Cr`;
    if (numericValue >= 100000) return `Rs. ${(numericValue / 100000).toFixed(2)} L`;
    return `Rs. ${numericValue.toLocaleString('en-IN')}`;
  };

  const typeKey = type?.toLowerCase();
  const translatedType = typeKey ? t(typeKey) : '';
  const typeLabel = translatedType && translatedType !== typeKey ? translatedType : formatLabel(type);
  const listingState = status === 'SOLD' ? t('sold') : 'Ready to visit';
  const cardClasses = [
    'property-card',
    layout === 'horizontal' ? 'property-card--horizontal' : 'property-card--vertical',
    compact ? 'property-card--compact' : '',
  ].filter(Boolean).join(' ');
  const factItems = [
    areaSqyd ? { label: 'Area', value: `${Number(areaSqyd).toLocaleString('en-IN')} ${t('sqyd')}` } : null,
    Number(bedrooms) > 0 ? { label: 'Beds', value: bedrooms } : null,
    Number(bathrooms) > 0 ? { label: 'Baths', value: bathrooms } : null,
  ].filter(Boolean);
  const imageSrc = !imageUnavailable && thumbnailUrl ? thumbnailUrl : '/placeholder-property.svg';

  return (
    <Link to={`/property/${id}`} className={cardClasses}>
      <div className="card-img-wrap">
        <img
          src={imageSrc}
          alt={title}
          loading="lazy"
          onError={() => setImageUnavailable(true)}
        />
        <div className="card-badge-row">
          {featured && <span className="badge badge-featured">{t('featured')}</span>}
          {verified && <span className="badge badge-verified">{t('verified')}</span>}
        </div>
        {status === 'SOLD' && <div className="sold-overlay">{t('sold')}</div>}
        <span className="badge badge-type">{typeLabel}</span>
      </div>

      <div className="card-body">
        <div className="card-topline">
          <span className="card-topline-type">{typeLabel}</span>
          <span className="card-topline-status">{listingState}</span>
        </div>

        <h3 className="card-title">{title}</h3>
        <p className="card-location">
          {[area, mandal].filter(Boolean).join(', ') || 'YSR Kadapa district'}
        </p>

        <div className="card-price">
          <span className="price-main">{formatPrice(price)}</span>
          {pricePerSqyd && (
            <span className="price-sqyd">
              Rs. {Number(pricePerSqyd).toLocaleString('en-IN')}/{t('sqyd')}
            </span>
          )}
        </div>

        {factItems.length > 0 && (
          <div className="card-feature-row">
            {factItems.map((item) => (
              <div key={item.label} className="card-feature-pill">
                <strong>{item.value}</strong>
                <span>{item.label}</span>
              </div>
            ))}
          </div>
        )}

        <p className="card-caption">
          {featured
            ? 'Featured visibility with stronger buyer discovery.'
            : verified
              ? 'Verified details available for faster shortlisting.'
              : 'Schedule a site visit to validate fit and pricing.'}
        </p>

        {!compact && (
          <div className="card-stats">
            <span>{viewsCount || 0} views</span>
            <span>{enquiriesCount || 0} enquiries</span>
          </div>
        )}
      </div>

      {layout === 'horizontal' && (
        <div className="card-aside">
          <span className="card-cta-chip">{verified ? 'Verified seller' : 'Connect now'}</span>
          <span className="card-cta-copy">Open listing details</span>
        </div>
      )}
    </Link>
  );
}
