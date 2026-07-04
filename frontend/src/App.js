import { useState } from 'react';
import { Toaster } from 'react-hot-toast';
import Header from './components/Header';
import UrlShortener from './components/UrlShortener';
import Features from './components/Features';
import Analytics from './components/Analytics';
import Footer from './components/Footer';

function App() {
  const [tab, setTab] = useState('shorten');

  return (
    <div className="page-wrapper">
      <Toaster
        position="top-right"
        toastOptions={{
          duration: 3500,
          style: { background: '#1f2937', color: '#f9fafb', borderRadius: '10px', fontSize: '14px' },
          success: { iconTheme: { primary: '#10b981', secondary: '#fff' } },
          error: { iconTheme: { primary: '#ef4444', secondary: '#fff' } },
        }}
      />

      <Header />

      <main className={`main-content${tab === 'analytics' ? ' wide' : ''}`}>
        <div className="tab-nav">
          <button className={`tab-btn${tab === 'shorten' ? ' active' : ''}`} onClick={() => setTab('shorten')}>
            Shorten URL
          </button>
          <button className={`tab-btn${tab === 'analytics' ? ' active' : ''}`} onClick={() => setTab('analytics')}>
            Analytics
          </button>
        </div>

        {tab === 'shorten' ? (
          <>
            <UrlShortener />
            <Features />
          </>
        ) : (
          <Analytics />
        )}
      </main>

      <Footer />
    </div>
  );
}

export default App;
