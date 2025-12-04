import React, { useEffect, useState } from 'react';
import axios from 'axios';

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:5000';

const VideoList = () => {
  const [videos, setVideos] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchVideos = async () => {
    try {
      const response = await axios.get(`${API_URL}/api/videos`);
      setVideos(response.data);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchVideos();
    const interval = setInterval(fetchVideos, 10000); // Poll every 10 seconds
    return () => clearInterval(interval);
  }, []);

  if (loading) return <div>Loading videos...</div>;
  if (error) return <div>Error loading videos: {error}</div>;

  return (
    <div className="video-list">
      <h2>Video Library</h2>
      <div className="grid">
        {videos.map((video) => (
          <div key={video.uid} className="video-card">
            <div className="thumbnail">
              <img src={video.thumbnail} alt={video.meta.name} />
              <span className="duration">{Math.round(video.duration)}s</span>
            </div>
            <div className="info">
              <h3>{video.meta.name || 'Untitled'}</h3>
              <p>Status: <span className={`status ${video.status.state}`}>{video.status.state}</span></p>
              <p>Size: {(video.size / 1024 / 1024).toFixed(2)} MB</p>
              <p>Created: {new Date(video.created).toLocaleDateString()}</p>
              {video.status.state === 'ready' && (
                <a
                  href={video.preview}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="btn-play"
                >
                  Watch Preview
                </a>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
};

export default VideoList;
