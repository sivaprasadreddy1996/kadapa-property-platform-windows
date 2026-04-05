import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import { useAuthStore } from '../../store/authStore';
import i18n from '../../i18n';

export default function Navbar() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const location = useLocation();
  const { isAuthenticated, user, logout } = useAuthStore();
  const [menuOpen, setMenuOpen] = useState(false);
  const [userMenuOpen, setUserMenuOpen] = useState(false);
  const searchType = new URLSearchParams(location.search).get('type');

  const primaryLinks = [
    { to: '/', label: t('home'), active: location.pathname === '/' },
    { to: '/search', label: t('search'), active: location.pathname === '/search' && !searchType },
    { to: '/search?type=PLOT', label: 'Plots', active: location.pathname === '/search' && searchType === 'PLOT' },
    { to: '/search?type=COMMERCIAL', label: 'Commercial', active: location.pathname === '/search' && searchType === 'COMMERCIAL' },
  ];

  const toggleLang = () => {
    const next = i18n.language === 'en' ? 'te' : 'en';
    i18n.changeLanguage(next);
    localStorage.setItem('lang', next);
  };

  const closeMenus = () => {
    setMenuOpen(false);
    setUserMenuOpen(false);
  };

  useEffect(() => {
    closeMenus();
  }, [location.pathname, location.search]);

  const handleLogout = () => {
    logout();
    closeMenus();
    navigate('/');
  };

  const postPropertyTarget = isAuthenticated && user?.role !== 'BUYER'
    ? '/agent/add-property'
    : '/login';

  return (
    <header className="site-header">
      <div className="top-utility-bar">
        <div className="top-utility-inner">
          <div className="utility-links">
            <Link to="/search" onClick={closeMenus}>Buy</Link>
            <Link to="/search?type=HOUSE" onClick={closeMenus}>Homes</Link>
            <Link to="/search?type=PLOT" onClick={closeMenus}>Plots</Link>
            <Link to="/search?type=COMMERCIAL" onClick={closeMenus}>Commercial</Link>
          </div>
          <div className="utility-actions">
            <span className="utility-copy">Trusted property discovery for YSR Kadapa district</span>
            <button className="btn-lang" onClick={toggleLang} title="Toggle language" type="button">
              {i18n.language === 'en' ? 'TE' : 'EN'}
            </button>
          </div>
        </div>
      </div>

      <nav className="navbar">
        <Link to="/" className="nav-brand" onClick={closeMenus}>
          <span className="nav-brand-mark">KP</span>
          <span className="nav-brand-copy">
            Kadapa<span>Property</span>
            <small>Search. Compare. Shortlist.</small>
          </span>
        </Link>

        <div className={`nav-links ${menuOpen ? 'open' : ''}`}>
          {primaryLinks.map((link) => (
            <Link
              key={link.to}
              to={link.to}
              className={link.active ? 'active' : ''}
              onClick={closeMenus}
            >
              {link.label}
            </Link>
          ))}

          {isAuthenticated && (
            <Link to="/wishlist" onClick={closeMenus}>{t('wishlist')}</Link>
          )}
        </div>

        <div className="nav-actions">
          <Link to={postPropertyTarget} className="btn-post" onClick={closeMenus}>
            {isAuthenticated && user?.role !== 'BUYER' ? t('addProperty') : 'Post Property'}
          </Link>

          {isAuthenticated ? (
            <div className={`nav-user ${userMenuOpen ? 'open' : ''}`}>
              <button
                className="user-avatar"
                onClick={() => setUserMenuOpen((open) => !open)}
                type="button"
              >
                {user?.role?.[0] || 'U'}
              </button>
              <div className="user-dropdown">
                <span className="user-role">{user?.role || 'User'}</span>
                {user?.role && user.role !== 'BUYER' && (
                  <Link to="/agent/dashboard" onClick={closeMenus}>{t('myListings')}</Link>
                )}
                <Link to="/wishlist" onClick={closeMenus}>{t('wishlist')}</Link>
                <button type="button" onClick={handleLogout}>{t('logout')}</button>
              </div>
            </div>
          ) : (
            <Link to="/login" className="btn-login" onClick={closeMenus}>{t('login')}</Link>
          )}

          <button
            className="hamburger"
            type="button"
            onClick={() => setMenuOpen((open) => !open)}
          >
            {menuOpen ? 'Close' : 'Menu'}
          </button>
        </div>
      </nav>
    </header>
  );
}
