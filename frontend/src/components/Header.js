import { Link2, Zap, Shield } from 'lucide-react';

const Header = () => (
  <header className="header">
    <div className="header-inner">
      <a href="/" className="logo">
        <div className="logo-icon">
          <Link2 size={18} />
        </div>
        <div>
          <div className="logo-name">ShortLink</div>
          <div className="logo-tag">Fast & Reliable</div>
        </div>
      </a>
      <div className="header-badges">
        <span className="badge-item">
          <Zap size={14} color="#f59e0b" />
          Lightning Fast
        </span>
        <span className="badge-item">
          <Shield size={14} color="#10b981" />
          Secure
        </span>
      </div>
    </div>
  </header>
);

export default Header;
