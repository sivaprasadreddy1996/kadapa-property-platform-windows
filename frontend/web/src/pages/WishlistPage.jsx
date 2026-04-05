import React from 'react';
import { useTranslation } from 'react-i18next';
import { Link } from 'react-router-dom';

export default function WishlistPage() {
  const { t } = useTranslation();
  // Wishlist stored in localStorage until backend wishlist-service is wired
  const saved = JSON.parse(localStorage.getItem('wishlist') || '[]');

  return (
    <div className="wishlist-page">
      <h1>{t('wishlist')}</h1>
      {saved.length === 0 ? (
        <div className="empty-state">
          <p>No saved properties yet.</p>
          <Link to="/search" className="btn-primary">Browse Properties</Link>
        </div>
      ) : (
        <div className="cards-grid">
          {saved.map(p => (
            <Link key={p.id} to={`/property/${p.id}`} className="property-card">
              <img src={p.thumbnailUrl || '/placeholder-property.jpg'} alt={p.title} />
              <div className="card-body">
                <h3>{p.title}</h3>
                <p>₹{Number(p.price).toLocaleString('en-IN')}</p>
                <p>{p.area}, {p.mandal}</p>
              </div>
            </Link>
          ))}
        </div>
      )}
    </div>
  );
}
