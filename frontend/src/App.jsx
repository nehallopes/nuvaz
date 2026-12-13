
import { useEffect, useMemo, useRef, useState } from "react";
import ChatWidget from "./ChatWidget";
import "./App.css";

const API_URL = "http://localhost:8080";
const INITIAL_JOB_SIZE = 20;
const NEXT_JOB_SIZE = 10;

const navigation = [
  { id: "dashboard", label: "Dashboard" },
  { id: "jobs", label: "Browse Jobs" },
  { id: "tracker", label: "Tracker" },
  { id: "networking", label: "Networking" },
  { id: "profile", label: "Profile" },
];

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

function App() {
  const [jobs, setJobs] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadingMore, setLoadingMore] = useState(false);
  const [hasMoreJobs, setHasMoreJobs] = useState(true);
  const [error, setError] = useState("");
  const [activePage, setActivePage] = useState("dashboard");
  const [search, setSearch] = useState("");
  const [theme, setTheme] = useState("light");
  const [layoutOpen, setLayoutOpen] = useState(false);
  const [navigationHidden, setNavigationHidden] = useState(false);
  const [splitView, setSplitView] = useState(false);

  const [selectedJob, setSelectedJob] = useState(null);
  const [applicantName, setApplicantName] = useState("");
  const [email, setEmail] = useState("");
  const [resumeLink, setResumeLink] = useState("");
  const [applicationMessage, setApplicationMessage] = useState("");
  const [applicationLoading, setApplicationLoading] = useState(false);
  const [submittedApplications, setSubmittedApplications] = useState([]);

  const [profileName, setProfileName] = useState("");
  const [profileEmail, setProfileEmail] = useState("");
  const [profileSkills, setProfileSkills] = useState("");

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
    document.documentElement.dataset.theme = theme;
  }, [theme]);

  // Load the first 20 external jobs.
  async function loadInitialJobs() {
    const requestId = ++requestIdRef.current;

    try {
      // Loading starts as true on the first render. Refresh controls set it before calling this function.
      const response = await fetch(
        `${API_URL}/api/jobs/live?page=0&size=${INITIAL_JOB_SIZE}`
      );

      if (!response.ok) {
        throw new Error("Could not load jobs from the server.");
      }

      const data = await response.json();

      if (requestId !== requestIdRef.current) return;

      setError("");
      setLoadingMore(false);
      loadingMoreRef.current = false;

      const firstJobs = Array.isArray(data.content) ? data.content : [];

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
      const response = await fetch(
        `${API_URL}/api/jobs/live?page=${nextPage}&size=${NEXT_JOB_SIZE}`
      );

      if (!response.ok) {
        throw new Error("Could not load more jobs.");
      }

      const data = await response.json();
      const nextJobs = Array.isArray(data.content) ? data.content : [];

      // Prevent duplicate listings.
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

  // Fetch the initial jobs after the component has mounted.
  useEffect(() => {
    let cancelled = false;

    // Defer the request to a microtask so the effect itself does not
    // synchronously trigger state updates through loadInitialJobs().
    Promise.resolve().then(() => {
      if (!cancelled) {
        loadInitialJobs();
      }
    });

    return () => {
      cancelled = true;
      requestIdRef.current += 1;
    };
  }, []);

  const filteredJobs = useMemo(() => {
    const term = search.toLowerCase().trim();

    if (!term) return jobs;

    return jobs.filter((job) =>
      [job.title, job.company, job.location].some((value) =>
        String(value || "").toLowerCase().includes(term)
      )
    );
  }, [jobs, search]);

  // Load the next batch when the Browse Jobs scroll panel nears its bottom.
  function handleJobsScroll() {
    const element = contentRef.current;

    if (!element || activePage !== "jobs") return;

    const distanceFromBottom =
      element.scrollHeight - element.scrollTop - element.clientHeight;

    if (distanceFromBottom <= 300) {
      loadMoreJobs();
    }
  }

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

  function openPage(page) {
    setActivePage(page);
    setLayoutOpen(false);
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

  function changeLayout(action) {
    if (action === "hide") {
      setNavigationHidden(true);
    }

    if (action === "split") {
      setSplitView((current) => !current);
    }

    if (action === "customize") {
      setApplicationMessage("More layout settings are coming soon.");
    }

    setLayoutOpen(false);
  }

  async function handleApply(event) {
    event.preventDefault();
    if (!selectedJob) return;

    // External job listings must use the employer's own application page.
    if (selectedJob.source) {
      const destination = selectedJob.applyUrl || selectedJob.jobUrl;

      if (destination) {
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

  function JobCard({ job }) {
    return (
      <article className="job-card">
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
          onClick={() => {
            setSelectedJob(job);
            setApplicationMessage("");
          }}
        >
          Apply Now
        </button>
      </article>
    );
  }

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
              onClick={() => {
                setLoading(true);
                setError("");
                loadInitialJobs();
              }}
              disabled={loading}
            >
              Refresh Jobs
            </button>
          )}
        </div>

        <div className="search-box">
          <Icon name="search" size={21} />

          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search job title, company or location..."
            aria-label="Search jobs"
          />

          {search && (
            <button
              className="clear-search"
              onClick={() => setSearch("")}
              aria-label="Clear search"
            >
              <Icon name="close" size={17} />
            </button>
          )}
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
          <p className="empty-state">No matching jobs found.</p>
        ) : (
          <>
            <div className="job-grid">
              {visibleJobs.map((job) => (
                <JobCard
                  key={`${job.source || "local"}-${job.externalId || job.id}`}
                  job={job}
                />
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

                {!hasMoreJobs && jobs.length > 0 && (
                  <p className="job-end-message">
                    You've reached the end of available jobs.
                  </p>
                )}
              </>
            )}
          </>
        )}
      </section>
    );
  }

  function DashboardPage() {
    return (
      <>
        <section className="welcome-section">
          <p className="eyebrow">YOUR CAREER WORKSPACE</p>
          <h1>Welcome back!</h1>
          <p className="welcome-subtitle">
            Let’s take the next step in your career.
          </p>
        </section>

        <section className="stats-grid">
          <div className="stat-card">
            <Icon name="briefcase" size={27} />
            <strong>{jobs.length}</strong>
            <span>Available Jobs</span>
          </div>

          <div className="stat-card">
            <Icon name="send" size={27} />
            <strong>{submittedApplications.length}</strong>
            <span>Applications Tracked</span>
          </div>

          <div className="stat-card">
            <Icon name="file" size={27} />
            <strong>{resumeLink ? "Ready" : "—"}</strong>
            <span>Resume Status</span>
          </div>
        </section>

        <JobsSection dashboard />
      </>
    );
  }

  function TrackerPage() {
    return (
      <section className="content-page">
        <p className="eyebrow">YOUR CAREER PROGRESS</p>
        <h1>Application Tracker</h1>
        <p className="page-description">
          Keep track of the jobs you have applied for.
        </p>

        {submittedApplications.length === 0 ? (
          <div className="empty-panel">
            <Icon name="briefcase" size={34} />
            <h3>No applications tracked yet</h3>
            <p>Your submitted applications will appear here.</p>
            <button className="primary-button" onClick={() => openPage("jobs")}>
              Browse Jobs
            </button>
          </div>
        ) : (
          <div className="job-grid">
            {submittedApplications.map((application) => (
              <article className="job-card" key={application.id}>
                <div className="company-avatar">
                  {application.company.charAt(0).toUpperCase()}
                </div>
                <div className="job-card-details">
                  <h3>{application.jobTitle}</h3>
                  <p>{application.company}</p>
                  <p className="status-label">
                    <Icon name="check" size={16} /> Submitted
                  </p>
                </div>
              </article>
            ))}
          </div>
        )}

        <p className="page-note">
          This tracker currently displays applications submitted during this
          session. Persistent history requires a backend GET endpoint.
        </p>
      </section>
    );
  }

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

  function renderPage() {
    switch (activePage) {
      case "jobs": return <JobsSection />;
      case "tracker": return <TrackerPage />;
      case "networking": return <NetworkingPage />;
      case "profile": return <ProfilePage />;
      case "settings": return <SettingsPage />;
      default: return <DashboardPage />;
    }
  }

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
              nuvaz<span>.</span>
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
              <div className="layout-wrapper">
                <button
                  className={`icon-button ${layoutOpen ? "selected" : ""}`}
                  onClick={() => setLayoutOpen((current) => !current)}
                  title="Layout"
                  aria-label="Open Layout menu"
                  aria-expanded={layoutOpen}
                >
                  <Icon name="layout" size={21} />
                </button>

                <div className={`layout-menu ${layoutOpen ? "layout-menu-open" : ""}`}>
                  <h3>Layout</h3>

                  <button
                    className="layout-option"
                    onClick={() => changeLayout("hide")}
                    tabIndex={layoutOpen ? 0 : -1}
                  >
                    <Icon name="layout" size={23} />
                    <span>
                      <strong>Hide navigation</strong>
                      <small>Remove the entire top navigation bar.</small>
                    </span>
                  </button>

                  <button
                    className="layout-option"
                    onClick={() => changeLayout("split")}
                    tabIndex={layoutOpen ? 0 : -1}
                  >
                    <Icon name="split" size={23} />
                    <span>
                      <strong>{splitView ? "Close split view" : "Split view"}</strong>
                      <small>Open a blank panel from the left (30%).</small>
                    </span>
                  </button>

                  <button
                    className="layout-option"
                    onClick={() => changeLayout("customize")}
                    tabIndex={layoutOpen ? 0 : -1}
                  >
                    <Icon name="settings" size={23} />
                    <span>
                      <strong>Customize layout</strong>
                      <small>More layout settings coming soon.</small>
                    </span>
                  </button>
                </div>
              </div>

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

export default App;
