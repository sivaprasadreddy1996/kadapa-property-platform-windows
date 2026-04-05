import React, { useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { useTranslation } from 'react-i18next';
import { propertyApi } from '../api';
import PropertyCard from '../components/property/PropertyCard';
import PropertyMap from '../components/map/PropertyMap';

const TYPES = ['', 'PLOT', 'HOUSE', 'FLAT', 'COMMERCIAL', 'FARM', 'VILLA'];
const MANDALS = ['', 'Kadapa', 'Proddutur', 'Jammalamadugu', 'Rajampet', 'Badvel', 'Mydukur', 'Pulivendula'];
const SORT_OPTIONS = ['Newest', 'Price: Low to High', 'Price: High to Low', 'Most Viewed'];

export default function SearchPage() {
  const { t } = useTranslation();
  const [searchParams] = useSearchParams();
  const [viewMode, setViewMode] = useState('list');
  const [sortBy, setSortBy] = useState(SORT_OPTIONS[0]);
  const [keyword, setKeyword] = useState(searchParams.get('q') || '');
  const [filters, setFilters] = useState({
    type: searchParams.get('type') || '',
    mandal: searchParams.get('mandal') || '',
    minPrice: '',
    maxPrice: searchParams.get('maxPrice') || '',
    page: 0,
    size: 20,
  });

  const set = (key, value) => setFilters((current) => ({ ...current, [key]: value, page: 0 }));

  const { data, isLoading } = useQuery({
    queryKey: ['search', filters],
    queryFn: () => propertyApi.search(filters).then((response) => response.data),
  });

  let properties = [...(data?.content || [])];
  const total = data?.totalElements || 0;
  const normalizedKeyword = keyword.trim().toLowerCase();

  if (normalizedKeyword) {
    properties = properties.filter((property) => {
      const searchableText = [
        property.title,
        property.area,
        property.mandal,
        property.landmark,
        property.type,
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      return searchableText.includes(normalizedKeyword);
    });
  }

  if (sortBy === 'Price: Low to High') {
    properties.sort((left, right) => Number(left.price || 0) - Number(right.price || 0));
  } else if (sortBy === 'Price: High to Low') {
    properties.sort((left, right) => Number(right.price || 0) - Number(left.price || 0));
  } else if (sortBy === 'Most Viewed') {
    properties.sort((left, right) => Number(right.viewsCount || 0) - Number(left.viewsCount || 0));
  }

  const activeChips = [
    normalizedKeyword ? `Keyword: ${keyword}` : null,
    filters.type ? `Type: ${filters.type}` : null,
    filters.mandal ? `Mandal: ${filters.mandal}` : null,
    filters.minPrice ? `Min: Rs. ${Number(filters.minPrice).toLocaleString('en-IN')}` : null,
    filters.maxPrice ? `Max: Rs. ${Number(filters.maxPrice).toLocaleString('en-IN')}` : null,
  ].filter(Boolean);

  return (
    <div className="search-page">
      <aside className="filter-panel">
        <div className="filter-panel-header">
          <span className="section-kicker">Refine search</span>
          <h3>Filters</h3>
        </div>

        <div className="filter-group">
          <label>Search within results</label>
          <input
            type="text"
            placeholder={t('searchPlaceholder')}
            value={keyword}
            onChange={(event) => setKeyword(event.target.value)}
          />
        </div>

        <div className="filter-group">
          <label>{t('propertyType')}</label>
          <select value={filters.type} onChange={(event) => set('type', event.target.value)}>
            <option value="">All Types</option>
            {TYPES.slice(1).map((type) => <option key={type} value={type}>{type}</option>)}
          </select>
        </div>

        <div className="filter-group">
          <label>{t('mandal')}</label>
          <select value={filters.mandal} onChange={(event) => set('mandal', event.target.value)}>
            <option value="">All Mandals</option>
            {MANDALS.slice(1).map((mandal) => <option key={mandal} value={mandal}>{mandal}</option>)}
          </select>
        </div>

        <div className="filter-group">
          <label>Price Range (Rs.)</label>
          <input
            type="number"
            placeholder="Min price"
            value={filters.minPrice}
            onChange={(event) => set('minPrice', event.target.value)}
          />
          <input
            type="number"
            placeholder="Max price"
            value={filters.maxPrice}
            onChange={(event) => set('maxPrice', event.target.value)}
          />
        </div>

        <div className="budget-chip-list">
          {[
            { label: 'Up to 25L', value: '2500000' },
            { label: 'Up to 50L', value: '5000000' },
            { label: 'Up to 1Cr', value: '10000000' },
          ].map((chip) => (
            <button
              key={chip.label}
              type="button"
              className={filters.maxPrice === chip.value ? 'active' : ''}
              onClick={() => set('maxPrice', filters.maxPrice === chip.value ? '' : chip.value)}
            >
              {chip.label}
            </button>
          ))}
        </div>

        <button
          className="btn-secondary btn-full"
          onClick={() => {
            setKeyword(searchParams.get('q') || '');
            setFilters({ type: '', mandal: '', minPrice: '', maxPrice: '', page: 0, size: 20 });
          }}
          type="button"
        >
          Clear Filters
        </button>
      </aside>

      <div className="search-results">
        <div className="results-hero-card">
          <span className="section-kicker">Search results</span>
          <div className="results-hero-row">
            <div>
              <h1>{normalizedKeyword ? `Results for "${keyword}"` : 'Properties in Kadapa district'}</h1>
              <p>
                {normalizedKeyword ? properties.length : total} matching options with portal-style
                filters, sorting and map exploration.
              </p>
            </div>
            <div className="results-actions">
              <label className="sort-select">
                <span>Sort by</span>
                <select value={sortBy} onChange={(event) => setSortBy(event.target.value)}>
                  {SORT_OPTIONS.map((option) => <option key={option} value={option}>{option}</option>)}
                </select>
              </label>
              <div className="view-toggle">
                <button type="button" className={viewMode === 'list' ? 'active' : ''} onClick={() => setViewMode('list')}>List</button>
                <button type="button" className={viewMode === 'map' ? 'active' : ''} onClick={() => setViewMode('map')}>Map</button>
              </div>
            </div>
          </div>

          {activeChips.length > 0 && (
            <div className="results-chip-row">
              {activeChips.map((chip) => (
                <span key={chip} className="result-chip">{chip}</span>
              ))}
            </div>
          )}
        </div>

        <div className="results-header">
          <span>{normalizedKeyword ? properties.length : total} properties found</span>
          <span className="results-subcopy">Compare pricing, location and listing quality at a glance.</span>
        </div>

        {isLoading ? (
          <div className="loading-grid">
            {[...Array(6)].map((_, index) => <div key={index} className="skeleton-card" />)}
          </div>
        ) : viewMode === 'list' ? (
          <>
            <div className="listing-stack">
              {properties.length > 0
                ? properties.map((property) => <PropertyCard key={property.id} property={property} layout="horizontal" />)
                : <div className="empty-state"><p>{t('noResults')}</p></div>
              }
            </div>
            {data?.totalPages > 1 && (
              <div className="pagination">
                <button
                  disabled={filters.page === 0}
                  onClick={() => setFilters((current) => ({ ...current, page: current.page - 1 }))}
                  type="button"
                >
                  Prev
                </button>
                <span>Page {filters.page + 1} of {data.totalPages}</span>
                <button
                  disabled={filters.page >= data.totalPages - 1}
                  onClick={() => setFilters((current) => ({ ...current, page: current.page + 1 }))}
                  type="button"
                >
                  Next
                </button>
              </div>
            )}
          </>
        ) : (
          <div className="map-card map-card--results">
            <PropertyMap properties={properties} center={[14.4674, 79.3218]} zoom={12} height="70vh" />
          </div>
        )}
      </div>
    </div>
  );
}
