import React, { useState, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import toast from 'react-hot-toast';
import { propertyApi, mediaApi } from '../api';

const STEPS = ['Basic Info', 'Location', 'Photos & Docs', 'Review & Submit'];
const TYPES = ['PLOT', 'HOUSE', 'FLAT', 'COMMERCIAL', 'FARM', 'VILLA', 'AGRICULTURAL'];
const MANDALS = ['Kadapa', 'Proddutur', 'Jammalamadugu', 'Rajampet', 'Badvel', 'Mydukur', 'Pulivendula', 'Porumamilla', 'Rajupalem'];
const FACING = ['East', 'West', 'North', 'South', 'North-East', 'North-West', 'South-East', 'South-West'];

export default function AddPropertyPage() {
  const { t } = useTranslation();
  const navigate = useNavigate();
  const [step, setStep] = useState(0);
  const [loading, setLoading] = useState(false);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [createdPropertyId, setCreatedPropertyId] = useState(null);
  const fileInputRef = useRef();

  const [form, setForm] = useState({
    title: '', description: '', type: 'PLOT', price: '',
    areaSqyd: '', bedrooms: 0, bathrooms: 0, isFurnished: false,
    facingDirection: 'East', reraNumber: '', dharaniPattaNumber: '',
    amenities: '', address: '', landmark: '', area: '',
    mandal: 'Kadapa', district: 'YSR Kadapa', pincode: '',
    latitude: '', longitude: '',
  });
  const [photos, setPhotos] = useState([]);
  const [previews, setPreviews] = useState([]);

  const set = (k, v) => setForm(f => ({ ...f, [k]: v }));

  const handlePhotoPick = (e) => {
    const files = Array.from(e.target.files);
    setPhotos(prev => [...prev, ...files].slice(0, 20));
    const newPreviews = files.map(f => URL.createObjectURL(f));
    setPreviews(prev => [...prev, ...newPreviews].slice(0, 20));
  };

  const detectLocation = () => {
    if (!navigator.geolocation) { toast.error('GPS not available'); return; }
    navigator.geolocation.getCurrentPosition(
      pos => {
        set('latitude', pos.coords.latitude.toFixed(6));
        set('longitude', pos.coords.longitude.toFixed(6));
        toast.success('Location captured!');
      },
      () => toast.error('Could not get location. Please enter manually.')
    );
  };

  const handleSubmit = async () => {
    setLoading(true);
    try {
      const payload = {
        ...form,
        furnished: form.isFurnished,
        price: parseFloat(form.price),
        areaSqyd: parseFloat(form.areaSqyd) || null,
        latitude: parseFloat(form.latitude),
        longitude: parseFloat(form.longitude),
        bedrooms: parseInt(form.bedrooms),
        bathrooms: parseInt(form.bathrooms),
      };
      delete payload.isFurnished;

      // Step 1: create property record
      const { data: property } = await propertyApi.create(payload);
      setCreatedPropertyId(property.id);

      // Step 2: upload photos if any
      if (photos.length > 0) {
        toast.loading('Uploading photos...');
        const { data: mediaResult } = await mediaApi.uploadPhotos(
          property.id, photos, setUploadProgress
        );
        // Update property with CDN URLs
        const urls = mediaResult.uploaded;
        if (urls.length > 0) {
          await propertyApi.update(property.id, {
            thumbnailUrl: urls[0],
            mediaUrls: JSON.stringify(urls),
          });
        }
        toast.dismiss();
      }

      toast.success('Property listed successfully! Pending review.');
      navigate('/agent/dashboard');
    } catch (e) {
      toast.error(e.response?.data?.message || 'Failed to create listing');
    } finally {
      setLoading(false);
    }
  };

  const isStepValid = () => {
    if (step === 0) return form.title && form.type && form.price;
    if (step === 1) return form.address && form.area && form.mandal && form.latitude && form.longitude;
    return true;
  };

  return (
    <div className="add-property-page">
      {/* Progress steps */}
      <div className="wizard-steps">
        {STEPS.map((s, i) => (
          <div key={s} className={`wizard-step ${i === step ? 'active' : i < step ? 'done' : ''}`}>
            <div className="step-circle">{i < step ? '✓' : i + 1}</div>
            <span>{s}</span>
          </div>
        ))}
      </div>

      <div className="wizard-body">

        {/* STEP 0 — Basic Info */}
        {step === 0 && (
          <div className="step-content">
            <h2>Basic Information</h2>
            <div className="form-group">
              <label>Property Title *</label>
              <input value={form.title} onChange={e => set('title', e.target.value)}
                placeholder="e.g. 200 sq.yd Plot in Gandhinagar, Kadapa" />
            </div>
            <div className="form-row">
              <div className="form-group">
                <label>Property Type *</label>
                <select value={form.type} onChange={e => set('type', e.target.value)}>
                  {TYPES.map(tp => <option key={tp} value={tp}>{tp}</option>)}
                </select>
              </div>
              <div className="form-group">
                <label>Price (₹) *</label>
                <input type="number" value={form.price} onChange={e => set('price', e.target.value)}
                  placeholder="e.g. 2500000" />
              </div>
            </div>
            <div className="form-row">
              <div className="form-group">
                <label>Area (sq.yd)</label>
                <input type="number" value={form.areaSqyd} onChange={e => set('areaSqyd', e.target.value)}
                  placeholder="e.g. 200" />
              </div>
              <div className="form-group">
                <label>Facing Direction</label>
                <select value={form.facingDirection} onChange={e => set('facingDirection', e.target.value)}>
                  {FACING.map(f => <option key={f} value={f}>{f}</option>)}
                </select>
              </div>
            </div>
            {['HOUSE', 'FLAT', 'VILLA'].includes(form.type) && (
              <div className="form-row">
                <div className="form-group">
                  <label>Bedrooms</label>
                  <input type="number" min="0" max="10" value={form.bedrooms}
                    onChange={e => set('bedrooms', e.target.value)} />
                </div>
                <div className="form-group">
                  <label>Bathrooms</label>
                  <input type="number" min="0" max="10" value={form.bathrooms}
                    onChange={e => set('bathrooms', e.target.value)} />
                </div>
              </div>
            )}
            <div className="form-group">
              <label>RERA Number (if applicable)</label>
              <input value={form.reraNumber} onChange={e => set('reraNumber', e.target.value)}
                placeholder="AP/RERA/..." />
            </div>
            <div className="form-group">
              <label>Dharani Patta Number</label>
              <input value={form.dharaniPattaNumber} onChange={e => set('dharaniPattaNumber', e.target.value)}
                placeholder="Patta / survey number" />
            </div>
            <div className="form-group">
              <label>Description</label>
              <textarea value={form.description} onChange={e => set('description', e.target.value)}
                rows={4} placeholder="Describe the property..." />
            </div>
          </div>
        )}

        {/* STEP 1 — Location */}
        {step === 1 && (
          <div className="step-content">
            <h2>Location Details</h2>
            <div className="form-group">
              <label>Full Address *</label>
              <textarea value={form.address} onChange={e => set('address', e.target.value)}
                rows={2} placeholder="Door no, street, area..." />
            </div>
            <div className="form-row">
              <div className="form-group">
                <label>Landmark</label>
                <input value={form.landmark} onChange={e => set('landmark', e.target.value)}
                  placeholder="e.g. Near Collectorate" />
              </div>
              <div className="form-group">
                <label>Area / Colony *</label>
                <input value={form.area} onChange={e => set('area', e.target.value)}
                  placeholder="e.g. Gandhinagar" />
              </div>
            </div>
            <div className="form-row">
              <div className="form-group">
                <label>Mandal *</label>
                <select value={form.mandal} onChange={e => set('mandal', e.target.value)}>
                  {MANDALS.map(m => <option key={m} value={m}>{m}</option>)}
                </select>
              </div>
              <div className="form-group">
                <label>Pincode</label>
                <input value={form.pincode} onChange={e => set('pincode', e.target.value)}
                  placeholder="e.g. 516001" maxLength={6} />
              </div>
            </div>

            <div className="location-capture">
              <h3>GPS Coordinates *</h3>
              <button type="button" className="btn-secondary" onClick={detectLocation}>
                📍 Capture Current Location
              </button>
              <span className="or-divider">or enter manually</span>
              <div className="form-row">
                <div className="form-group">
                  <label>Latitude</label>
                  <input type="number" step="0.000001" value={form.latitude}
                    onChange={e => set('latitude', e.target.value)}
                    placeholder="e.g. 14.4674" />
                </div>
                <div className="form-group">
                  <label>Longitude</label>
                  <input type="number" step="0.000001" value={form.longitude}
                    onChange={e => set('longitude', e.target.value)}
                    placeholder="e.g. 79.3218" />
                </div>
              </div>
              {form.latitude && form.longitude && (
                <p className="gps-confirm">
                  ✓ GPS set: {form.latitude}, {form.longitude}
                </p>
              )}
            </div>
          </div>
        )}

        {/* STEP 2 — Photos */}
        {step === 2 && (
          <div className="step-content">
            <h2>Photos & Documents</h2>
            <div className="upload-zone" onClick={() => fileInputRef.current?.click()}>
              <input ref={fileInputRef} type="file" multiple accept="image/*"
                onChange={handlePhotoPick} style={{ display: 'none' }} />
              <div className="upload-icon">📷</div>
              <p>Click to add photos (max 20)</p>
              <span className="upload-hint">JPG, PNG, WebP — each under 20MB</span>
            </div>

            {previews.length > 0 && (
              <div className="photo-previews">
                {previews.map((url, i) => (
                  <div key={i} className="preview-item">
                    <img src={url} alt={`Photo ${i + 1}`} />
                    {i === 0 && <span className="thumb-label">Thumbnail</span>}
                    <button className="remove-photo"
                      onClick={() => {
                        setPhotos(p => p.filter((_, j) => j !== i));
                        setPreviews(p => p.filter((_, j) => j !== i));
                      }}>✕</button>
                  </div>
                ))}
              </div>
            )}

            {uploadProgress > 0 && uploadProgress < 100 && (
              <div className="upload-progress">
                <div className="progress-bar" style={{ width: `${uploadProgress}%` }} />
                <span>{uploadProgress}%</span>
              </div>
            )}
          </div>
        )}

        {/* STEP 3 — Review */}
        {step === 3 && (
          <div className="step-content">
            <h2>Review & Submit</h2>
            <div className="review-summary">
              <div className="review-row"><label>Title</label><span>{form.title}</span></div>
              <div className="review-row"><label>Type</label><span>{form.type}</span></div>
              <div className="review-row"><label>Price</label>
                <span>₹{Number(form.price).toLocaleString('en-IN')}</span></div>
              {form.areaSqyd && <div className="review-row"><label>Area</label><span>{form.areaSqyd} sq.yd</span></div>}
              <div className="review-row"><label>Mandal</label><span>{form.mandal}</span></div>
              <div className="review-row"><label>Address</label><span>{form.address}</span></div>
              <div className="review-row"><label>GPS</label>
                <span>{form.latitude}, {form.longitude}</span></div>
              <div className="review-row"><label>Photos</label><span>{photos.length} selected</span></div>
            </div>
            <p className="review-note">
              ℹ️ Your listing will be reviewed within 24 hours and then go live on the platform.
            </p>
          </div>
        )}
      </div>

      {/* Navigation */}
      <div className="wizard-nav">
        {step > 0 && (
          <button className="btn-secondary" onClick={() => setStep(s => s - 1)}>
            ← {t('back')}
          </button>
        )}
        {step < STEPS.length - 1 ? (
          <button className="btn-primary" onClick={() => setStep(s => s + 1)} disabled={!isStepValid()}>
            {t('next')} →
          </button>
        ) : (
          <button className="btn-primary btn-submit" onClick={handleSubmit} disabled={loading}>
            {loading ? `Uploading... ${uploadProgress > 0 ? uploadProgress + '%' : ''}` : '🏠 Submit Listing'}
          </button>
        )}
      </div>
    </div>
  );
}
