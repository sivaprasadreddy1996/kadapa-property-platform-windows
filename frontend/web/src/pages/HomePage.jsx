import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useQuery } from '@tanstack/react-query';
import { propertyApi } from '../api';
import { useAuthStore } from '../store/authStore';
import PropertyCard from '../components/property/PropertyCard';
import PropertyMap from '../components/map/PropertyMap';

const MANDALS = ['Kadapa', 'Proddutur', 'Jammalamadugu', 'Rajampet', 'Badvel', 'Mydukur', 'Pulivendula'];
const SEARCH_MODES = [
  { id: 'BUY', label: 'Buy', type: '', hint: 'Ready-to-move homes, plots and resale inventory' },
  { id: 'PLOT', label: 'Plots', type: 'PLOT', hint: 'Residential land and plotted developments' },
  { id: 'HOUSE', label: 'Homes', type: 'HOUSE', hint: 'Independent houses and spacious family homes' },
  { id: 'FLAT', label: 'Apartments', type: 'FLAT', hint: 'Flats and compact urban homes' },
  { id: 'COMMERCIAL', label: 'Commercial', type: 'COMMERCIAL', hint: 'Shops, offices and income property' },
];
const BUDGET_OPTIONS = [
  { value: '', label: 'Budget' },
  { value: '1000000', label: 'Up to Rs. 10 Lakh' },
  { value: '2500000', label: 'Up to Rs. 25 Lakh' },
  { value: '5000000', label: 'Up to Rs. 50 Lakh' },
  { value: '10000000', label: 'Up to Rs. 1 Cr' },
];
const LOCALITY_SNAPSHOTS = [
  { label: 'Kadapa Town', price: 'Rs. 3,500 to 4,500 / sq.yd', note: 'High-search micro market with schools and retail nearby.' },
  { label: 'Proddutur', price: 'Rs. 2,000 to 3,000 / sq.yd', note: 'Strong demand for family homes and plotted layouts.' },
  { label: 'Rajampet', price: 'Rs. 1,800 to 2,500 / sq.yd', note: 'Emerging buyer interest around civic growth corridors.' },
  { label: 'Jammalamadugu', price: 'Rs. 1,500 to 2,200 / sq.yd', note: 'Value-led options with improving road access.' },
];
const SERVICE_CARDS = [
  { title: 'Verified-first discovery', copy: 'Surface listings that feel trustworthy faster, then compare them across price bands and mandals.' },
  { title: 'Map-led shortlisting', copy: 'Move between cards and location context so site visits feel planned instead of scattered.' },
  { title: 'Seller-friendly publishing', copy: 'Give agents and owners a cleaner path to publish photo-rich inventory and respond to demand.' },
];
const BUYING_GUIDES = [
  { title: 'Ready to buy in Kadapa?', copy: 'Start with verified listings, compare asking rates and then validate records and road access before negotiation.' },
  { title: 'Looking for open plots?', copy: 'Filter by mandal, review area pricing and shortlist layouts with clearer utility and frontage context.' },
  { title: 'Commercial search checklist', copy: 'Compare visibility, footfall potential and nearby activity before you commit to a storefront or office site.' },
];
const EXPERIENCE_PILLARS = [
  {
    title: 'Shortlist faster',
    copy: 'Search, compare and map active listings from one place instead of jumping between static posts and broker forwards.',
    detail: 'Built for buyers who want less noise and clearer decisions.',
  },
  {
    title: 'Read the local market',
    copy: 'Use locality snapshots, verified counts and category flows to understand where demand is clustering.',
    detail: 'The homepage now acts more like a guided market dashboard.',
  },
  {
    title: 'Move from interest to visit',
    copy: 'Browse listings, switch to map mode and take a tighter shortlist into your next round of site visits.',
    detail: 'Useful for buyers, agents and seller-led discovery alike.',
  },
];
const BUYER_JOURNEYS = [
  {
    eyebrow: 'First home search',
    title: 'Compare ready homes with more confidence',
    copy: 'Focus on independent houses and apartments that already fit a practical family buying checklist.',
    points: ['Filter by budget bands', 'Check beds, baths and area at a glance', 'Keep map view for visit planning'],
    cta: '/search?type=HOUSE',
    label: 'Explore homes',
  },
  {
    eyebrow: 'Plot discovery',
    title: 'Scan plotted options across growth pockets',
    copy: 'Zero in on land inventory around Kadapa, Proddutur and Rajampet without losing the local price story.',
    points: ['Quick routes by mandal', 'Plot-specific price cues', 'Useful for investors and self-build buyers'],
    cta: '/search?type=PLOT',
    label: 'Explore plots',
  },
  {
    eyebrow: 'Business expansion',
    title: 'Evaluate commercial property with context',
    copy: 'Use listing details, locality cues and map placement to compare footfall potential and visibility.',
    points: ['Browse shops and offices', 'Compare micro-market pricing', 'Plan visits around catchment'],
    cta: '/search?type=COMMERCIAL',
    label: 'Explore commercial',
  },
];
const QUICK_START_LINKS = [
  {
    title: 'Under Rs. 25 Lakh',
    copy: 'Starter plots and budget-led discoveries across high-intent mandals.',
    to: '/search?maxPrice=2500000',
  },
  {
    title: 'Verified listings',
    copy: 'Start with stronger listing quality and a more confidence-first shortlist.',
    to: '/search',
  },
  {
    title: 'Map-led browsing',
    copy: 'Open the full search view and compare properties visually before you travel.',
    to: '/search',
  },
];

export default function HomePage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuthStore();
  const [viewMode, setViewMode] = useState('list');
  const [searchMode, setSearchMode] = useState('BUY');
  const [query, setQuery] = useState('');
  const [filters, setFilters] = useState({ mandal: '', maxPrice: '' });

  const activeMode = SEARCH_MODES.find((mode) => mode.id === searchMode) || SEARCH_MODES[0];
  const searchFilters = {
    mandal: filters.mandal,
    type: activeMode.type,
    minPrice: '',
    maxPrice: filters.maxPrice,
    page: 0,
    size: 8,
  };

  const { data: featured = [] } = useQuery({
    queryKey: ['featured'],
    queryFn: () => propertyApi.getFeatured().then((response) => response.data),
  });

  const { data: results, isLoading } = useQuery({
    queryKey: ['search', searchFilters],
    queryFn: () => propertyApi.search(searchFilters).then((response) => response.data),
  });

  const handleSearch = (event) => {
    event.preventDefault();
    const params = new URLSearchParams();
    if (query.trim()) params.set('q', query.trim());
    if (filters.mandal) params.set('mandal', filters.mandal);
    if (activeMode.type) params.set('type', activeMode.type);
    if (filters.maxPrice) params.set('maxPrice', filters.maxPrice);
    navigate(`/search?${params.toString()}`);
  };

  const liveListings = results?.content || [];
  const postPropertyTarget = isAuthenticated && user?.role !== 'BUYER'
    ? '/agent/add-property'
    : '/login';
  const summaryCards = [
    {
      value: `${results?.totalElements || liveListings.length || 0}+`,
      label: 'live opportunities',
      note: 'Homes, plots and commercial inventory refreshed from local supply.',
    },
    {
      value: `${featured.length || 0}+`,
      label: 'featured listings',
      note: 'Priority inventory with stronger presentation and better buyer visibility.',
    },
    {
      value: `${liveListings.filter((property) => property.verified).length}+`,
      label: 'verified listings',
      note: 'Useful for faster shortlisting and confident site-visit planning.',
    },
  ];
  const featuredPreview = featured.slice(0, 4);
  const categoryCards = [
    {
      title: 'Residential plots',
      subtitle: 'High-intent searches around Kadapa, Proddutur and Rajampet.',
      cta: '/search?type=PLOT',
      stat: 'Clear title focused demand',
    },
    {
      title: 'Family homes',
      subtitle: 'Independent houses and villas with room count, frontage and location context.',
      cta: '/search?type=HOUSE',
      stat: 'Shortlist by mandal and budget',
    },
    {
      title: 'Apartments',
      subtitle: 'Compact and mid-sized homes for urban buyers looking for convenience.',
      cta: '/search?type=FLAT',
      stat: 'Useful for first-time buyers',
    },
    {
      title: 'Commercial property',
      subtitle: 'Retail, office and income assets across growing local catchments.',
      cta: '/search?type=COMMERCIAL',
      stat: 'Compare footfall and pricing',
    },
  ];

  return (
    <div className="home-page">
      <section className="hero-shell">
        <div className="hero-section section">
          <div className="hero-copy">
            <span className="section-kicker">Kadapa property marketplace</span>
            <h1>Kadapa property search, rebuilt to feel faster, clearer and more premium.</h1>
            <p>
              Explore verified inventory, compare mandals, track local pricing signals and move from
              discovery to a site-visit shortlist with less friction.
            </p>

            <div className="hero-metrics">
              {summaryCards.map((card) => (
                <div key={card.label} className="hero-metric-card">
                  <strong>{card.value}</strong>
                  <span>{card.label}</span>
                </div>
              ))}
            </div>

            <div className="hero-insight-list">
              <div className="hero-insight-card">
                <strong>Buyer-first flow</strong>
                <span>Search, compare and shortlisting tools stay visible right from the homepage.</span>
              </div>
              <div className="hero-insight-card">
                <strong>Local market cues</strong>
                <span>Price bands and demand pockets help the experience feel more informed and less generic.</span>
              </div>
              <div className="hero-insight-card">
                <strong>Better next steps</strong>
                <span>Switch from browsing to map planning or property posting without breaking momentum.</span>
              </div>
            </div>

            <div className="hero-cta-row">
              <Link to="/search" className="btn-secondary">Browse all inventory</Link>
              <Link to={postPropertyTarget} className="btn-post">Post property</Link>
            </div>
          </div>

          <div className="hero-search-panel">
            <div className="search-mode-tabs">
              {SEARCH_MODES.map((mode) => (
                <button
                  key={mode.id}
                  type="button"
                  className={mode.id === searchMode ? 'active' : ''}
                  onClick={() => setSearchMode(mode.id)}
                >
                  {mode.label}
                </button>
              ))}
            </div>

            <div className="hero-search-copy">
              <h2>{activeMode.label} in Kadapa</h2>
              <p>{activeMode.hint}</p>
            </div>

            <form className="hero-search-form" onSubmit={handleSearch}>
              <div className="hero-search-grid">
                <label className="hero-field hero-field-keyword">
                  <span>Keyword</span>
                  <input
                    type="text"
                    value={query}
                    onChange={(event) => setQuery(event.target.value)}
                    placeholder={t('searchPlaceholder')}
                  />
                </label>

                <label className="hero-field">
                  <span>Mandal</span>
                  <select value={filters.mandal} onChange={(event) => setFilters((current) => ({ ...current, mandal: event.target.value }))}>
                    <option value="">All Mandals</option>
                    {MANDALS.map((mandal) => <option key={mandal} value={mandal}>{mandal}</option>)}
                  </select>
                </label>

                <label className="hero-field">
                  <span>Budget</span>
                  <select value={filters.maxPrice} onChange={(event) => setFilters((current) => ({ ...current, maxPrice: event.target.value }))}>
                    {BUDGET_OPTIONS.map((option) => (
                      <option key={option.label} value={option.value}>{option.label}</option>
                    ))}
                  </select>
                </label>
              </div>

              <div className="hero-form-actions">
                <button type="submit" className="btn-primary">Search properties</button>
                <Link to="/search" className="btn-secondary">Browse all listings</Link>
              </div>
            </form>

            <div className="popular-search-row">
              <span>Popular in Kadapa:</span>
              {MANDALS.slice(0, 4).map((mandal) => (
                <button
                  key={mandal}
                  type="button"
                  className="search-chip"
                  onClick={() => setFilters((current) => ({ ...current, mandal }))}
                >
                  {mandal}
                </button>
              ))}
            </div>

            <div className="hero-quick-links">
              {QUICK_START_LINKS.map((item) => (
                <Link key={item.title} to={item.to} className="quick-link-card">
                  <strong>{item.title}</strong>
                  <span>{item.copy}</span>
                </Link>
              ))}
            </div>
          </div>
        </div>
      </section>

      <section className="section trust-strip">
        {summaryCards.map((card) => (
          <div key={card.label} className="trust-card">
            <span className="trust-card-label">{card.label}</span>
            <strong>{card.value}</strong>
            <p>{card.note}</p>
          </div>
        ))}
      </section>

      <section className="section experience-strip">
        {EXPERIENCE_PILLARS.map((pillar) => (
          <article key={pillar.title} className="experience-card">
            <span className="section-kicker">Experience upgrade</span>
            <h3>{pillar.title}</h3>
            <p>{pillar.copy}</p>
            <small>{pillar.detail}</small>
          </article>
        ))}
      </section>

      {featuredPreview.length > 0 && (
        <section className="section">
          <div className="section-heading">
            <div>
              <span className="section-kicker">Featured inventory</span>
              <h2 className="section-title">Listings with stronger presentation and faster buyer attention</h2>
            </div>
            <Link to="/search" className="section-link">See all listings</Link>
          </div>
          <div className="cards-grid">
            {featuredPreview.map((property) => <PropertyCard key={property.id} property={property} />)}
          </div>
        </section>
      )}

      <section className="section journey-section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Start with intent</span>
            <h2 className="section-title">Choose the path that matches how you are buying today</h2>
          </div>
        </div>
        <div className="journey-grid">
          {BUYER_JOURNEYS.map((journey) => (
            <article key={journey.title} className="journey-card">
              <span className="journey-eyebrow">{journey.eyebrow}</span>
              <h3>{journey.title}</h3>
              <p>{journey.copy}</p>
              <div className="journey-points">
                {journey.points.map((point) => (
                  <span key={point}>{point}</span>
                ))}
              </div>
              <Link to={journey.cta} className="journey-link">{journey.label}</Link>
            </article>
          ))}
        </div>
      </section>

      <section className="section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Discover by need</span>
            <h2 className="section-title">Jump into the inventory type that matters most right now</h2>
          </div>
        </div>
        <div className="category-grid">
          {categoryCards.map((card) => (
            <Link key={card.title} to={card.cta} className="category-card">
              <span className="category-card-stat">{card.stat}</span>
              <h3>{card.title}</h3>
              <p>{card.subtitle}</p>
              <span className="category-card-link">Explore category</span>
            </Link>
          ))}
        </div>
      </section>

      <section className="section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Market overview</span>
            <h2 className="section-title">Locality snapshots that make the homepage feel more decision-ready</h2>
          </div>
        </div>
        <div className="stats-grid locality-grid">
          {LOCALITY_SNAPSHOTS.map((snapshot) => (
            <div key={snapshot.label} className="stat-card locality-card">
              <span className="stat-tag tag-rising">Demand</span>
              <h3>{snapshot.label}</h3>
              <p>{snapshot.price}</p>
              <small>{snapshot.note}</small>
            </div>
          ))}
        </div>
      </section>

      <section className="section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Fresh listings</span>
            <h2 className="section-title">Preview the active supply before you open the full search experience</h2>
          </div>
          <div className="view-toggle">
            <button type="button" className={viewMode === 'list' ? 'active' : ''} onClick={() => setViewMode('list')}>
              {t('listView')}
            </button>
            <button type="button" className={viewMode === 'map' ? 'active' : ''} onClick={() => setViewMode('map')}>
              {t('mapView')}
            </button>
          </div>
        </div>

        {isLoading ? (
          <div className="loading-grid">
            {[...Array(6)].map((_, index) => <div key={index} className="skeleton-card" />)}
          </div>
        ) : viewMode === 'list' ? (
          <div className="cards-grid">
            {liveListings.length > 0
              ? liveListings.map((property) => <PropertyCard key={property.id} property={property} />)
              : <p className="no-results">{t('noResults')}</p>
            }
          </div>
        ) : (
          <div className="map-card">
            <PropertyMap
              properties={liveListings}
              center={[14.4674, 79.3218]}
              zoom={12}
              height="600px"
              onPropertyClick={(property) => navigate(`/property/${property.id}`)}
            />
          </div>
        )}
      </section>

      <section className="section service-grid-section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Platform value</span>
            <h2 className="section-title">The supporting blocks that make property search feel complete</h2>
          </div>
        </div>
        <div className="service-grid">
          {SERVICE_CARDS.map((card) => (
            <div key={card.title} className="service-card">
              <h3>{card.title}</h3>
              <p>{card.copy}</p>
            </div>
          ))}
        </div>
      </section>

      <section className="section guide-grid-section">
        <div className="section-heading">
          <div>
            <span className="section-kicker">Buyer guidance</span>
            <h2 className="section-title">Helpful content blocks to make the landing page feel more like a real estate portal</h2>
          </div>
        </div>
        <div className="guide-grid">
          {BUYING_GUIDES.map((guide) => (
            <article key={guide.title} className="guide-card">
              <h3>{guide.title}</h3>
              <p>{guide.copy}</p>
            </article>
          ))}
        </div>
      </section>
    </div>
  );
}
