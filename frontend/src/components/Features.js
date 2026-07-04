import { Zap, Shield, BarChart3, Clock, Globe, Sparkles } from 'lucide-react';

const features = [
  { icon: <Zap size={20} color="#f59e0b" />, name: 'Lightning Fast', desc: 'Sub-50ms redirects with multi-layer caching' },
  { icon: <Shield size={20} color="#10b981" />, name: 'Secure', desc: 'Rate limiting & input validation built-in' },
  { icon: <BarChart3 size={20} color="#3b82f6" />, name: 'Analytics', desc: 'Track clicks, countries, and referrers' },
  { icon: <Clock size={20} color="#8b5cf6" />, name: 'Custom Expiry', desc: 'Set links to expire from 7 days to 1 year' },
  { icon: <Globe size={20} color="#6366f1" />, name: 'Global CDN', desc: 'Geo-routed to the nearest data center' },
  { icon: <Sparkles size={20} color="#ec4899" />, name: 'Custom Aliases', desc: 'Create branded, memorable short links' },
];

const Features = () => (
  <div className="features-section">
    <p className="features-title">Why ShortLink?</p>
    <div className="features-grid">
      {features.map((f) => (
        <div key={f.name} className="feature-card">
          <div className="feature-icon">{f.icon}</div>
          <div className="feature-name">{f.name}</div>
          <div className="feature-desc">{f.desc}</div>
        </div>
      ))}
    </div>
  </div>
);

export default Features;
