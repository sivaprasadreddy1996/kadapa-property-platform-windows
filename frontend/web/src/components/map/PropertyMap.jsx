import React, { useEffect } from 'react';
import { MapContainer, TileLayer, Marker, Popup, Circle, useMap } from 'react-leaflet';
import L from 'leaflet';
import markerIcon2x from 'leaflet/dist/images/marker-icon-2x.png';
import markerIcon from 'leaflet/dist/images/marker-icon.png';
import markerShadow from 'leaflet/dist/images/marker-shadow.png';
import 'leaflet/dist/leaflet.css';

delete L.Icon.Default.prototype._getIconUrl;
L.Icon.Default.mergeOptions({
  iconRetinaUrl: markerIcon2x,
  iconUrl: markerIcon,
  shadowUrl: markerShadow,
});

const featuredIcon = new L.DivIcon({
  html: '<div style="background:#1c9b68;color:white;padding:4px 8px;border-radius:12px;font-size:11px;font-weight:600;white-space:nowrap;box-shadow:0 2px 8px rgba(0,0,0,0.3)">Featured</div>',
  className: '',
  iconAnchor: [30, 10],
});

const priceIcon = (price) => {
  const label = price >= 10000000
    ? `Rs. ${(price / 10000000).toFixed(1)}Cr`
    : `Rs. ${(price / 100000).toFixed(0)}L`;
  return new L.DivIcon({
    html: `<div style="background:#0f6fff;color:white;padding:3px 7px;border-radius:10px;font-size:11px;font-weight:600;white-space:nowrap;box-shadow:0 2px 6px rgba(0,0,0,0.25)">${label}</div>`,
    className: '',
    iconAnchor: [20, 10],
  });
};

function RecenterMap({ center }) {
  const map = useMap();
  useEffect(() => {
    if (center) map.setView(center, 14);
  }, [center, map]);
  return null;
}

export default function PropertyMap({
  properties = [],
  center = [14.4674, 79.3218],
  zoom = 13,
  height = '500px',
  userLocation = null,
  onPropertyClick,
}) {
  const formatPrice = (amount) => {
    const numericValue = Number(amount);
    if (numericValue >= 10000000) return `Rs. ${(numericValue / 10000000).toFixed(2)} Cr`;
    if (numericValue >= 100000) return `Rs. ${(numericValue / 100000).toFixed(2)} L`;
    return `Rs. ${numericValue.toLocaleString('en-IN')}`;
  };

  const validProperties = properties.filter((property) => property.latitude && property.longitude);

  return (
    <MapContainer
      center={center}
      zoom={zoom}
      style={{ height, width: '100%', borderRadius: '12px' }}
      scrollWheelZoom={true}
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a>'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
        maxZoom={19}
      />

      <RecenterMap center={center} />

      {userLocation && (
        <Circle
          center={userLocation}
          radius={500}
          pathOptions={{ fillColor: '#0f6fff', fillOpacity: 0.15, color: '#0f6fff', weight: 1 }}
        />
      )}

      {validProperties.map((property) => (
        <Marker
          key={property.id}
          position={[property.latitude, property.longitude]}
          icon={property.featured ? featuredIcon : priceIcon(property.price)}
          eventHandlers={{ click: () => onPropertyClick && onPropertyClick(property) }}
        >
          <Popup maxWidth={220}>
            <div style={{ padding: '4px' }}>
              <img
                src={property.thumbnailUrl || '/placeholder-property.svg'}
                alt={property.title}
                style={{ width: '100%', height: 100, objectFit: 'cover', borderRadius: 6, marginBottom: 6 }}
              />
              <strong style={{ fontSize: 13 }}>{property.title}</strong><br />
              <span style={{ color: '#185FA5', fontWeight: 600 }}>{formatPrice(property.price)}</span>
              {property.areaSqyd && <span style={{ fontSize: 12, color: '#666' }}> | {property.areaSqyd} sq.yd</span>}<br />
              <span style={{ fontSize: 12, color: '#888' }}>{property.area}, {property.mandal}</span><br />
              <a href={`/property/${property.id}`} style={{ fontSize: 12, color: '#185FA5' }}>View details</a>
            </div>
          </Popup>
        </Marker>
      ))}
    </MapContainer>
  );
}
