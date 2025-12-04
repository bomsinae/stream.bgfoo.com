import React, { useState } from 'react';
import VideoList from './components/VideoList';
import Uploader from './components/Uploader';
import './App.css';

function App() {
  const [refreshKey, setRefreshKey] = useState(0);

  const handleUploadComplete = () => {
    setRefreshKey(oldKey => oldKey + 1);
  };

  return (
    <div className="app-container">
      <header>
        <h1>Cloudflare Stream Admin</h1>
      </header>
      <main>
        <section className="upload-section">
          <Uploader onUploadComplete={handleUploadComplete} />
        </section>
        <section className="list-section">
          <VideoList key={refreshKey} />
        </section>
      </main>
    </div>
  );
}

export default App;
