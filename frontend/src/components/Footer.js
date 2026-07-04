const Footer = () => (
  <footer className="footer">
    <div className="footer-inner">
      <span className="footer-copy">© {new Date().getFullYear()} ShortLink. All rights reserved.</span>
      <nav className="footer-links">
        <a href="#">About</a>
        <a href="#">API Docs</a>
        <a href="#">Privacy</a>
      </nav>
    </div>
  </footer>
);

export default Footer;
