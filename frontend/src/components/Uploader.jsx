import React, { useState } from 'react';
import * as tus from 'tus-js-client';
import axios from 'axios';

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:5000';

const Uploader = ({ onUploadComplete }) => {
  const [file, setFile] = useState(null);
  const [progress, setProgress] = useState(0);
  const [uploading, setUploading] = useState(false);
  const [error, setError] = useState(null);

  const handleFileChange = (e) => {
    setFile(e.target.files[0]);
    setProgress(0);
    setError(null);
  };

  const handleUpload = async () => {
    if (!file) return;

    setUploading(true);
    setError(null);

    try {
      // 1. Get TUS upload URL from backend
      const response = await axios.post(`${API_URL}/api/get-tus-url`, {
        fileSize: file.size
      });
      const tusUploadUrl = response.headers.location;

      if (!tusUploadUrl) {
        throw new Error("No upload URL received");
      }

      // 2. Start TUS upload using the URL from Cloudflare
      const upload = new tus.Upload(file, {
        endpoint: tusUploadUrl,
        retryDelays: [0, 3000, 5000, 10000, 20000],
        chunkSize: 50 * 1024 * 1024, // 50MB chunks
        metadata: {
          name: file.name,
          filetype: file.type || 'video/mp4'
        },
        onError: function (error) {
          console.error("Failed because: " + error);
          setError("Upload failed: " + error);
          setUploading(false);
        },
        onProgress: function (bytesUploaded, bytesTotal) {
          const percentage = ((bytesUploaded / bytesTotal) * 100).toFixed(2);
          setProgress(percentage);
        },
        onSuccess: function () {
          console.log("Upload complete!");
          setUploading(false);
          setFile(null);
          setProgress(0);
          if (onUploadComplete) onUploadComplete();
          alert("Upload Successful!");
        }
      });

      // Start the upload
      upload.start();


    } catch (err) {
      console.error(err);
      setError("Failed to start upload: " + err.message);
      setUploading(false);
    }
  };

  return (
    <div className="uploader">
      <h2>Upload Video</h2>
      <div className="upload-controls">
        <input type="file" onChange={handleFileChange} accept="video/*" disabled={uploading} />
        <button onClick={handleUpload} disabled={!file || uploading}>
          {uploading ? 'Uploading...' : 'Start Upload'}
        </button>
      </div>

      {uploading && (
        <div className="progress-container">
          <div className="progress-bar" style={{ width: `${progress}%` }}></div>
          <span>{progress}%</span>
        </div>
      )}

      {error && <div className="error-message">{error}</div>}
    </div>
  );
};

export default Uploader;
