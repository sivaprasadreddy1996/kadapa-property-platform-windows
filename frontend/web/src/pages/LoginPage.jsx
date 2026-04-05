import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import toast from 'react-hot-toast';
import { authApi } from '../api';
import { useAuthStore } from '../store/authStore';

const ROLES = ['BUYER', 'SELLER', 'AGENT'];

export default function LoginPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const login = useAuthStore(s => s.login);

  const [step, setStep] = useState('MOBILE'); // MOBILE | OTP | ROLE
  const [mobile, setMobile] = useState('');
  const [otp, setOtp] = useState('');
  const [role, setRole] = useState('BUYER');
  const [name, setName] = useState('');
  const [loading, setLoading] = useState(false);
  const [isNewUser, setIsNewUser] = useState(false);
  const [countdown, setCountdown] = useState(0);

  const startCountdown = () => {
    setCountdown(30);
    const t = setInterval(() => setCountdown(c => { if (c <= 1) { clearInterval(t); return 0; } return c - 1; }), 1000);
  };

  const handleSendOtp = async () => {
    if (!/^[6-9]\d{9}$/.test(mobile)) {
      toast.error('Enter a valid 10-digit mobile number');
      return;
    }
    setLoading(true);
    try {
      const { data } = await authApi.sendOtp(mobile);
      if (data?.devOtp) {
        setOtp(data.devOtp);
      }
      setStep('OTP');
      startCountdown();
      toast.success(data?.devOtp ? `OTP sent. Dev OTP: ${data.devOtp}` : 'OTP sent!');
    } catch (e) {
      toast.error(e.response?.data?.message || 'Failed to send OTP');
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async () => {
    if (otp.length !== 6) { toast.error('Enter 6-digit OTP'); return; }
    setLoading(true);
    try {
      const { data } = await authApi.verifyOtp(mobile, otp, isNewUser ? role : undefined, isNewUser ? name : undefined);
      login(data.accessToken, data.refreshToken, { role: data.role, userId: data.userId });
      toast.success(t('loginSuccess'));
      navigate(data.role !== 'BUYER' ? '/agent/dashboard' : '/');
    } catch (e) {
      if (e.response?.status === 404) {
        setIsNewUser(true);
        setStep('ROLE');
      } else {
        toast.error(e.response?.data?.message || 'Invalid OTP');
      }
    } finally {
      setLoading(false);
    }
  };

  const handleRegister = async () => {
    if (!name.trim()) { toast.error('Enter your name'); return; }
    setLoading(true);
    try {
      const { data } = await authApi.verifyOtp(mobile, otp, role, name);
      login(data.accessToken, data.refreshToken, { role: data.role, userId: data.userId });
      toast.success('Welcome to Kadapa Property!');
      navigate(data.role !== 'BUYER' ? '/agent/dashboard' : '/');
    } catch (e) {
      toast.error(e.response?.data?.message || 'Registration failed');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <div className="auth-logo">
          <h1>Kadapa<span>Property</span></h1>
          <p>{t('kadapaDistrict')}</p>
        </div>

        {step === 'MOBILE' && (
          <div className="auth-step">
            <h2>{t('enterMobile')}</h2>
            <div className="input-group">
              <span className="input-prefix">+91</span>
              <input
                type="tel" maxLength={10} value={mobile}
                onChange={e => setMobile(e.target.value.replace(/\D/g, ''))}
                placeholder="9876543210" autoFocus
                onKeyDown={e => e.key === 'Enter' && handleSendOtp()}
              />
            </div>
            <button className="btn-primary" onClick={handleSendOtp} disabled={loading}>
              {loading ? t('loading') : t('sendOtp')}
            </button>
          </div>
        )}

        {step === 'OTP' && (
          <div className="auth-step">
            <h2>{t('enterOtp')}</h2>
            <p className="otp-hint">Sent to +91 {mobile}</p>
            <input
              type="number" maxLength={6} value={otp}
              onChange={e => setOtp(e.target.value.slice(0, 6))}
              placeholder="• • • • • •" className="otp-input" autoFocus
              onKeyDown={e => e.key === 'Enter' && handleVerifyOtp()}
            />
            <button className="btn-primary" onClick={handleVerifyOtp} disabled={loading}>
              {loading ? t('loading') : t('verifyOtp')}
            </button>
            <button className="btn-link" onClick={handleSendOtp} disabled={countdown > 0}>
              {countdown > 0 ? `Resend in ${countdown}s` : t('resendOtp')}
            </button>
            <button className="btn-link" onClick={() => setStep('MOBILE')}>← Change number</button>
          </div>
        )}

        {step === 'ROLE' && (
          <div className="auth-step">
            <h2>{t('iAmA')}</h2>
            <input
              type="text" value={name} onChange={e => setName(e.target.value)}
              placeholder="Your full name" className="text-input"
            />
            <div className="role-grid">
              {ROLES.map(r => (
                <button
                  key={r}
                  className={`role-btn ${role === r ? 'active' : ''}`}
                  onClick={() => setRole(r)}
                >
                  <span className="role-icon">
                    {r === 'BUYER' ? '🏠' : r === 'SELLER' ? '🏷️' : '🤝'}
                  </span>
                  {t(r.toLowerCase())}
                </button>
              ))}
            </div>
            <button className="btn-primary" onClick={handleRegister} disabled={loading}>
              {loading ? t('loading') : 'Create Account'}
            </button>
          </div>
        )}
      </div>
    </div>
  );
}
