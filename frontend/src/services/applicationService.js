/** Application API service for submitting candidate applications. */
const API_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";

/** Sends a candidate application to the existing Spring Boot endpoint. */
export async function submitApplication(application) {
  const response = await fetch(`${API_URL}/api/applications`, {
    method: "POST", headers: { "Content-Type": "application/json" },
    body: JSON.stringify(application),
  });
  if (!response.ok) throw new Error("Application could not be submitted. Please try again.");
  return response;
}
