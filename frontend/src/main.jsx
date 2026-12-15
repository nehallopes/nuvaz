
/**
 * Nuvaz frontend application entry point.
 *
 * Initializes the React application, loads global styles, and mounts
 * the root App component into the HTML document.
 */

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'

// Load global styles before rendering the application.
import './index.css'

// Import the root component containing the Nuvaz application.
import App from './App.jsx'

/*
 * Locate the root DOM element defined in index.html and create a React root.
 * React uses this element as the mounting point for the application.
 */
createRoot(document.getElementById('root')).render(
  /*
   * StrictMode enables additional development-time checks that help identify
   * potential React issues. It does not add visible UI to the application.
   */
  <StrictMode>
    {/* Render the root application component and its child component tree. */}
    <App />
  </StrictMode>,
)
