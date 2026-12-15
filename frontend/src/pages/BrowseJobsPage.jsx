
import { useMemo, useState } from "react";
import Icon from "../components/common/Icon";

/**
 * Local storage keys used to persist candidate job preferences.
 *
 * Keeping these keys centralised avoids inconsistent references when
 * reading or updating saved and passed job records.
 */
const SAVED_KEY = "nuvaz-saved-jobs";
const PASSED_KEY = "nuvaz-passed-jobs";

/**
 * Reads a JSON array from browser storage safely.
 *
 * The function validates the parsed value before returning it because
 * local storage can contain invalid JSON or data in an unexpected format.
 *
 * @param {string} key - The local storage key to read.
 * @returns {Array} A valid stored array, or an empty array if unavailable.
 */
const safeRead = (key) => {
  try {
    const value = JSON.parse(localStorage.getItem(key) || "[]");
    return Array.isArray(value) ? value : [];
  } catch {
    // Return a safe default when stored data cannot be parsed.
    return [];
  }
};

/**
 * Generates a stable identifier for a job listing.
 *
 * Provider identifiers are preferred because they allow the same external
 * job to be recognised across different API responses. Local identifiers
 * and descriptive fallbacks are used when provider identifiers are absent.
 *
 * @param {Object} job - Job listing data.
 * @returns {string} A key used to compare job records.
 */
const jobKey = (job) =>
  `${job.source || "local"}-${job.externalId || job.id || `${job.company || "company"}-${job.title || "role"}`}`;

/**
 * Converts a job posting date into a valid Date object.
 *
 * Invalid or missing dates return null so callers can handle unavailable
 * posting information without relying on invalid date calculations.
 *
 * @param {string|number|Date} value - The original posting date.
 * @returns {Date|null} A valid date, or null.
 */
const postedDate = (value) => {
  if (!value) return null;

  const date = new Date(value);

  return Number.isNaN(date.getTime()) ? null : date;
};

/**
 * Creates a human-readable label describing how recently a job was posted.
 *
 * The calculation uses the browser's current time and displays hours for
 * recent listings and days for older listings.
 *
 * @param {string|number|Date} value - The original posting date.
 * @returns {string} A relative posting-time description.
 */
const postedLabel = (value, currentTime) => {
  const date = postedDate(value);

  if (!date) return "Posting date unavailable";
  if (currentTime === null) return `Posted on ${date.toLocaleDateString()}`;

  const hours = Math.max(
    0,
    Math.floor((currentTime - date.getTime()) / 3600000)
  );

  if (hours < 1) return "Posted less than an hour ago";
  if (hours < 24) return `Posted ${hours} hours ago`;

  const days = Math.floor(hours / 24);

  return `Posted ${days} ${days === 1 ? "day" : "days"} ago`;
};

/**
 * Combines the main searchable job fields into one lowercase string.
 *
 * This supports keyword-based matching across the title, company,
 * description and location.
 *
 * @param {Object} job - Job listing data.
 * @returns {string} Combined searchable text.
 */
const textOf = (job) =>
  `${job.title || ""} ${job.company || ""} ${job.description || ""} ${job.location || ""}`.toLowerCase();

/**
 * Regular-expression patterns used to identify experience levels.
 *
 * These patterns provide heuristic classification based on wording found
 * in job titles and descriptions. They do not represent verified employer
 * experience requirements.
 */
const EXPERIENCE_PATTERNS = {
  internship: /\b(intern|internship)\b/i,
  entry: /\b(entry.level|graduate|new.grad|early.career|0\s*[-–to]+\s*2\s*years?)\b/i,
  junior: /\b(junior|jr\.?|associate)\b/i,
  mid: /\b(mid.level|intermediate)\b/i,
  senior: /\b(senior|sr\.?|staff|principal)\b/i,
  lead: /\b(lead|manager|director|head of)\b/i,
};

/**
 * Attempts to identify a minimum experience requirement in a job listing.
 *
 * The extraction is based on text matching rather than structured employer
 * data. It therefore represents a best-effort estimate, not a guaranteed
 * interpretation of the complete experience requirement.
 *
 * @param {Object} job - Job listing data.
 * @returns {number|null} Extracted number of years, or null if not found.
 */
function getExperienceYears(job) {
  const text = `${job.title || ""} ${job.description || ""}`;

  const match = text.match(
    /(?:at least|min(?:imum)?\.?\s*)?(\d{1,2})\s*(?:\+\s*)?(?:years?|yrs?)(?:\s+of\s+experience)?/i
  );

  if (!match) return null;

  return Number(match[1]);
}

/**
 * Extracts numeric salary values from a formatted salary string.
 *
 * The function recognises dollar amounts and abbreviated "k" amounts.
 * It returns all detected values so salary ranges can be compared.
 *
 * @param {Object} job - Job listing data.
 * @returns {number[]|null} Extracted salary values, or null if unavailable.
 */
function getSalaryValues(job) {
  const salary = String(job.salary || "");

  const matches = [
    ...salary.matchAll(/\$\s?(\d{2,3}(?:,\d{3})?|\d{2,3})\s?(k)?/gi),
  ];

  if (!matches.length) return null;

  return matches.map(
    (match) =>
      Number(match[1].replaceAll(",", "")) *
      (match[2] ? 1000 : Number(match[1]) < 1000 ? 1000 : 1)
  );
}

/**
 * Determines whether a job matches at least one selected salary band.
 *
 * A salary range is considered a match when it overlaps a selected band.
 * Listings without a recognisable salary can match the "unknown" option.
 *
 * @param {Object} job - Job listing data.
 * @param {string[]} selectedBands - Active salary filter identifiers.
 * @returns {boolean} Whether the listing satisfies the salary filter.
 */
function salaryMatches(job, selectedBands) {
  // An empty selection means that no salary restriction is active.
  if (!selectedBands.length) return true;

  const values = getSalaryValues(job);

  if (!values) return selectedBands.includes("unknown");

  const min = Math.min(...values);
  const max = Math.max(...values);

  return selectedBands.some((band) => {
    if (band === "under80") return min < 80000;
    if (band === "80to120") return max >= 80000 && min <= 120000;
    if (band === "120to160") return max >= 120000 && min <= 160000;
    if (band === "over160") return max > 160000;

    return false;
  });
}

/**
 * Resolves the best available company logo URL.
 *
 * The function first checks for a logo URL supplied directly by the job
 * data. If none is available, it attempts to use the listing website's
 * favicon as a fallback.
 *
 * @param {Object} job - Job listing data.
 * @returns {string} Logo URL, or an empty string if unavailable.
 */
function companyLogoUrl(job) {
  if (job.companyLogoUrl || job.logoUrl || job.companyLogo) {
    return job.companyLogoUrl || job.logoUrl || job.companyLogo;
  }

  try {
    const url = new URL(job.applyUrl || job.jobUrl);
    const host = url.hostname.replace(/^www\./, "");

    // The existing job DTO has no employer-logo field, so use the listing
    // host favicon as a best-effort fallback.
    return `https://www.google.com/s2/favicons?domain=${encodeURIComponent(host)}&sz=128`;
  } catch {
    return "";
  }
}

/**
 * Displays a company logo with a text-based fallback.
 *
 * If the remote image cannot be loaded, the component displays the first
 * character of the company name instead. This prevents broken image
 * elements from disrupting the job card layout.
 *
 * @param {Object} props - Component properties.
 * @param {Object} props.job - Job listing data.
 * @param {string} [props.size="normal"] - Logo presentation size.
 * @returns {JSX.Element} Company logo or fallback representation.
 */
function CompanyLogo({ job, size = "normal" }) {
  const [failed, setFailed] = useState(false);
  const src = companyLogoUrl(job);

  return (
    <div
      className={`browse-company-logo ${size === "large" ? "large" : ""}`}
      aria-label={`${job.company || "Company"} logo`}
    >
      {src && !failed ? (
        <img src={src} alt="" onError={() => setFailed(true)} />
      ) : (
        <span>
          {(job.company || "?").trim().charAt(0).toUpperCase()}
        </span>
      )}
    </div>
  );
}

/**
 * Calculates a simple keyword relevance score for a job listing.
 *
 * Title matches receive the highest weight, followed by company matches
 * and description matches. This is a lightweight text-based relevance
 * indicator and is not an AI-generated job suitability score.
 *
 * @param {Object} job - Job listing data.
 * @param {string} query - Candidate search query.
 * @returns {number|null} Relevance score, or null for an empty query.
 */
function getMatchScore(job, query) {
  const terms = query.toLowerCase().trim().split(/\s+/).filter(Boolean);

  if (!terms.length) return null;

  const title = (job.title || "").toLowerCase();
  const company = (job.company || "").toLowerCase();
  const description = (job.description || "").toLowerCase();

  return terms.reduce(
    (score, term) =>
      score +
      (title.includes(term) ? 5 : 0) +
      (company.includes(term) ? 2 : 0) +
      (description.includes(term) ? 1 : 0),
    0
  );
}

/**
 * Renders an individual job listing card.
 *
 * The component presents the key job information and exposes candidate
 * actions through callbacks supplied by the parent page. It does not
 * directly perform persistence or application submission.
 *
 * @param {Object} props - Component properties.
 * @returns {JSX.Element} Job listing card.
 */
function JobCard({ job, saved, query, currentTime, onSave, onPass, onDetails, onApply }) {
  // Calculate keyword relevance for the current search query.
  const score = getMatchScore(job, query);

  return (
    <article className="browse-job-card">
      <div className="browse-job-card-main">
        <div className="browse-job-card-topline">
          <CompanyLogo job={job} />

          <div className="browse-job-company">
            <strong>{job.company || "Company not listed"}</strong>
            <span>
              {job.workplaceType || "Work arrangement not specified"}
            </span>
          </div>

          {/* Delegate saved-job changes to the parent component. */}
          <button
            type="button"
            className={`browse-save-icon ${saved ? "is-saved" : ""}`}
            onClick={() => onSave(job)}
            aria-label={saved ? "Remove saved job" : "Save job"}
            title={saved ? "Remove saved job" : "Save job"}
          >
            <Icon name="bookmark" size={19} />
          </button>
        </div>

        <h2 className="browse-job-title">
          {job.title || "Untitled position"}
        </h2>

        <div className="browse-job-meta">
          <span>
            <Icon name="pin" size={15} />
            {job.location || "Location not specified"}
          </span>
          <span>
            <Icon name="clock" size={15} />
            {postedLabel(job.postedAt, currentTime)}
          </span>
        </div>

        <div className="browse-job-facts">
          <span>{job.salary || "Salary not disclosed"}</span>
          {job.source && <span>{job.source}</span>}
          {score !== null && <span>Keyword relevance: {score}</span>}
        </div>
      </div>

      {/* Each action delegates its operation to the parent page. */}
      <div className="browse-job-card-actions">
        <button type="button" onClick={() => onPass(job)}>
          <Icon name="x" size={16} />
          Pass
        </button>

        <button type="button" onClick={() => onDetails(job)}>
          <Icon name="file" size={16} />
          Details
        </button>

        <button
          type="button"
          className="browse-apply-button"
          onClick={() => onApply(job)}
        >
          Apply
          <Icon name="arrow-up-right" size={15} />
        </button>
      </div>
    </article>
  );
}

/**
 * Displays a labelled job detail value.
 *
 * Missing values use a consistent fallback message so that the details
 * panel remains readable when a provider has incomplete listing data.
 *
 * @param {Object} props - Component properties.
 * @param {string} props.label - Field label.
 * @param {string|number} props.value - Field value.
 * @returns {JSX.Element} Label and corresponding value.
 */
function DetailValue({ label, value }) {
  return (
    <div>
      <small>{label}</small>
      <strong>{value || "Not provided in listing"}</strong>
    </div>
  );
}

/**
 * Main job discovery page.
 *
 * Responsibilities:
 * - Display job listings supplied by the parent application.
 * - Apply candidate-facing filters and sorting.
 * - Persist saved and passed job preferences locally.
 * - Present individual job details.
 * - Delegate job loading and application actions to parent callbacks.
 *
 * Server-side search and pagination remain controlled by the parent
 * component through the supplied props.
 *
 * @param {Object} props - Job data, filter state and action callbacks.
 * @returns {JSX.Element} Complete job browsing interface.
 */
export default function BrowseJobsPage({
  // Listing data and loading state.
  jobs = [],
  filteredJobs = [],
  totalJobs = 0,
  loading = false,
  loadingMore = false,

  // Pagination state.
  hasMoreJobs = false,

  // Search state controlled by the parent component.
  error = "",
  search = "",
  setSearch = () => {},

  // Primary server-side filter values and setters.
  companyFilter = "",
  setCompanyFilter = () => {},
  locationFilter = "",
  setLocationFilter = () => {},
  workplaceFilter = "all",
  setWorkplaceFilter = () => {},
  sourceFilter = "all",
  setSourceFilter = () => {},

  // Sorting configuration.
  sortOrder = "newest",
  setSortOrder = () => {},

  // Parent-provided filter and loading operations.
  hasActiveFilters = false,
  clearFilters = () => {},
  loadInitialJobs = () => {},
  loadMoreJobs = () => {},
  onApplyJob = () => {},
}) {
  /**
   * Candidate-specific state.
   *
   * Saved and passed jobs are initialised from browser storage so that
   * preferences can survive page refreshes and browser sessions.
   */
  const [savedJobs, setSavedJobs] = useState(() => safeRead(SAVED_KEY));
  const [passedKeys, setPassedKeys] = useState(
    () => new Set(safeRead(PASSED_KEY))
  );

  // Controls whether the current results are restricted to saved jobs.
  const [showSavedOnly, setShowSavedOnly] = useState(false);

  // Stores the listing currently displayed in the detail drawer.
  const [detailsJob, setDetailsJob] = useState(null);

  /**
   * Additional client-side filters.
   *
   * These filters operate on the job records currently supplied to this
   * page. They are separate from the primary filters managed by the parent.
   */
  const [experienceLevel, setExperienceLevel] = useState("all");
  const [experienceYears, setExperienceYears] = useState("all");
  const [postedWithin, setPostedWithin] = useState("all");

  // Stores a timestamp only when the candidate activates a relative-date filter.
  // This keeps time-dependent calculations deterministic during rendering.
  const [currentTime, setCurrentTime] = useState(null);
  const [sponsorship, setSponsorship] = useState("all");
  const [salaryBands, setSalaryBands] = useState([]);

  /**
   * Derive the available job sources from the current job dataset.
   *
   * Set removes duplicate source names, while filter excludes missing
   * values and sort provides a predictable alphabetical order.
   */
  const sources = [
    ...new Set(jobs.map((job) => job.source).filter(Boolean)),
  ].sort();

  /**
   * Computes the final list of jobs visible to the candidate.
   *
   * Filtering is memoised so the full filtering and sorting pipeline only
   * recalculates when one of its dependencies changes.
   *
   * The pipeline applies:
   * 1. Passed-job exclusion.
   * 2. Saved-only filtering.
   * 3. Experience-level filtering.
   * 4. Years-of-experience filtering.
   * 5. Posting-date filtering.
   * 6. Visa-sponsorship text matching.
   * 7. Salary-band filtering.
   * 8. Candidate-selected sorting.
   */
  const visibleJobs = useMemo(() => {
    // Exclude jobs the candidate has already passed on.
    let result = filteredJobs.filter(
      (job) => !passedKeys.has(jobKey(job))
    );

    // Restrict results to the candidate's saved listings when enabled.
    if (showSavedOnly) {
      result = result.filter((job) =>
        savedJobs.some((saved) => jobKey(saved) === jobKey(job))
      );
    }

    // Identify the advertised experience level using listing text.
    if (experienceLevel !== "all") {
      result = result.filter((job) =>
        EXPERIENCE_PATTERNS[experienceLevel]?.test(textOf(job))
      );
    }

    // Match listings against the selected number-of-years range.
    if (experienceYears !== "all") {
      result = result.filter((job) => {
        const years = getExperienceYears(job);

        // Listings without an extractable experience value do not match.
        if (years === null) return false;

        if (experienceYears === "0-2") return years <= 2;
        if (experienceYears === "3-5") return years >= 3 && years <= 5;
        if (experienceYears === "6-8") return years >= 6 && years <= 8;

        return years >= 9;
      });
    }

    // Restrict results to listings posted within the selected time window.
    if (postedWithin !== "all" && currentTime !== null) {
      const cutoff = currentTime - Number(postedWithin) * 3600000;

      result = result.filter((job) => {
        const date = postedDate(job.postedAt);

        return (
          date &&
          date.getTime() >= cutoff &&
          date.getTime() <= currentTime
        );
      });
    }

    /**
     * Estimate sponsorship availability from the listing text.
     *
     * Positive and negative expressions are evaluated separately because
     * a listing may contain both a sponsorship statement and a negation.
     */
    if (sponsorship !== "all") {
      result = result.filter((job) => {
        const description = textOf(job);

        const positive =
          /visa sponsorship|sponsorship available|will sponsor|sponsor(?:s|ing)? (?:a )?visa|immigration support/i.test(
            description
          );

        const negative =
          /no visa sponsorship|unable to sponsor|not provide sponsorship|cannot sponsor/i.test(
            description
          );

        if (sponsorship === "yes") return positive && !negative;
        if (sponsorship === "no") return negative;

        // "Unknown" includes listings with neither a recognised positive
        // nor negative sponsorship statement.
        return !positive && !negative;
      });
    }

    // Apply the selected salary bands to the remaining listings.
    if (salaryBands.length) {
      result = result.filter((job) => salaryMatches(job, salaryBands));
    }

    /**
     * Sorting operates on a copied array where necessary so that the
     * original parent-provided filteredJobs array is not mutated.
     */
    if (sortOrder === "bestMatch") {
      result = [...result].sort(
        (a, b) =>
          (getMatchScore(b, search) ?? 0) -
            (getMatchScore(a, search) ?? 0) ||
          (postedDate(b.postedAt)?.getTime() || 0) -
            (postedDate(a.postedAt)?.getTime() || 0)
      );
    } else if (sortOrder === "oldest") {
      result = [...result].sort(
        (a, b) =>
          (postedDate(a.postedAt)?.getTime() || Infinity) -
          (postedDate(b.postedAt)?.getTime() || Infinity)
      );
    } else if (sortOrder === "newest") {
      result = [...result].sort(
        (a, b) =>
          (postedDate(b.postedAt)?.getTime() || 0) -
          (postedDate(a.postedAt)?.getTime() || 0)
      );
    } else if (sortOrder === "title") {
      result = [...result].sort((a, b) =>
        (a.title || "").localeCompare(b.title || "")
      );
    } else if (sortOrder === "company") {
      result = [...result].sort((a, b) =>
        (a.company || "").localeCompare(b.company || "")
      );
    }

    return result;
    }, [
      filteredJobs,
      passedKeys,
      showSavedOnly,
      savedJobs,
      experienceLevel,
      experienceYears,
      postedWithin,
      sponsorship,
      salaryBands,
      sortOrder,
      search,
      currentTime,
    ]);

  /**
   * Adds or removes a job from the candidate's saved list.
   *
   * The updated state is also written to local storage to preserve the
   * candidate's saved-job selection across browser sessions.
   *
   * @param {Object} job - Job listing to toggle.
   */
  function toggleSaved(job) {
    const key = jobKey(job);

    const next = savedJobs.some((item) => jobKey(item) === key)
      ? savedJobs.filter((item) => jobKey(item) !== key)
      : [...savedJobs, job];

    setSavedJobs(next);
    localStorage.setItem(SAVED_KEY, JSON.stringify(next));
  }

  /**
   * Marks a job as passed and removes it from the visible results.
   *
   * Passed job identifiers are stored separately from saved job records.
   * If the same job is open in the detail drawer, that drawer is closed.
   *
   * @param {Object} job - Job listing to pass on.
   */
  function passJob(job) {
    const next = new Set(passedKeys);

    next.add(jobKey(job));

    setPassedKeys(next);
    localStorage.setItem(PASSED_KEY, JSON.stringify([...next]));

    // Avoid leaving a detail view open for a job that was just passed.
    if (detailsJob && jobKey(detailsJob) === jobKey(job)) {
      setDetailsJob(null);
    }
  }

  /**
   * Resets both parent-managed and page-managed filters.
   *
   * The parent callback clears the primary search filters, while this
   * function resets the additional filters maintained by this page.
   */
  function resetAllFilters() {
    clearFilters();

    setExperienceLevel("all");
    setExperienceYears("all");
    setPostedWithin("all");
    setSponsorship("all");
    setSalaryBands([]);
    setShowSavedOnly(false);
  }

  /**
   * Toggles an individual salary band in the active filter selection.
   *
   * The functional state update uses the latest state value, avoiding
   * reliance on a potentially outdated render-time value.
   *
   * @param {string} value - Salary band identifier.
   */
  function toggleSalaryBand(value) {
    setSalaryBands((current) =>
      current.includes(value)
        ? current.filter((item) => item !== value)
        : [...current, value]
    );
  }

  return (
    <section className="browse-jobs-page">
      {/* Page heading and manual refresh action. */}
      <header className="browse-jobs-heading">
        <div>
          <p className="browse-eyebrow">OPPORTUNITIES</p>
          <h1>Browse jobs</h1>
          <p>Find roles that move your career forward.</p>
        </div>

        <button
          type="button"
          className="browse-refresh-button"
          onClick={loadInitialJobs}
          disabled={loading}
        >
          <Icon name="refresh-cw" size={16} />
          Refresh
        </button>
      </header>

      {/* Controlled search input; search state belongs to the parent. */}
      <div className="browse-search-bar">
        <Icon name="search" size={21} />

        <input
          type="search"
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search job titles, skills, companies, or keywords..."
          aria-label="Search jobs"
        />

        {search && (
          <button
            type="button"
            onClick={() => setSearch("")}
            aria-label="Clear search"
          >
            <Icon name="close" size={17} />
          </button>
        )}
      </div>

      {/* Primary and additional candidate-facing filter controls. */}
      <div className="browse-filter-toolbar">
        <label className="browse-filter-control">
          <Icon name="pin" size={15} />
          <input
            value={locationFilter}
            onChange={(event) => setLocationFilter(event.target.value)}
            placeholder="Location"
            aria-label="Filter by location"
          />
        </label>

        <label className="browse-filter-control">
          <Icon name="building-2" size={15} />
          <input
            value={companyFilter}
            onChange={(event) => setCompanyFilter(event.target.value)}
            placeholder="Company"
            aria-label="Filter by company"
          />
        </label>

        <label className="browse-filter-control">
          <Icon name="monitor" size={15} />
          <select
            value={workplaceFilter}
            onChange={(event) => setWorkplaceFilter(event.target.value)}
            aria-label="Workplace"
          >
            <option value="all">Workplace</option>
            <option value="remote">Remote</option>
            <option value="hybrid">Hybrid</option>
            <option value="on-site">On-site</option>
          </select>
        </label>

        <label className="browse-filter-control">
          <Icon name="layers" size={15} />
          <select
            value={sourceFilter}
            onChange={(event) => setSourceFilter(event.target.value)}
            aria-label="Job source"
          >
            <option value="all">All sources</option>
            {sources.map((source) => (
              <option key={source} value={source}>
                {source}
              </option>
            ))}
          </select>
        </label>

        <label className="browse-filter-control">
          <select
            value={experienceLevel}
            onChange={(event) => setExperienceLevel(event.target.value)}
            aria-label="Experience level"
          >
            <option value="all">Experience level</option>
            <option value="internship">Internship</option>
            <option value="entry">Entry level</option>
            <option value="junior">Junior</option>
            <option value="mid">Mid level</option>
            <option value="senior">Senior</option>
            <option value="lead">Lead / Manager</option>
          </select>
        </label>

        <label className="browse-filter-control">
          <select
            value={experienceYears}
            onChange={(event) => setExperienceYears(event.target.value)}
            aria-label="Years of experience"
          >
            <option value="all">Years of experience</option>
            <option value="0-2">0–2 years</option>
            <option value="3-5">3–5 years</option>
            <option value="6-8">6–8 years</option>
            <option value="9+">9+ years</option>
          </select>
        </label>

        <label className="browse-filter-control">
          <select
            value={postedWithin}
            onChange={(event) => {
              const value = event.target.value;
              setPostedWithin(value);
              setCurrentTime(value === "all" ? null : Date.now());
            }}
            aria-label="Date posted"
          >
            <option value="all">Date posted: All</option>
            <option value="6">Last 6 hours</option>
            <option value="12">Last 12 hours</option>
            <option value="24">Last 24 hours</option>
            <option value="168">Last 7 days</option>
            <option value="336">Last 14 days</option>
            <option value="720">Last 30 days</option>
          </select>
        </label>

        <label className="browse-filter-control">
          <select
            value={sponsorship}
            onChange={(event) => setSponsorship(event.target.value)}
            aria-label="Visa sponsorship"
          >
            <option value="all">Sponsorship: Any</option>
            <option value="yes">Sponsorship mentioned</option>
            <option value="no">No sponsorship offered</option>
            <option value="unknown">Not specified</option>
          </select>
        </label>

        {/* Salary bands support multiple simultaneous selections. */}
        <details className="browse-salary-filter">
          <summary>
            Pay range{salaryBands.length ? ` (${salaryBands.length})` : ""}
          </summary>

          <div className="browse-salary-options">
            {[
              ["under80", "Under $80k"],
              ["80to120", "$80k–$120k"],
              ["120to160", "$120k–$160k"],
              ["over160", "$160k+"],
              ["unknown", "Not disclosed"],
            ].map(([value, label]) => (
              <label key={value}>
                <input
                  type="checkbox"
                  checked={salaryBands.includes(value)}
                  onChange={() => toggleSalaryBand(value)}
                />
                {label}
              </label>
            ))}
          </div>
        </details>

        <button
          type="button"
          className="browse-clear-filters"
          onClick={resetAllFilters}
          disabled={
            !hasActiveFilters &&
            experienceLevel === "all" &&
            experienceYears === "all" &&
            postedWithin === "all" &&
            sponsorship === "all" &&
            !salaryBands.length &&
            !showSavedOnly
          }
        >
          Clear all
        </button>
      </div>

      {/* Result count, saved-job shortcut and sorting controls. */}
      <div className="browse-results-toolbar">
        <div className="browse-results-summary" aria-live="polite">
          <strong>
            {showSavedOnly ? visibleJobs.length : totalJobs}
          </strong>
          <span>
            {showSavedOnly
              ? "saved jobs in current results"
              : "matching opportunities"}
          </span>
        </div>

        <div className="browse-results-actions">
          <button
            type="button"
            className={`browse-saved-toggle ${showSavedOnly ? "active" : ""}`}
            onClick={() => setShowSavedOnly((value) => !value)}
          >
            <Icon name="bookmark" size={16} />
            Saved
            <span>{savedJobs.length}</span>
          </button>

          <label className="browse-sort-control">
            Sort:
            <select
              value={sortOrder}
              onChange={(event) => setSortOrder(event.target.value)}
              aria-label="Sort jobs"
            >
              <option value="bestMatch">Best match</option>
              <option value="newest">Most recent</option>
              <option value="oldest">Oldest posted</option>
              <option value="title">Job title A–Z</option>
              <option value="company">Company A–Z</option>
            </select>
          </label>
        </div>
      </div>

      {/* Render the appropriate state for loading, errors or job results. */}
      {loading ? (
        <div className="browse-empty-state">
          Loading opportunities...
        </div>
      ) : error && jobs.length === 0 ? (
        <div className="browse-empty-state">
          <p>{error}</p>
          <button
            type="button"
            className="browse-refresh-button"
            onClick={loadInitialJobs}
          >
            Try again
          </button>
        </div>
      ) : visibleJobs.length === 0 ? (
        <div className="browse-empty-state">
          <Icon name="search-x" size={25} />
          <strong>
            {showSavedOnly
              ? "No saved jobs in these results"
              : "No matching jobs found"}
          </strong>
          <span>
            {showSavedOnly
              ? "Save a job to see it here."
              : "Try changing your search or filters."}
          </span>
          <button
            type="button"
            className="browse-clear-filters"
            onClick={resetAllFilters}
          >
            Clear filters
          </button>
        </div>
      ) : (
        <div className="browse-job-grid">
          {visibleJobs.map((job) => (
            <JobCard
              key={jobKey(job)}
              job={job}
              saved={savedJobs.some(
                (item) => jobKey(item) === jobKey(job)
              )}
              query={search}
              currentTime={currentTime}
              onSave={toggleSaved}
              onPass={passJob}
              onDetails={setDetailsJob}
              onApply={onApplyJob}
            />
          ))}
        </div>
      )}

      {/* Pagination controls are shown only when results are available. */}
      {!loading && visibleJobs.length > 0 && (
        <div className="browse-pagination">
          {loadingMore ? (
            <span>Loading more jobs...</span>
          ) : hasMoreJobs ? (
            <button
              type="button"
              className="browse-refresh-button"
              onClick={loadMoreJobs}
            >
              Load more jobs
            </button>
          ) : (
            <span>
              You've reached the end of the available jobs.
            </span>
          )}
        </div>
      )}

      {/* Job detail drawer with a backdrop and modal semantics. */}
      {detailsJob && (
        <div
          className="browse-details-backdrop"
          role="presentation"
          onMouseDown={(event) => {
            // Close the drawer only when the backdrop itself is clicked.
            if (event.target === event.currentTarget) {
              setDetailsJob(null);
            }
          }}
        >
          <aside
            className="browse-details-drawer"
            role="dialog"
            aria-modal="true"
            aria-label="Job details"
          >
            <button
              type="button"
              className="browse-drawer-close"
              onClick={() => setDetailsJob(null)}
              aria-label="Close details"
            >
              <Icon name="close" size={19} />
            </button>

            <p className="browse-eyebrow">JOB DETAILS</p>

            <div className="browse-drawer-company">
              <CompanyLogo job={detailsJob} size="large" />

              <div>
                <strong>
                  {detailsJob.company || "Company not listed"}
                </strong>
                <span>
                  {detailsJob.location || "Location not specified"}
                </span>
              </div>
            </div>

            <h2>{detailsJob.title || "Untitled position"}</h2>

            <p className="browse-drawer-location">
              {detailsJob.workplaceType || "Work arrangement not specified"}
              {" · "}
              {postedLabel(detailsJob.postedAt, currentTime)}
            </p>

            {/* Present available job attributes in a consistent format. */}
            <div className="browse-drawer-facts">
              <DetailValue
                label="Company"
                value={detailsJob.company}
              />
              <DetailValue
                label="Location"
                value={detailsJob.location}
              />
              <DetailValue
                label="Work arrangement"
                value={detailsJob.workplaceType}
              />
              <DetailValue
                label="Pay"
                value={detailsJob.salary}
              />
              <DetailValue
                label="Experience required"
                value={
                  getExperienceYears(detailsJob) === null
                    ? "Not specified"
                    : `${getExperienceYears(detailsJob)}+ years`
                }
              />
              <DetailValue
                label="Experience level"
                value={
                  Object.entries(EXPERIENCE_PATTERNS).find(
                    ([, pattern]) => pattern.test(textOf(detailsJob))
                  )?.[0] || "Not specified"
                }
              />
              <DetailValue
                label="Visa sponsorship"
                value={
                  /visa sponsorship|sponsorship available|will sponsor|sponsor(?:s|ing)? (?:a )?visa/i.test(
                    textOf(detailsJob)
                  )
                    ? "Mentioned in listing"
                    : "Not specified"
                }
              />
              <DetailValue
                label="Job source"
                value={detailsJob.source}
              />
              <DetailValue
                label="Employment type"
                value={
                  /part.time/i.test(textOf(detailsJob))
                    ? "Part-time"
                    : /contract/i.test(textOf(detailsJob))
                      ? "Contract"
                      : /intern(ship)?/i.test(textOf(detailsJob))
                        ? "Internship"
                        : /full.time/i.test(textOf(detailsJob))
                          ? "Full-time"
                          : "Not specified"
                }
              />
            </div>

            {/* Display the description supplied by the job provider. */}
            <section>
              <h3>Job description</h3>
              <p className="browse-drawer-description">
                {detailsJob.description ||
                  "The employer has not provided a description for this listing."}
              </p>
            </section>

            <div className="browse-drawer-actions">
              <button
                type="button"
                onClick={() => setDetailsJob(null)}
              >
                Go back
              </button>

              <button
                type="button"
                className="browse-apply-button"
                onClick={() => {
                  // Preserve the selected listing before closing the drawer.
                  const job = detailsJob;

                  setDetailsJob(null);

                  // Delegate the application action to the parent workflow.
                  onApplyJob(job);
                }}
              >
                Apply
                <Icon name="arrow-up-right" size={15} />
              </button>
            </div>
          </aside>
        </div>
      )}
    </section>
  );
}
