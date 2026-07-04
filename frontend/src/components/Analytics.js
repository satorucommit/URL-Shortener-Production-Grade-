import { useState } from 'react';
import axios from 'axios';
import toast from 'react-hot-toast';
import { BarChart3, TrendingUp, Globe, Calendar, MapPin, Clock, Search } from 'lucide-react';

const Analytics = () => {
  const [shortCode, setShortCode] = useState('');
  const [loading, setLoading] = useState(false);
  const [data, setData] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!shortCode.trim()) return toast.error('Enter a short code');
    setLoading(true);
    try {
      const res = await axios.get(`/api/analytics/${shortCode.trim()}`);
      setData(res.data);
      toast.success('Analytics loaded');
    } catch (err) {
      toast.error(err.response?.status === 404 ? 'Short code not found' : 'Failed to load analytics');
      setData(null);
    } finally {
      setLoading(false);
    }
  };

  const maxClicks = data ? Math.max(...Object.values(data.clicksByCountry || {}), 1) : 1;
  const maxDateClicks = data ? Math.max(...Object.values(data.clicksByDate || {}), 1) : 1;

  return (
    <>
      <div className="card">
        <div className="card-header">
          <h2>Link Analytics</h2>
          <p>Enter a short code to view click statistics</p>
        </div>
        <form onSubmit={handleSubmit}>
          <div className="form-group" style={{ marginBottom: 12 }}>
            <label htmlFor="code-input">Short code</label>
            <div className="input-wrap">
              <span className="input-icon"><Search size={16} /></span>
              <input
                id="code-input"
                type="text"
                className="has-icon"
                value={shortCode}
                onChange={(e) => setShortCode(e.target.value)}
                placeholder="e.g. abc123X"
                disabled={loading}
              />
            </div>
          </div>
          <button type="submit" className="btn btn-primary" disabled={loading}>
            {loading ? <><div className="spinner" /><span>Loading…</span></> : <><BarChart3 size={16} /><span>View Analytics</span></>}
          </button>
        </form>
      </div>

      {data && (
        <div className="fade-up">
          {/* Stats */}
          <div className="stat-grid">
            <div className="stat-card">
              <div className="stat-icon blue"><TrendingUp size={18} /></div>
              <div className="stat-label">Total Clicks</div>
              <div className="stat-value">{data.totalClicks.toLocaleString()}</div>
            </div>
            <div className="stat-card">
              <div className="stat-icon green"><Globe size={18} /></div>
              <div className="stat-label">Countries</div>
              <div className="stat-value">{Object.keys(data.clicksByCountry || {}).length}</div>
            </div>
            <div className="stat-card">
              <div className="stat-icon purple"><Calendar size={18} /></div>
              <div className="stat-label">Days Active</div>
              <div className="stat-value">{Object.keys(data.clicksByDate || {}).length}</div>
            </div>
          </div>

          {/* URL Info */}
          <div className="info-section">
            <div className="section-title"><Globe size={16} />Link Info</div>
            <div className="info-row">
              <div className="info-key">Short code</div>
              <div className="info-val mono">{data.shortCode}</div>
            </div>
            <div className="info-row">
              <div className="info-key">Original URL</div>
              <div className="info-val">{data.originalUrl}</div>
            </div>
            <div className="info-row">
              <div className="info-key">Created</div>
              <div className="info-val">{new Date(data.createdAt).toLocaleString('en-US', { year: 'numeric', month: 'long', day: 'numeric', hour: '2-digit', minute: '2-digit' })}</div>
            </div>
          </div>

          {/* By Country */}
          {data.clicksByCountry && Object.keys(data.clicksByCountry).length > 0 && (
            <div className="info-section">
              <div className="section-title"><MapPin size={16} />Clicks by Country</div>
              {Object.entries(data.clicksByCountry)
                .sort(([, a], [, b]) => b - a)
                .map(([country, clicks]) => (
                  <div key={country} className="bar-row">
                    <div className="bar-flag">{country.substring(0, 2)}</div>
                    <div className="bar-label">{country}</div>
                    <div className="bar-track">
                      <div className="bar-fill" style={{ width: `${(clicks / maxClicks) * 100}%` }} />
                    </div>
                    <div className="bar-count">{clicks}</div>
                  </div>
                ))}
            </div>
          )}

          {/* By Date */}
          {data.clicksByDate && Object.keys(data.clicksByDate).length > 0 && (
            <div className="info-section">
              <div className="section-title"><Calendar size={16} />Clicks by Date</div>
              {Object.entries(data.clicksByDate)
                .sort(([a], [b]) => new Date(b) - new Date(a))
                .map(([date, clicks]) => (
                  <div key={date} className="bar-row">
                    <div className="bar-label">
                      {new Date(date).toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })}
                    </div>
                    <div className="bar-track">
                      <div className="bar-fill" style={{ width: `${(clicks / maxDateClicks) * 100}%` }} />
                    </div>
                    <div className="bar-count">{clicks}</div>
                  </div>
                ))}
            </div>
          )}

          {/* Recent Clicks */}
          {data.recentClicks && data.recentClicks.length > 0 && (
            <div className="info-section">
              <div className="section-title"><Clock size={16} />Recent Clicks</div>
              {data.recentClicks.map((click, i) => (
                <div key={i} className="click-row">
                  <div className="click-left">
                    <div className="click-avatar">{click.country.substring(0, 2)}</div>
                    <div>
                      <div className="click-country">{click.country}</div>
                      <div className="click-ip">{click.ipAddress}</div>
                    </div>
                  </div>
                  <div className="click-time">
                    {new Date(click.timestamp).toLocaleString('en-US', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      )}
    </>
  );
};

export default Analytics;
