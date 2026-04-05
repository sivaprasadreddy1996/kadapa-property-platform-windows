import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import toast from 'react-hot-toast';
import { adminApi } from '../api';

export default function AdminLogin() {
  const navigate = useNavigate();
  const [mobile, setMobile] = useState('');
  const [otp, setOtp]       = useState('');
  const [step, setStep]     = useState('MOBILE');
  const [loading, setLoading] = useState(false);

  const sendOtp = async () => {
    if (!/^[6-9]\d{9}$/.test(mobile)) { toast.error('Enter valid 10-digit mobile'); return; }
    setLoading(true);
    try {
      await fetch('/api/v1/auth/otp/send', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ mobile })
      });
      setStep('OTP');
      toast.success('OTP sent! Check terminal for dev mode OTP.');
    } catch { toast.error('Failed to send OTP'); }
    finally { setLoading(false); }
  };

  const verify = async () => {
    setLoading(true);
    try {
      const { data } = await adminApi.login(mobile, otp);
      if (data.role !== 'ADMIN') { toast.error('Access denied. Admin only.'); return; }
      localStorage.setItem('adminToken', data.accessToken);
      localStorage.setItem('adminRole',  data.role);
      toast.success('Welcome, Admin!');
      navigate('/');
    } catch { toast.error('Invalid OTP or not an admin account'); }
    finally { setLoading(false); }
  };

  return (
    <div className="login-page">
      <div className="login-card">
        <h1>Kadapa<span>Admin</span></h1>
        <p>Property Platform Administration</p>

        {step === 'MOBILE' ? (
          <>
            <div className="input-row">
              <span className="prefix">+91</span>
              <input type="tel" maxLength={10} value={mobile}
                onChange={e => setMobile(e.target.value.replace(/\D/g,''))}
                placeholder="Admin mobile number" autoFocus
                onKeyDown={e => e.key === 'Enter' && sendOtp()} />
            </div>
            <button onClick={sendOtp} disabled={loading} className="btn-primary">
              {loading ? 'Sending...' : 'Send OTP'}
            </button>
          </>
        ) : (
          <>
            <p className="hint">OTP sent to +91 {mobile}</p>
            <input type="number" maxLength={6} value={otp}
              onChange={e => setOtp(e.target.value.slice(0,6))}
              placeholder="Enter 6-digit OTP" className="otp-input" autoFocus
              onKeyDown={e => e.key === 'Enter' && verify()} />
            <button onClick={verify} disabled={loading} className="btn-primary">
              {loading ? 'Verifying...' : 'Login'}
            </button>
            <button onClick={() => setStep('MOBILE')} className="btn-link">← Change number</button>
          </>
        )}
      </div>
    </div>
  );
}
