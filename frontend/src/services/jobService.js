/**
 * Job API service.
 * Keeps HTTP details outside presentation components so the same requests can be
 * reused by the dashboard, Browse Jobs page, and future job-related features.
 */
const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

/** Fetches one page of live job listings from the Spring Boot backend. */
export async function fetchLiveJobs(page = 0, size = 20) {
  const response = await fetch(`${API_URL}/api/jobs/live?page=${page}&size=${size}`);
  if (!response.ok) throw new Error(page === 0 ? "Could not load jobs from the server." : "Could not load more jobs.");
  const data = await response.json();
  return { ...data, content: Array.isArray(data.content) ? data.content : [] };
}
