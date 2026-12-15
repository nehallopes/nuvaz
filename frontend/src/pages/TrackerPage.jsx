
import Icon from "../components/common/Icon";

/**
 * Application statuses supported by the tracker interface.
 *
 * This list is used to calculate status totals and validate the status
 * displayed for each application.
 */
const STATUS_OPTIONS = [
  "Applied",
  "Interview",
  "Offer",
  "Rejected",
  "Withdrawn",
];

/**
 * Formats an application submission date for display.
 *
 * Missing or invalid dates are handled with a consistent fallback message
 * rather than displaying an invalid date value.
 *
 * @param {string|number|Date} value - Original application submission date.
 * @returns {string} Formatted local date and time, or a fallback message.
 */
function formatAppliedAt(value) {
  if (!value) return "Application date unavailable";

  const date = new Date(value);

  return Number.isNaN(date.getTime())
    ? "Application date unavailable"
    : date.toLocaleString();
}

/**
 * Application Tracker page.
 *
 * Displays candidate-confirmed job applications and their current statuses.
 * The page provides an overview of application progress and allows the
 * candidate to open individual application records.
 *
 * Application persistence and the application detail editor are managed
 * by the parent application component.
 *
 * @param {Object} props - Tracker page properties.
 * @param {Object[]} [props.applications=[]] - Candidate application records.
 * @param {Function} props.onOpenApplication - Opens an application's details.
 * @param {Function} props.onBrowseJobs - Navigates to job discovery.
 * @returns {JSX.Element} Application tracking interface.
 */
export default function TrackerPage({
  applications = [],
  onOpenApplication,
  onBrowseJobs,
}) {
  /**
   * Sort application records by submission date, newest first.
   *
   * A copied array is sorted to avoid mutating the applications array
   * supplied by the parent component. Missing submission dates use zero
   * as the sorting fallback.
   */
  const sorted = [...applications].sort(
    (a, b) =>
      new Date(b.submittedAt || 0) - new Date(a.submittedAt || 0)
  );

  /**
   * Calculate the number of applications in each supported status.
   *
   * Applications without an explicit status are counted as "Applied".
   * The resulting object is used by the status overview displayed above
   * the application list.
   */
  const counts = STATUS_OPTIONS.reduce((result, status) => {
    result[status] = sorted.filter(
      (item) => (item.status || "Applied") === status
    ).length;

    return result;
  }, {});

  return (
    <section className="content-page application-tracker-page">
      {/* Page introduction and primary purpose. */}
      <p className="eyebrow">YOUR CAREER PROGRESS</p>
      <h1>Application Tracker</h1>
      <p className="page-description">
        Keep every confirmed application, its timeline, and your interview
        notes organized.
      </p>

      {/* Display application totals when at least one record exists. */}
      {sorted.length > 0 && (
        <div className="tracker-status-overview">
          <div>
            <strong>{sorted.length}</strong>
            <span>Total applications</span>
          </div>

          <div>
            <strong>{counts.Applied}</strong>
            <span>Applied</span>
          </div>

          <div>
            <strong>{counts.Interview}</strong>
            <span>Interviews</span>
          </div>

          <div>
            <strong>{counts.Offer}</strong>
            <span>Offers</span>
          </div>
        </div>
      )}

      {/* Display an onboarding state when there are no tracked applications. */}
      {sorted.length === 0 ? (
        <div className="empty-panel">
          <Icon name="briefcase" size={34} />
          <h3>No applications tracked yet</h3>
          <p>
            When you confirm that you applied to a job, it will appear here
            with its application date and job details.
          </p>

          {/* Navigate to job discovery to find another opportunity. */}
          <button
            className="primary-button"
            type="button"
            onClick={onBrowseJobs}
          >
            Browse Jobs
          </button>
        </div>
      ) : (
        <>
          {/* Summary of the current list and its available interaction. */}
          <div className="tracker-summary-row">
            <span>
              {sorted.length}{" "}
              {sorted.length === 1 ? "application" : "applications"}
            </span>

            <span>
              Select an application to view its full details and notes.
            </span>
          </div>

          {/* Render one application record per list entry. */}
          <div className="tracker-application-list">
            {sorted.map((application) => {
              /**
               * Normalise the displayed status.
               *
               * Unknown status values fall back to "Applied" so that
               * unsupported values do not produce unexpected status
               * styling or labels in the interface.
               */
              const status = STATUS_OPTIONS.includes(application.status)
                ? application.status
                : "Applied";

              return (
                <article
                  className="tracker-application-row"
                  key={application.id}
                >
                  {/* Company initial used as a compact visual identifier. */}
                  <div className="tracker-company-avatar">
                    {(application.company || "C")
                      .trim()
                      .charAt(0)
                      .toUpperCase()}
                  </div>

                  <div className="tracker-application-main">
                    {/* Job title and employer information. */}
                    <h3>
                      {application.jobTitle || "Untitled position"}
                    </h3>

                    <p>
                      {application.company || "Company not listed"}
                      {application.location
                        ? ` · ${application.location}`
                        : ""}
                    </p>

                    {/* Application date and optional listing attributes. */}
                    <div className="tracker-application-meta">
                      <span>
                        <Icon name="clock" size={14} />
                        Applied {formatAppliedAt(application.submittedAt)}
                      </span>

                      {application.workplaceType && (
                        <span>{application.workplaceType}</span>
                      )}

                      {application.salary && (
                        <span>{application.salary}</span>
                      )}
                    </div>

                    {/* Status-specific styling is handled through CSS classes. */}
                    <span
                      className={`tracker-status-pill status-${status.toLowerCase()}`}
                    >
                      {status}
                    </span>
                  </div>

                  {/* Delegate opening the full record to the parent component. */}
                  <button
                    className="tracker-open-button"
                    type="button"
                    onClick={() => onOpenApplication?.(application)}
                    aria-label={`Open ${application.jobTitle || "application"} details`}
                  >
                    View details
                    <Icon name="chevron-right" size={17} />
                  </button>
                </article>
              );
            })}
          </div>
        </>
      )}
    </section>
  );
}
