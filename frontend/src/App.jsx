
import { useEffect, useMemo, useRef, useState } from "react";
import ChatWidget from "./ChatWidget";
import BrowseJobsPage from "./pages/BrowseJobsPage";
import ApplicationTrackerPage from "./pages/TrackerPage";
import "./App.css";

// Backend base URL and shared pagination defaults.
const API_URL = "http://localhost:8080";
const INITIAL_JOB_SIZE = 20;
const NEXT_JOB_SIZE = 10;

// Primary destinations. The id drives page selection; the label is displayed in navigation.
const navigation = [
  { id: "dashboard", label: "Dashboard" },
  { id: "jobs", label: "Browse Jobs" },
  { id: "tracker", label: "Tracker" },
  { id: "networking", label: "Networking" },
  { id: "profile", label: "Profile" },
];

/** Renders a consistent SVG icon from the local registry. Unknown names render no paths. */
function Icon({ name, size = 20 }) {
  const paths = {
    layout: <><rect x="3" y="3" width="18" height="18" rx="2" /><path d="M9 3v18M9 9h12" /></>,
    bulb: <><path d="M9 18h6M10 22h4M8 14c-1.2-1-2-2.5-2-4a6 6 0 1 1 12 0c0 1.5-.8 3-2 4-.8.7-1 1.2-1 2h-6c0-.8-.2-1.3-1-2Z" /></>,
    settings: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15.2 21 16.5l-1.6 2.7-1.9-.6a8 8 0 0 1-1.6.9l-.3 2h-3.2l-.3-2a8 8 0 0 1-1.6-.9l-1.9.6L7 16.5l1.6-1.3a7 7 0 0 1 0-1.9L7 12l1.6-2.7 1.9.6a8 8 0 0 1 1.6-.9l.3-2h3.2l.3 2a8 8 0 0 1 1.6.9l1.9-.6L21 12l-1.6 1.3a7 7 0 0 1 0 1.9Z" /></>,
    search: <><circle cx="10.8" cy="10.8" r="7" /><path d="m16 16 5 5" /></>,
    briefcase: <><rect x="3" y="7" width="18" height="14" rx="2" /><path d="M8 7V4h8v3M3 12h18M10 12v2h4v-2" /></>,
    send: <><path d="m22 2-7 20-4-9-9-4Z" /><path d="M22 2 11 13" /></>,
    file: <><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z" /><path d="M14 2v6h6M8 13h8M8 17h8" /></>,
    user: <><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></>,
    close: <><path d="m18 6-12 12M6 6l12 12" /></>,
    split: <><rect x="3" y="3" width="18" height="18" rx="2" /><path d="M10 3v18" /></>,
    menu: <><path d="M4 6h16M4 12h16M4 18h16" /></>,
    pin: <><path d="M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0Z" /><circle cx="12" cy="10" r="2.5" /></>,
    check: <path d="m5 12 4 4L19 6" />,
    up: <path d="m6 14 6-6 6 6" />,
    down: <path d="m6 10 6 6 6-6" />,
  };

  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {paths[name] || null}
    </svg>
  );
}

/**
 * Root component and owner of state shared across Nuvaz pages.
 * Coordinates job discovery, application tracking, profile inputs, focus timing,
 * navigation, theme preferences, and the dialogs used by those workflows.
 */
function App() {
  // Job records currently loaded from the backend and the server-reported result count.
  const [jobs, setJobs] = useState([]);
  const [totalJobs, setTotalJobs] = useState(0);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMoreJobs, setHasMoreJobs] = useState(true);
  const [error, setError] = useState("");
  const [activePage, setActivePage] = useState("dashboard");
  // Shared search, filter, and sort state for Dashboard and Browse Jobs.
  const [search, setSearch] = useState("");
  const [companyFilter, setCompanyFilter] = useState("");
  const [locationFilter, setLocationFilter] = useState("");
  const [workplaceFilter, setWorkplaceFilter] = useState("all");
  const [sourceFilter, setSourceFilter] = useState("all");
  const [sortOrder, setSortOrder] = useState("newest");
  const [theme, setTheme] = useState("light");
  const [navigationHidden, setNavigationHidden] = useState(false);
  const [splitView, setSplitView] = useState(false);

  // A selected job opens the application dialog; null means no job is selected.
  const [selectedJob, setSelectedJob] = useState(null);
  const [pendingExternalApplication, setPendingExternalApplication] = useState(() => {
    try { return JSON.parse(localStorage.getItem("nuvaz-pending-external-application") || "null"); } catch { return null; }
  });
  const [showApplyConfirmation, setShowApplyConfirmation] = useState(false);
  const [applicantName, setApplicantName] = useState("");
  const [email, setEmail] = useState("");
  const [resumeLink, setResumeLink] = useState("");
  const [applicationMessage, setApplicationMessage] = useState("");
  const [applicationLoading, setApplicationLoading] = useState(false);
  // Restore tracker records from browser storage on startup. Guard parsing so malformed
  // stored JSON does not prevent the application from rendering.
  const [submittedApplications, setSubmittedApplications] = useState(() => {
    try { return JSON.parse(localStorage.getItem("nuvaz-applications") || "[]"); }
    catch { return []; }
  });
  const [selectedApplication, setSelectedApplication] = useState(null);
  const [applicationNotes, setApplicationNotes] = useState("");
  const [timerMinutes, setTimerMinutes] = useState(5);
  const [timerRemaining, setTimerRemaining] = useState(5 * 60);
  const [timerDeadline, setTimerDeadline] = useState(null);
  const [timerRunning, setTimerRunning] = useState(false);
  const [timerFinished, setTimerFinished] = useState(false);

  const [profileName, setProfileName] = useState("");
  const [profileEmail, setProfileEmail] = useState("");
  const [profileSkills, setProfileSkills] = useState("");

  // Refs retain DOM access and mutable request/pagination values without causing renders.
  const contentRef = useRef(null);
  const loadingMoreRef = useRef(false);
  const jobPageRef = useRef(0);
  const hasMoreJobsRef = useRef(true);
  const jobsRef = useRef([]);
  const requestIdRef = useRef(0);

  const [scrollInfo, setScrollInfo] = useState({
    top: 0,
    client: 0,
    height: 0,
  });

  useEffect(() => {
    // Expose the active theme on the document root so CSS theme variables can respond.
    document.documentElement.dataset.theme = theme;
  }, [theme]);

  // Keep application records (including notes) available after a refresh.
  useEffect(() => {
    localStorage.setItem("nuvaz-applications", JSON.stringify(submittedApplications));
  }, [submittedApplications]);

  // When the candidate returns from the employer tab, ask whether they completed the application.
  useEffect(() => {
    const checkReturn = () => {
      if (document.visibilityState === "visible" && pendingExternalApplication) setShowApplyConfirmation(true);
    };
    window.addEventListener("focus", checkReturn);
    document.addEventListener("visibilitychange", checkReturn);
    return () => { window.removeEventListener("focus", checkReturn); document.removeEventListener("visibilitychange", checkReturn); };
  }, [pendingExternalApplication]);

  /**
   * Completes the return check-in after the candidate visits an employer application page.
   * A positive confirmation adds the job to the tracker; either answer clears the pending item.
   *
   * @param {boolean} applied - Whether the candidate confirms submitting the application.
   */
  function confirmExternalApplication(applied) {
    if (applied && pendingExternalApplication) {
      const record = {
        id: `external-${Date.now()}`, jobId: pendingExternalApplication.id || pendingExternalApplication.externalId || `${pendingExternalApplication.source || "job"}-${pendingExternalApplication.title || "role"}-${pendingExternalApplication.company || "company"}`,
        jobTitle: pendingExternalApplication.title || "Untitled position", company: pendingExternalApplication.company || "Company not listed",
        location: pendingExternalApplication.location || "Location not specified", workplaceType: pendingExternalApplication.workplaceType || "",
        salary: pendingExternalApplication.salary || "", description: pendingExternalApplication.description || "",
        jobUrl: pendingExternalApplication.jobUrl || "", applyUrl: pendingExternalApplication.applyUrl || "",
        source: pendingExternalApplication.source || "", postedAt: pendingExternalApplication.postedAt || "",
        externalId: pendingExternalApplication.externalId || "", submittedAt: new Date().toISOString(), notes: "", status: "Applied"
      };
      setSubmittedApplications(current => [record, ...current.filter(item => String(item.jobId) !== String(record.jobId))]);
      setApplicationMessage("Application added to your tracker.");
    }
    localStorage.removeItem("nuvaz-pending-external-application");
    setPendingExternalApplication(null);
    setShowApplyConfirmation(false);
  }

  // Use an absolute deadline so the timer remains accurate during navigation or tab throttling.
  useEffect(() => {
    if (!timerRunning || !timerDeadline) return undefined;
    const update = () => {
      const seconds = Math.max(0, Math.ceil((timerDeadline - Date.now()) / 1000));
      setTimerRemaining(seconds);
      if (seconds === 0) {
        setTimerRunning(false);
        setTimerFinished(true);
        setTimerDeadline(null);
      }
    };
    update();
    const interval = window.setInterval(update, 250);
    return () => window.clearInterval(interval);
  }, [timerRunning, timerDeadline]);

  function startFocusTimer() {
    const seconds = timerRemaining > 0 && timerRemaining < timerMinutes * 60
      ? timerRemaining : timerMinutes * 60;
    setTimerRemaining(seconds);
    setTimerDeadline(Date.now() + seconds * 1000);
    setTimerFinished(false);
    setTimerRunning(true);
  }

  function resetFocusTimer() {
    setTimerRunning(false);
    setTimerDeadline(null);
    setTimerRemaining(timerMinutes * 60);
    setTimerFinished(false);
  }

  // Replace the matching application record immutably so React detects the update.
  function saveApplicationNotes() {
    if (!selectedApplication) return;
    setSubmittedApplications(current => current.map(item =>
      item.id === selectedApplication.id ? { ...item, notes: applicationNotes, status: selectedApplication.status || item.status || "Applied" } : item
    ));
    setSelectedApplication(null);
  }

  // Keep the saved tracker record and an open details drawer synchronized.
  function updateApplicationStatus(applicationId, status) {
    setSubmittedApplications(current => current.map(item => item.id === applicationId ? { ...item, status } : item));
    setSelectedApplication(current => current?.id === applicationId ? { ...current, status } : current);
  }


  // Build a server-side query so every stored job can be searched, not only loaded pages.
  // Construct the backend query from the current discovery controls. URLSearchParams
  // encodes user-entered values so spaces and special characters remain valid URL data.
  function buildJobsUrl(page, size) {
    const params = new URLSearchParams({
      page: String(page),
      size: String(size),
      keyword: search.trim(),
      company: companyFilter.trim(),
      location: locationFilter.trim(),
      workplaceType: workplaceFilter === "all" ? "" : workplaceFilter,
      source: sourceFilter === "all" ? "" : sourceFilter,
      sortBy: sortOrder,
    });
    return `${API_URL}/api/jobs/live?${params.toString()}`;
  }

  // Load the first page for the current search, filters, and sort order.
  /**
   * Loads the first result page for the current search, filters, and sort order.
   * Request ids prevent a slower, outdated response from overwriting newer results.
   */
  async function loadInitialJobs() {
    const requestId = ++requestIdRef.current;

    try {
      setLoading(true);
      setError("");
      setLoadingMore(false);
      loadingMoreRef.current = false;

      jobPageRef.current = 0;
      hasMoreJobsRef.current = true;
      setHasMoreJobs(true);
      const response = await fetch(buildJobsUrl(0, INITIAL_JOB_SIZE));

      if (!response.ok) {
        throw new Error("Could not load jobs from the server.");
      }

      const data = await response.json();

      if (requestId !== requestIdRef.current) return;

      const firstJobs = Array.isArray(data.content) ? data.content : [];
      setTotalJobs(Number(data.totalElements ?? firstJobs.length));

      jobsRef.current = firstJobs;
      setJobs(firstJobs);

      jobPageRef.current = 0;

      const moreAvailable = data.last === false;
      hasMoreJobsRef.current = moreAvailable;
      setHasMoreJobs(moreAvailable);

    } catch (err) {
      if (requestId === requestIdRef.current) {
        setError(err.message || "Unable to connect to the backend.");
      }
    } finally {
      if (requestId === requestIdRef.current) {
        setLoading(false);
      }
    }
  }

  // Load the next 10 jobs when the user approaches the bottom.
  /**
   * Loads the next backend page when more results are available.
   * A ref-based lock prevents multiple scroll events from starting duplicate requests.
   */
  async function loadMoreJobs() {
    if (
      loadingMoreRef.current ||
      !hasMoreJobsRef.current ||
      loading
    ) {
      return;
    }

    loadingMoreRef.current = true;
    setLoadingMore(true);
    setError("");

    const nextPage = jobPageRef.current + 1;

    try {
      const response = await fetch(buildJobsUrl(nextPage, NEXT_JOB_SIZE));

      if (!response.ok) {
        throw new Error("Could not load more jobs.");
      }

      const data = await response.json();
      const nextJobs = Array.isArray(data.content) ? data.content : [];
      setTotalJobs(Number(data.totalElements ?? totalJobs));

      // Prevent duplicate listings.
      // Build composite identities to avoid duplicates when provider pages overlap.
      // Including the source avoids collisions between providers that reuse identifiers.
      const existingIds = new Set(
        jobsRef.current.map((job) => `${job.source || "local"}-${job.externalId || job.id}`)
      );

      const uniqueJobs = nextJobs.filter((job) => {
        const id = `${job.source || "local"}-${job.externalId || job.id}`;

        if (existingIds.has(id)) return false;

        existingIds.add(id);
        return true;
      });

      const updatedJobs = [...jobsRef.current, ...uniqueJobs];

      jobsRef.current = updatedJobs;
      setJobs(updatedJobs);

      jobPageRef.current = nextPage;

      const moreAvailable = data.last === false;
      hasMoreJobsRef.current = moreAvailable;
      setHasMoreJobs(moreAvailable);

    } catch (err) {
      setError(err.message || "Unable to load more jobs.");
    } finally {
      loadingMoreRef.current = false;
      setLoadingMore(false);
    }
  }

  // Debounce the request while the user types or changes filters or sorting.
  useEffect(() => {
    const timer = window.setTimeout(() => loadInitialJobs(), 300);
    return () => {
      window.clearTimeout(timer);
      requestIdRef.current += 1;
    };
    // loadInitialJobs reads the controls listed here.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [search, companyFilter, locationFilter, workplaceFilter, sourceFilter, sortOrder]);

  // Keep the currently loaded page consistent with the server-side query.
  // Apply an immediate client-side pass to records already loaded. The backend query
  // remains responsible for searching and filtering the complete stored job collection.
  const filteredJobs = useMemo(() => {
    const terms = search.toLowerCase().trim().split(/\s+/).filter(Boolean);
    const companyTerm = companyFilter.trim().toLowerCase();
    const locationTerm = locationFilter.trim().toLowerCase();

    const matches = jobs.filter((job) => {
      const searchableText = [
        job.title, job.company, job.location, job.workplaceType,
        job.source, job.description, job.salary,
      ].map((value) => String(value || "").toLowerCase()).join(" ");
      const matchesSearch = terms.every((term) => searchableText.includes(term));
      const matchesCompany = !companyTerm || String(job.company || "").toLowerCase().includes(companyTerm);
      const matchesLocation = !locationTerm || String(job.location || "").toLowerCase().includes(locationTerm);
      const workplace = String(job.workplaceType || "").toLowerCase();
      const matchesWorkplace = workplaceFilter === "all" ||
        (workplaceFilter === "remote" && workplace.includes("remote")) ||
        (workplaceFilter === "hybrid" && workplace.includes("hybrid")) ||
        (workplaceFilter === "on-site" && (workplace.includes("on-site") || workplace.includes("onsite") || workplace.includes("office")));
      const matchesSource = sourceFilter === "all" || String(job.source || "").toLowerCase() === sourceFilter.toLowerCase();
      return matchesSearch && matchesCompany && matchesLocation && matchesWorkplace && matchesSource;
    });

    return [...matches].sort((a, b) => {
      if (sortOrder === "title") return String(a.title || "").localeCompare(String(b.title || ""));
      if (sortOrder === "company") return String(a.company || "").localeCompare(String(b.company || ""));
      const dateA = Date.parse(a.postedAt || "") || 0;
      const dateB = Date.parse(b.postedAt || "") || 0;
      return sortOrder === "oldest" ? dateA - dateB : dateB - dateA;
    });
  }, [jobs, search, companyFilter, locationFilter, workplaceFilter, sourceFilter, sortOrder]);

  function clearJobFilters() {
    setSearch("");
    setCompanyFilter("");
    setLocationFilter("");
    setWorkplaceFilter("all");
    setSourceFilter("all");
    setSortOrder("newest");
  }

  const hasActiveJobFilters = Boolean(
    search || companyFilter || locationFilter || workplaceFilter !== "all" ||
    sourceFilter !== "all" || sortOrder !== "newest"
  );

  // Load the next batch when the Browse Jobs scroll panel nears its bottom.
  /**
   * Requests another page when the Browse Jobs scroll container approaches its bottom.
   * The threshold gives the next batch time to load before the candidate reaches the end.
   */
  function handleJobsScroll() {
    const element = contentRef.current;

    if (!element || activePage !== "jobs") return;

    const distanceFromBottom =
      element.scrollHeight - element.scrollTop - element.clientHeight;

    if (distanceFromBottom <= 300) {
      loadMoreJobs();
    }
  }

  // Capture scroll dimensions for the custom scrollbar and its navigation controls.
  function updateScrollInfo() {
    const element = contentRef.current;
    if (!element) return;

    setScrollInfo({
      top: element.scrollTop,
      client: element.clientHeight,
      height: element.scrollHeight,
    });
  }

  useEffect(() => {
    const element = contentRef.current;
    if (!element) return;

    updateScrollInfo();

    const observer = new ResizeObserver(updateScrollInfo);
    observer.observe(element);

    return () => observer.disconnect();
  }, [activePage, loading, loadingMore, splitView, jobs.length]);

  function scrollContent(direction) {
    const element = contentRef.current;
    if (!element) return;

    element.scrollBy({
      top: direction * Math.max(220, element.clientHeight * 0.7),
      behavior: "smooth",
    });
  }

  /**
   * Switches the active page and clears transient job-selection feedback.
   * Scrolling is scheduled after rendering so the content container is ready.
   */
  function openPage(page) {
    setActivePage(page);
    setSelectedJob(null);
    setApplicationMessage("");

    requestAnimationFrame(() => {
      if (contentRef.current) {
        contentRef.current.scrollTo({ top: 0, behavior: "smooth" });
        updateScrollInfo();
      }
    });
  }

  function changeTheme() {
    setTheme((current) => current === "light" ? "dark" : "light");
  }


  /**
   * Routes the selected job through the appropriate application workflow.
   * External listings open the employer's page and await candidate confirmation;
   * local listings are submitted to the Nuvaz backend.
   */
  async function handleApply(event) {
    event.preventDefault();
    if (!selectedJob) return;

    // External job listings must use the employer's own application page.
    if (selectedJob.source) {
      const destination = selectedJob.applyUrl || selectedJob.jobUrl;

      if (destination) {
        const pending = { ...selectedJob, startedAt: new Date().toISOString() };
        localStorage.setItem("nuvaz-pending-external-application", JSON.stringify(pending));
        setPendingExternalApplication(pending);
        window.open(destination, "_blank", "noopener,noreferrer");
      } else {
        setApplicationMessage("No external application link is available.");
      }

      setSelectedJob(null);
      return;
    }

    try {
      setApplicationLoading(true);
      setApplicationMessage("");

      const response = await fetch(`${API_URL}/api/applications`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          applicantName,
          email,
          resumeLink,
          jobId: selectedJob.id,
        }),
      });

      if (!response.ok) {
        throw new Error("Application could not be submitted. Please try again.");
      }

      setSubmittedApplications((current) => [
        ...current,
        {
          id: Date.now(),
          applicantName,
          email,
          jobTitle: selectedJob.title,
          company: selectedJob.company,
          submittedAt: new Date().toISOString(),
          notes: "",
        },
      ]);

      setApplicationMessage("Your application was submitted successfully!");
      setApplicantName("");
      setEmail("");
      setResumeLink("");
      setSelectedJob(null);

    } catch (err) {
      setApplicationMessage(err.message);
    } finally {
      setApplicationLoading(false);
    }
  }

  /**
   * Renders job discovery controls and result cards.
   * Dashboard mode shows a short preview; the full view exposes pagination controls.
   */
  function JobsSection({ dashboard = false }) {
    const visibleJobs = dashboard
      ? filteredJobs.slice(0, 4)
      : filteredJobs;

    return (
      <section className="jobs-section">
        <div className="section-heading">
          <div>
            <h2>{dashboard ? "Find your next opportunity" : "Browse Jobs"}</h2>
            <p>
              {dashboard
                ? "Explore jobs and discover new possibilities."
                : "Search opportunities and find your next career move."}
            </p>
          </div>

          {dashboard && (
            <button className="text-button" onClick={() => openPage("jobs")}>
              View all jobs →
            </button>
          )}

          {!dashboard && (
            <button
              className="secondary-button"
              onClick={loadInitialJobs}
              disabled={loading}
            >
              Refresh Jobs
            </button>
          )}
        </div>

        {/* Shared discovery controls: keyword search, filters, and sorting. */}
        <div className="job-discovery-tools">
          <div className="search-box">
            <Icon name="search" size={21} />
            <input
              type="search"
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder="Search title, company, skills, location or keyword..."
              aria-label="Search jobs by keyword"
            />
            {search && (
              <button className="clear-search" onClick={() => setSearch("")} aria-label="Clear keyword search">
                <Icon name="close" size={17} />
              </button>
            )}
          </div>

          <div className="job-filter-grid">
            <label className="job-filter-field">
              <span>Company</span>
              <input value={companyFilter} onChange={(event) => setCompanyFilter(event.target.value)} placeholder="Any company" aria-label="Filter by company" />
            </label>
            <label className="job-filter-field">
              <span>Location</span>
              <input value={locationFilter} onChange={(event) => setLocationFilter(event.target.value)} placeholder="Any location" aria-label="Filter by location" />
            </label>
            <label className="job-filter-field">
              <span>Work arrangement</span>
              <select value={workplaceFilter} onChange={(event) => setWorkplaceFilter(event.target.value)} aria-label="Filter by work arrangement">
                <option value="all">All arrangements</option>
                <option value="remote">Remote</option>
                <option value="hybrid">Hybrid</option>
                <option value="on-site">On-site</option>
              </select>
            </label>
            <label className="job-filter-field">
              <span>Job source</span>
              <select value={sourceFilter} onChange={(event) => setSourceFilter(event.target.value)} aria-label="Filter by job source">
                <option value="all">All sources</option>
                {["Greenhouse", "Ashby", "Lever", "SmartRecruiters", "Workable", "Recruitee", "Personio", "Teamtailor", "Breezy", "Rippling", "Workday"].map((source) => (
                  <option key={source} value={source}>{source}</option>
                ))}
              </select>
            </label>
            <label className="job-filter-field">
              <span>Sort by</span>
              <select value={sortOrder} onChange={(event) => setSortOrder(event.target.value)} aria-label="Sort jobs">
                <option value="newest">Recently added</option>
                <option value="oldest">Oldest posted</option>
                <option value="title">Job title A–Z</option>
                <option value="company">Company A–Z</option>
              </select>
            </label>
            <button className="clear-filters-button" onClick={clearJobFilters} disabled={!hasActiveJobFilters}>Clear filters</button>
          </div>
          <p className="job-results-count" aria-live="polite">
            {totalJobs} matching {totalJobs === 1 ? "job" : "jobs"} found
          </p>
        </div>

        {loading ? (
          <p className="empty-state">Loading jobs...</p>
        ) : error && jobs.length === 0 ? (
          <div className="empty-state error-state">
            <p>{error}</p>
            <p>Make sure your Spring Boot application is running.</p>
            <button className="secondary-button" onClick={loadInitialJobs}>
              Try Again
            </button>
          </div>
        ) : visibleJobs.length === 0 ? (
          <div className="empty-state">
            <p>No jobs match these search criteria.</p>
            {hasActiveJobFilters && <button className="text-button" onClick={clearJobFilters}>Clear search and filters</button>}
          </div>
        ) : (
          <>
            <div className="job-grid">
              {visibleJobs.map((job) => (
                <article
                  className="job-card"
                  key={`${job.source || "local"}-${job.externalId || job.id}`}
                >
                  <div className="company-avatar">
                    {(job.company || "C").charAt(0).toUpperCase()}
                  </div>

                  <div className="job-card-details">
                    <h3>{job.title}</h3>
                    <p>{job.company}</p>

                    <p className="job-location">
                      <Icon name="pin" size={16} />
                      {job.location || "Location not specified"}
                    </p>

                    <strong className="job-salary">
                      {job.salary != null && job.salary !== ""
                        ? job.salary
                        : "Salary not specified"}
                    </strong>
                  </div>

                  <button
                    className="primary-button job-apply-button"
                    onClick={() => setSelectedJob(job)}
                  >
                    Apply Now
                  </button>
                </article>
              ))}
            </div>

            {!dashboard && (
              <>

                {loadingMore && (
                  <div className="job-loading-more" role="status">
                    <span className="loading-spinner" />
                    <p>Loading more jobs...</p>
                  </div>
                )}

                {error && jobs.length > 0 && (
                  <div className="job-loading-more">
                    <p>{error}</p>
                    <button
                      className="secondary-button"
                      onClick={loadMoreJobs}
                    >
                      Try Again
                    </button>
                  </div>
                )}

                {hasMoreJobs && !loadingMore && (
                  <div className="load-more-row">
                    <button className="secondary-button" onClick={loadMoreJobs}>Load more jobs</button>
                  </div>
                )}
                {!hasMoreJobs && jobs.length > 0 && (
                  <p className="job-end-message">You've reached the end of available jobs.</p>
                )}
              </>
            )}
          </>
        )}
      </section>
    );
  }

  // Dashboard composition: focus timer and a compact preview of job results.
  function DashboardPage() {
    const minutes = Math.floor(timerRemaining / 60);
    const seconds = timerRemaining % 60;
    return (
      <>
        <section className="focus-timer-card">
          <div className="focus-timer-heading">
            <div><p className="eyebrow">FOCUSED JOB SEARCH</p><h2>Application Focus Timer</h2>
              <p>Set aside uninterrupted time to work on your applications.</p></div>
            <div className={`timer-status ${timerRunning ? "is-running" : ""}`}>{timerRunning ? "Session in progress" : "Ready when you are"}</div>
          </div>
          <label className="timer-reminder">Reminder <span>Choose a focus session</span></label>
          <div className="timer-durations">{[5,10,15,30].map(value => <button key={value} className={timerMinutes === value ? "duration-button active" : "duration-button"} onClick={() => { if (!timerRunning) { setTimerMinutes(value); setTimerRemaining(value * 60); } }} disabled={timerRunning}>{value} min</button>)}</div>
          <div className="timer-display" aria-live="polite">{String(minutes).padStart(2,"0")}:{String(seconds).padStart(2,"0")}</div>
          <div className="timer-actions"><button className="primary-button" onClick={timerRunning ? () => { setTimerRunning(false); setTimerDeadline(null); } : startFocusTimer}>{timerRunning ? "Pause" : "Start"}</button><button className="secondary-button" onClick={resetFocusTimer}>Reset</button></div>
        </section>
        {JobsSection({ dashboard: true })}
      </>
    );
  }


  // Placeholder view: the navigation destination exists, but networking tools are not implemented here yet.
  function NetworkingPage() {
    return (
      <section className="content-page">
        <p className="eyebrow">BUILD YOUR CONNECTIONS</p>
        <h1>Networking</h1>
        <p className="page-description">
          Your professional networking workspace.
        </p>
        <div className="empty-panel">
          <Icon name="user" size={34} />
          <h3>Networking tools are coming soon</h3>
          <p>Connect with professionals and grow your network from Nuvaz.</p>
        </div>
      </section>
    );
  }

  // Profile values currently live in component state for this session; this form does not
  // call a profile persistence API in the implementation shown here.
  function ProfilePage() {
    return (
      <section className="content-page">
        <p className="eyebrow">YOUR PROFESSIONAL IDENTITY</p>
        <h1>Candidate Profile</h1>
        <p className="page-description">
          Add your information to prepare your Nuvaz profile.
        </p>

        <form
          className="profile-form"
          onSubmit={(event) => {
            event.preventDefault();
            setApplicationMessage("Profile information saved for this session.");
          }}
        >
          <label>
            Full name
            <input
              value={profileName}
              onChange={(event) => setProfileName(event.target.value)}
              placeholder="Enter your name"
            />
          </label>

          <label>
            Email address
            <input
              type="email"
              value={profileEmail}
              onChange={(event) => setProfileEmail(event.target.value)}
              placeholder="Enter your email"
            />
          </label>

          <label>
            Skills
            <textarea
              value={profileSkills}
              onChange={(event) => setProfileSkills(event.target.value)}
              placeholder="Java, React, SQL..."
              rows="4"
            />
          </label>

          <button className="primary-button" type="submit">
            Save Profile
          </button>
        </form>
      </section>
    );
  }

  // Settings currently provide theme switching and restoration of the default layout.
  function SettingsPage() {
    return (
      <section className="content-page">
        <p className="eyebrow">PREFERENCES</p>
        <h1>Settings</h1>
        <p className="page-description">Manage your Nuvaz preferences.</p>

        <div className="settings-panel">
          <div>
            <h3>Appearance</h3>
            <p>Choose the appearance of your workspace.</p>
          </div>
          <button className="secondary-button" onClick={changeTheme}>
            Switch to {theme === "light" ? "Dark" : "Light"} mode
          </button>
        </div>

        <div className="settings-panel">
          <div>
            <h3>Layout</h3>
            <p>Change how your workspace is arranged.</p>
          </div>
          <button
            className="secondary-button"
            onClick={() => {
              setNavigationHidden(false);
              setSplitView(false);
            }}
          >
            Reset layout
          </button>
        </div>
      </section>
    );
  }

  /**
 * Render pages as functions rather than nested React component types.
 * This keeps the search and filter inputs mounted while App state changes.
 */
function renderPage() {
  switch (activePage) {
    case "jobs":
      return (
        <BrowseJobsPage
          jobs={jobs}
          filteredJobs={filteredJobs}
          totalJobs={totalJobs}
          loading={loading}
          loadingMore={loadingMore}
          hasMoreJobs={hasMoreJobs}
          error={error}
          search={search}
          setSearch={setSearch}
          companyFilter={companyFilter}
          setCompanyFilter={setCompanyFilter}
          locationFilter={locationFilter}
          setLocationFilter={setLocationFilter}
          workplaceFilter={workplaceFilter}
          setWorkplaceFilter={setWorkplaceFilter}
          sourceFilter={sourceFilter}
          setSourceFilter={setSourceFilter}
          sortOrder={sortOrder}
          setSortOrder={setSortOrder}
          hasActiveFilters={hasActiveJobFilters}
          clearFilters={clearJobFilters}
          loadInitialJobs={loadInitialJobs}
          loadMoreJobs={loadMoreJobs}
          onApplyJob={setSelectedJob}
        />
      );

    case "tracker":
      return <ApplicationTrackerPage applications={submittedApplications} onOpenApplication={(application) => { setSelectedApplication(application); setApplicationNotes(application.notes || ""); }} onBrowseJobs={() => openPage("jobs")} />;

    case "networking":
      return NetworkingPage();

    case "profile":
      return ProfilePage();

    case "settings":
      return SettingsPage();

    default:
      return DashboardPage();
  }
}

  // Derive custom scrollbar dimensions from the measured content and viewport sizes.
  const scrollable = scrollInfo.height > scrollInfo.client + 2;
  const thumbHeight = scrollable
    ? Math.max(28, (scrollInfo.client / scrollInfo.height) * 100)
    : 100;
  const thumbTop = scrollable
    ? (scrollInfo.top / (scrollInfo.height - scrollInfo.client)) * (100 - thumbHeight)
    : 0;

  return (
    <div className="app-frame">
      <div className={`app-shell ${navigationHidden ? "navigation-is-hidden" : ""}`}>
        {!navigationHidden && (
          <header className="navbar">
            <a
              href="#dashboard"
              className="brand"
              onClick={(event) => {
                event.preventDefault();
                openPage("dashboard");
              }}
            >
              <img src="/nuvaz-logo.png" alt="" className="brand-logo" />
              <span className="brand-wordmark">nuvaz<span>.</span></span>
            </a>

            <nav className="nav-links" aria-label="Main navigation">
              {navigation.map((item) => (
                <button
                  key={item.id}
                  className={`nav-link ${activePage === item.id ? "active" : ""}`}
                  onClick={() => openPage(item.id)}
                >
                  {item.label}
                </button>
              ))}
            </nav>

            <div className="nav-controls">

              <button
                className="icon-button round-button"
                onClick={changeTheme}
                title={`Switch to ${theme === "light" ? "dark" : "light"} theme`}
                aria-label="Toggle theme"
              >
                <Icon name="bulb" size={22} />
              </button>

              <button
                className="icon-button round-button"
                onClick={() => openPage("settings")}
                title="Settings"
                aria-label="Settings"
              >
                <Icon name="settings" size={21} />
              </button>
            </div>
          </header>
        )}

        {navigationHidden && (
          <button
            className="restore-navbar"
            onClick={() => setNavigationHidden(false)}
            title="Restore navigation"
            aria-label="Restore navigation"
          >
            <Icon name="menu" size={22} />
          </button>
        )}

        <div className="workspace">
          {splitView && <aside className="split-panel" aria-label="Split view panel" />}

          <main
            className="main-content"
            ref={contentRef}
            onScroll={() => {
              updateScrollInfo();
              handleJobsScroll();
            }}
            key={activePage}
          >
            <div className="page-transition" key={activePage}>
              {renderPage()}
            </div>
          </main>

          <div className={`scroll-controls ${scrollable ? "scroll-controls-visible" : ""}`}>
            <button
              className="scroll-arrow scroll-up"
              onClick={() => scrollContent(-1)}
              disabled={!scrollable || scrollInfo.top <= 0}
              aria-label="Scroll up"
              title="Scroll up"
            >
              <Icon name="up" size={15} />
            </button>

            <div className="scroll-track" aria-hidden="true">
              <div
                className="scroll-thumb"
                style={{
                  height: `${thumbHeight}%`,
                  top: `${thumbTop}%`,
                }}
              />
            </div>

            <button
              className="scroll-arrow scroll-down"
              onClick={() => scrollContent(1)}
              disabled={!scrollable || scrollInfo.top + scrollInfo.client >= scrollInfo.height - 2}
              aria-label="Scroll down"
              title="Scroll down"
            >
              <Icon name="down" size={15} />
            </button>
          </div>
        </div>
      </div>

      {timerFinished && <div className="timer-finished-backdrop" role="alertdialog" aria-modal="true" aria-labelledby="timer-finished-title"><section className="timer-finished-modal"><div className="timer-clock">◷</div><p className="eyebrow">FOCUS SESSION COMPLETE</p><h2 id="timer-finished-title">TIME’S UP!</h2><p>Your application focus session has ended. Take a breath and celebrate your progress.</p><div className="timer-actions"><button className="primary-button" onClick={() => { setTimerRemaining(timerMinutes * 60); setTimerFinished(false); startFocusTimer(); }}>Start another session</button><button className="secondary-button" onClick={() => setTimerFinished(false)}>Dismiss</button></div></section></div>}

      {/* Application details drawer: status updates are immediate; notes are saved explicitly. */}
      {selectedApplication && <div className="notes-drawer-backdrop" onMouseDown={event => { if (event.target === event.currentTarget) setSelectedApplication(null); }}><aside className="application-notes-drawer" role="dialog" aria-modal="true" aria-label="Application notes"><button className="modal-close" onClick={() => setSelectedApplication(null)} aria-label="Close notes"><Icon name="close" /></button><p className="eyebrow">APPLICATION DETAILS</p><h2>{selectedApplication.company}</h2><p className="notes-job-title">{selectedApplication.jobTitle}</p><div className="tracker-job-full-details"><p><strong>Applied:</strong> {selectedApplication.submittedAt ? new Date(selectedApplication.submittedAt).toLocaleString() : "Date unavailable"}</p><p><strong>Location:</strong> {selectedApplication.location || "Not provided"}</p><p><strong>Workplace:</strong> {selectedApplication.workplaceType || "Not provided"}</p><p><strong>Pay:</strong> {selectedApplication.salary || "Not provided"}</p><p><strong>Source:</strong> {selectedApplication.source || "Nuvaz"}</p>{selectedApplication.description && <><h3>Job description</h3><p>{selectedApplication.description}</p></>}{selectedApplication.applyUrl && <p><a href={selectedApplication.applyUrl} target="_blank" rel="noreferrer">Open employer application page</a></p>}</div><label className="tracker-status-editor">Application status<select value={selectedApplication.status || "Applied"} onChange={event => updateApplicationStatus(selectedApplication.id, event.target.value)}><option>Applied</option><option>Interview</option><option>Offer</option><option>Rejected</option><option>Withdrawn</option></select></label><h3>My notes</h3><textarea value={applicationNotes} onChange={event => setApplicationNotes(event.target.value)} placeholder="Add interview notes, follow-ups, or reminders..." rows={12} /><button className="primary-button" onClick={saveApplicationNotes}>Save notes</button></aside></div>}

      <ChatWidget
        mainTheme={theme}
        navigationHidden={navigationHidden}
      />

      {selectedJob && (
        <div
          className="modal-backdrop"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setSelectedJob(null);
          }}
        >
          <section className="application-modal" role="dialog" aria-modal="true">
            <button
              className="modal-close"
              onClick={() => setSelectedJob(null)}
              aria-label="Close application form"
            >
              <Icon name="close" size={21} />
            </button>

            <p className="eyebrow">JOB APPLICATION</p>
            <h2>{selectedJob.title}</h2>
            <p className="modal-company">{selectedJob.company}</p>

            {selectedJob.source ? (
              <div className="application-form">
                <p>
                  This job is hosted by {selectedJob.company}. Continue to the
                  employer's website to apply.
                </p>
                <button
                  className="primary-button submit-button"
                  onClick={handleApply}
                >
                  Continue to employer
                </button>
              </div>
            ) : (
              <form onSubmit={handleApply} className="application-form">
                <label>
                  Applicant name
                  <input
                    required
                    value={applicantName}
                    onChange={(event) => setApplicantName(event.target.value)}
                    placeholder="Your full name"
                  />
                </label>

                <label>
                  Email address
                  <input
                    required
                    type="email"
                    value={email}
                    onChange={(event) => setEmail(event.target.value)}
                    placeholder="you@example.com"
                  />
                </label>

                <label>
                  Resume link
                  <input
                    required
                    type="url"
                    value={resumeLink}
                    onChange={(event) => setResumeLink(event.target.value)}
                    placeholder="https://example.com/resume"
                  />
                </label>

                <button
                  type="submit"
                  className="primary-button submit-button"
                  disabled={applicationLoading}
                >
                  {applicationLoading ? "Submitting..." : "Submit Application"}
                </button>
              </form>
            )}
          </section>
        </div>
      )}

      {showApplyConfirmation && pendingExternalApplication && (
        <div className="modal-backdrop" role="presentation">
          <section className="application-modal apply-return-modal" role="dialog" aria-modal="true" aria-labelledby="apply-return-title">
            <p className="eyebrow">APPLICATION CHECK-IN</p>
            <h2 id="apply-return-title">Did you apply for this job?</h2>
            <p className="modal-company">{pendingExternalApplication.title} · {pendingExternalApplication.company}</p>
            <p>Your answer helps keep your application tracker accurate.</p>
            <div className="apply-return-actions">
              <button className="secondary-button" onClick={() => confirmExternalApplication(false)}>Not yet</button>
              <button className="primary-button" onClick={() => confirmExternalApplication(true)}>Yes, I applied</button>
            </div>
          </section>
        </div>
      )}

      {applicationMessage && !selectedJob && (
        <div className="toast-message" role="status">
          {applicationMessage}
          <button
            onClick={() => setApplicationMessage("")}
            aria-label="Dismiss message"
          >
            <Icon name="close" size={16} />
          </button>
        </div>
      )}
    </div>
  );
}

// Export the root component for the React application entry point.
export default App;
