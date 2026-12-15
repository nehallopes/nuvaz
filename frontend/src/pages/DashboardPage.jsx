
import JobsSection from "../components/jobs/JobsSection";

/**
 * Dashboard page.
 *
 * Combines the candidate's focus timer with a preview of available
 * job opportunities.
 *
 * The timer's state and operations are managed by the parent component
 * and passed into this page through the `timer` prop. Job discovery
 * configuration is similarly provided through `jobsView`.
 *
 * @param {Object} props - Dashboard component properties.
 * @param {Object} props.timer - Focus timer state and action callbacks.
 * @param {Object} props.jobsView - Props forwarded to the JobsSection component.
 * @returns {JSX.Element} Dashboard content.
 */
export default function DashboardPage({ timer, jobsView }) {
  /**
   * Convert the timer's remaining seconds into display values.
   *
   * The timer stores its remaining duration in seconds. Splitting that
   * value into minutes and seconds allows the interface to display it
   * in a conventional MM:SS format.
   */
  const minutes = Math.floor(timer.remaining / 60);
  const seconds = timer.remaining % 60;

  return (
    <>
      {/* Focus timer section: supports structured job-search sessions. */}
      <section className="focus-timer-card">
        <div className="focus-timer-heading">
          <div>
            <p className="eyebrow">FOCUSED JOB SEARCH</p>
            <h2>Application Focus Timer</h2>
            <p>
              Set aside uninterrupted time to work on your applications.
            </p>
          </div>

          {/* Communicate the current timer state to the candidate. */}
          <div
            className={`timer-status ${timer.running ? "is-running" : ""}`}
          >
            {timer.running ? "Session in progress" : "Ready when you are"}
          </div>
        </div>

        {/* Session duration selection. Changes are delegated to the parent. */}
        <label className="timer-reminder">
          Reminder <span>Choose a focus session</span>
        </label>

        <div className="timer-durations">
          {[5, 10, 15, 30].map((value) => (
            <button
              key={value}
              className={
                timer.minutes === value
                  ? "duration-button active"
                  : "duration-button"
              }
              onClick={() => timer.onSelect(value)}
              disabled={timer.running}
            >
              {value} min
            </button>
          ))}
        </div>

        {/* Live timer display, formatted as minutes and seconds. */}
        <div className="timer-display" aria-live="polite">
          {String(minutes).padStart(2, "0")}:
          {String(seconds).padStart(2, "0")}
        </div>

        {/* Start/pause and reset operations are handled by timer callbacks. */}
        <div className="timer-actions">
          <button
            className="primary-button"
            onClick={timer.onToggle}
          >
            {timer.running ? "Pause" : "Start"}
          </button>

          <button
            className="secondary-button"
            onClick={timer.onReset}
          >
            Reset
          </button>
        </div>
      </section>

      {/* Reuse the shared job listing component in dashboard preview mode. */}
      <JobsSection {...jobsView} dashboard />
    </>
  );
}
