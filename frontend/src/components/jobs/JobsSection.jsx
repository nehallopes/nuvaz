
/**
 * Reusable job discovery section.
 *
 * Provides a shared interface for displaying job listings across
 * the Nuvaz dashboard and the full Browse Jobs page.
 *
 * Supports dashboard preview mode and the full paginated Browse Jobs view.
 *
 * The component receives job data and interaction handlers through props.
 * Search state, data retrieval, filtering and pagination are managed
 * by the parent component.
 */

import Icon from "../common/Icon";

/**
 * Displays an individual job listing and its application action.
 *
 * Responsibilities:
 * - Displays the job title, company, location and salary.
 * - Generates a company avatar using the first character of the company name.
 * - Provides an action for initiating the application flow.
 *
 * This component is intentionally kept separate from JobsSection
 * so that individual job presentation remains reusable and organized.
 *
 * @param {Object} props component properties
 * @param {Object} props.job job information to display
 * @param {Function} props.onApply callback invoked when the user selects Apply Now
 * @returns {JSX.Element} rendered job card
 */
function JobCard({ job, onApply }) {
  return (
    <article className="job-card">

      {/* Display the first character of the company name as its avatar. */}
      <div className="company-avatar">
        {(job.company || "C").charAt(0).toUpperCase()}
      </div>

      {/* Main job information displayed within the card. */}
      <div className="job-card-details">

        {/* Job title and company identification. */}
        <h3>{job.title}</h3>
        <p>{job.company}</p>

        {/* Display the job location with a fallback when unavailable. */}
        <p className="job-location">
          <Icon name="pin" size={16} />
          {job.location || "Location not specified"}
        </p>

        {/* Display salary information or an unavailable-value message. */}
        <strong className="job-salary">
          {job.salary != null && job.salary !== ""
            ? job.salary
            : "Salary not specified"}
        </strong>
      </div>

      {/* Delegate the application action to the parent component. */}
      <button
        className="primary-button job-apply-button"
        onClick={() => onApply(job)}
      >
        Apply Now
      </button>
    </article>
  );
}

/**
 * Displays job discovery in dashboard preview or full browse mode.
 *
 * <p>The component adapts its layout and available actions based on
 * the dashboard prop.</p>
 *
 * Dashboard mode displays a limited preview of available jobs.
 * Full browse mode displays filtered results and provides refresh
 * and pagination-related feedback.</p>
 *
 * Search input, job loading, filtering and pagination operations
 * are controlled by the parent component through props and callbacks.
 *
 * @param {Object} props component properties
 * @param {boolean} [props.dashboard=false] determines whether dashboard preview mode is enabled
 * @param {Array} [props.filteredJobs=[]] jobs currently available for display after filtering
 * @param {Function} props.openPage callback used to navigate to another application page
 * @param {Function} props.loadInitialJobs callback used to retrieve the initial job results
 * @param {boolean} [props.loading=false] indicates whether the initial job request is running
 * @param {Array} [props.jobs=[]] underlying job collection used for loading and pagination state checks
 * @param {string} [props.error] error message associated with a job retrieval operation
 * @param {boolean} [props.loadingMore=false] indicates whether additional jobs are being retrieved
 * @param {boolean} [props.hasMoreJobs=false] indicates whether more job results are available
 * @param {Function} props.loadMoreJobs callback used to request additional job results
 * @param {string} [props.search=""] current search input value
 * @param {Function} props.setSearch callback used to update the search input value
 * @param {Function} props.onApplyJob callback invoked when a candidate selects a job application action
 * @returns {JSX.Element} rendered job discovery section
 */
export default function JobsSection({
  dashboard = false,
  filteredJobs = [],
  openPage,
  loadInitialJobs,
  loading = false,
  jobs = [],
  error,
  loadingMore = false,
  hasMoreJobs = false,
  loadMoreJobs,
  search = "",
  setSearch,
  onApplyJob,
}) {

  /*
   * Determine which job records should be rendered.
   *
   * Dashboard mode displays a maximum of four jobs to keep the
   * dashboard preview compact.
   *
   * Full browse mode displays the complete filteredJobs collection.
   */
  const visibleJobs = dashboard
    ? filteredJobs.slice(0, 4)
    : filteredJobs;

  return (
    <section className="jobs-section">

      {/* Section heading and context-specific navigation actions. */}
      <div className="section-heading">
        <div>

          {/* Use different headings depending on the current display mode. */}
          <h2>
            {dashboard
              ? "Find your next opportunity"
              : "Browse Jobs"}
          </h2>

          {/* Supporting description for the current job discovery context. */}
          <p>
            {dashboard
              ? "Explore jobs and discover new possibilities."
              : "Search opportunities and find your next career move."}
          </p>
        </div>

        {/*
         * Dashboard action:
         * Navigate to the full Browse Jobs page when the candidate
         * wants to explore more than the previewed job listings.
         */}
        {dashboard && (
          <button
            className="text-button"
            onClick={() => openPage("jobs")}
          >
            View all jobs →
          </button>
        )}

        {/*
         * Browse Jobs action:
         * Allow the candidate to request a fresh initial job listing.
         * Disable the button while the initial loading operation is active.
         */}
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

      {/* Job search input */}
      <div className="search-box">

        {/* Search icon provides a visual indicator for the input. */}
        <Icon name="search" size={21} />

        {/*
         * Controlled search input.
         *
         * Its value is supplied by the parent component, while changes
         * are forwarded through setSearch.
         */}
        <input
          value={search}
          onChange={(event) => setSearch(event.target.value)}
          placeholder="Search job title, company or location..."
          aria-label="Search jobs"
        />

        {/*
         * Display a clear action only when the search input
         * contains a nonempty value.
         */}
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

      {/*
       * Job results and request-state rendering.
       *
       * The conditional rendering order determines which interface
       * is displayed:
       *
       * 1. Initial loading state.
       * 2. Error state when no jobs are available.
       * 3. Empty search-result state.
       * 4. Job listings and pagination feedback.
       */}
      {loading ? (

        // Display feedback while the initial job retrieval is running.
        <p className="empty-state">Loading jobs...</p>

      ) : error && jobs.length === 0 ? (

        /*
         * Display the initial request error when no underlying jobs
         * are available. Provide guidance and a retry action.
         */
        <div className="empty-state error-state">
          <p>{error}</p>
          <p>Make sure your Spring Boot application is running.</p>

          <button
            className="secondary-button"
            onClick={loadInitialJobs}
          >
            Try Again
          </button>
        </div>

      ) : visibleJobs.length === 0 ? (

        // Display a message when filtering produces no visible results.
        <p className="empty-state">No matching jobs found.</p>

      ) : (

        /*
         * Render the available job cards when results exist.
         * The fragment groups the results and pagination feedback
         * without introducing an additional DOM wrapper.
         */
        <>
          <div className="job-grid">

            {/*
             * Render one JobCard for each visible job.
             *
             * The composite key combines the provider source and
             * external identifier, with local-job fallbacks.
             * This helps React identify individual list items
             * when the collection changes.
             */}
            {visibleJobs.map((job) => (
              <JobCard
                key={`${job.source || "local"}-${job.externalId || job.id}`}
                job={job}
                onApply={onApplyJob}
              />
            ))}
          </div>

          {/* Pagination feedback is only shown on the full jobs page. */}
          {!dashboard && (
            <>
              {/*
               * Indicate that an additional page of job results
               * is currently being retrieved.
               */}
              {loadingMore && (
                <div className="job-loading-more" role="status">
                  <span className="loading-spinner" />
                  <p>Loading more jobs...</p>
                </div>
              )}

              {/*
               * Display an additional-loading error when existing jobs
               * are available. Provide a retry action for the next page.
               */}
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

              {/*
               * Inform the candidate when the available job collection
               * has no additional pages to retrieve.
               */}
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
