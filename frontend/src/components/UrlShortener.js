import { useState } from 'react';
import axios from 'axios';
import toast from 'react-hot-toast';
import { Link2, Copy, Check, ExternalLink } from 'lucide-react';

const UrlShortener = () => {
  const [url, setUrl] = useState('');
  const [customAlias, setCustomAlias] = useState('');
  const [expiryDays, setExpiryDays] = useState('365');
  const [loading, setLoading] = useState(false);
  const [result, setResult] = useState(null);
  const [copied, setCopied] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!url) return toast.error('Please enter a URL');
    if (!url.startsWith('http://') && !url.startsWith('https://'))
      return toast.error('URL must start with http:// or https://');

    setLoading(true);
    try {
      const { data } = await axios.post('/api/shorten', {
        url,
        customAlias: customAlias || undefined,
        expiryDays: parseInt(expiryDays),
      });
      setResult(data);
      toast.success('URL shortened!');
    } catch (err) {
      toast.error(err.response?.data?.message || 'Failed to shorten URL');
    } finally {
      setLoading(false);
    }
  };

  const copy = () => {
    navigator.clipboard.writeText(result.shortUrl);
    setCopied(true);
    toast.success('Copied!');
    setTimeout(() => setCopied(false), 2000);
  };

  const reset = () => { setUrl(''); setCustomAlias(''); setExpiryDays('365'); setResult(null); setCopied(false); };

  return (
    <>
      <div className="card">
        <div className="card-header">
          <h2>Shorten a URL</h2>
          <p>Paste your long link and get a short one instantly</p>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label htmlFor="url-input">Destination URL</label>
            <div className="input-wrap">
              <span className="input-icon"><Link2 size={16} /></span>
              <input
                id="url-input"
                type="text"
                className="has-icon"
                value={url}
                onChange={(e) => setUrl(e.target.value)}
                placeholder="https://example.com/very/long/url"
                disabled={loading}
              />
            </div>
          </div>

          <div className="form-row">
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label htmlFor="alias-input">Custom Alias <span style={{ fontWeight: 400, textTransform: 'none', letterSpacing: 0 }}>(optional)</span></label>
              <input
                id="alias-input"
                type="text"
                value={customAlias}
                onChange={(e) => setCustomAlias(e.target.value)}
                placeholder="my-link"
                disabled={loading}
              />
            </div>
            <div className="form-group" style={{ marginBottom: 0 }}>
              <label htmlFor="expiry-select">Expires after</label>
              <select
                id="expiry-select"
                value={expiryDays}
                onChange={(e) => setExpiryDays(e.target.value)}
                disabled={loading}
              >
                <option value="7">7 days</option>
                <option value="30">30 days</option>
                <option value="90">90 days</option>
                <option value="180">180 days</option>
                <option value="365">1 year</option>
              </select>
            </div>
          </div>

          <button type="submit" className="btn btn-primary" disabled={loading} style={{ marginTop: 20 }}>
            {loading ? <><div className="spinner" /><span>Shortening…</span></> : <><Link2 size={16} /><span>Shorten URL</span></>}
          </button>
        </form>
      </div>

      {result && (
        <div className="card fade-up">
          <div className="success-header">
            <span className="success-title">
              <Check size={18} />
              Link created
            </span>
            <button className="btn btn-ghost" onClick={reset}>New link</button>
          </div>

          <div className="result-box">
            <div className="result-label">Your short URL</div>
            <div className="result-url-row">
              <input className="result-url-input" type="text" value={result.shortUrl} readOnly />
              <button className={`btn btn-icon ${copied ? 'success' : ''}`} onClick={copy} title="Copy">
                {copied ? <Check size={16} /> : <Copy size={16} />}
              </button>
              <a className="btn btn-open" href={result.shortUrl} target="_blank" rel="noopener noreferrer" title="Open">
                <ExternalLink size={16} />
              </a>
            </div>
          </div>

          <div className="meta-grid">
            <div className="meta-item">
              <div className="meta-key">Short code</div>
              <div className="meta-val mono">{result.shortCode}</div>
            </div>
            <div className="meta-item">
              <div className="meta-key">Expires</div>
              <div className="meta-val">{new Date(result.expiresAt).toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' })}</div>
            </div>
            <div className="meta-item" style={{ gridColumn: '1 / -1' }}>
              <div className="meta-key">Original URL</div>
              <div className="meta-val" style={{ fontWeight: 400 }}>{result.originalUrl}</div>
            </div>
          </div>
        </div>
      )}
    </>
  );
};

export default UrlShortener;
