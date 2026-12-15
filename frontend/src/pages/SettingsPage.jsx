
/**
 * Workspace Settings page.
 *
 * Provides the candidate with controls for managing workspace preferences,
 * including the visual theme and navigation layout.
 *
 * Theme and layout state are owned by the parent App component. This page
 * receives the current theme and delegates preference changes through
 * callback functions.
 *
 * @param {Object} props - Settings page properties.
 * @param {string} props.theme - Currently active workspace theme.
 * @param {Function} props.onToggleTheme - Toggles between light and dark themes.
 * @param {Function} props.onResetLayout - Restores the default workspace layout.
 * @returns {JSX.Element} Workspace settings interface.
 */
export default function SettingsPage({
  theme,
  onToggleTheme,
  onResetLayout,
}) {
  return (
    <section className="content-page">
      {/* Page heading and introduction. */}
      <p className="eyebrow">PREFERENCES</p>
      <h1>Settings</h1>
      <p className="page-description">
        Manage your Nuvaz preferences.
      </p>

      {/* Appearance settings: delegates theme changes to the parent app. */}
      <div className="settings-panel">
        <div>
          <h3>Appearance</h3>
          <p>Choose the appearance of your workspace.</p>
        </div>

        <button
          className="secondary-button"
          onClick={onToggleTheme}
        >
          Switch to {theme === "light" ? "Dark" : "Light"} mode
        </button>
      </div>

      {/* Layout settings: delegates restoration to the parent app. */}
      <div className="settings-panel">
        <div>
          <h3>Layout</h3>
          <p>Change how your workspace is arranged.</p>
        </div>

        <button
          className="secondary-button"
          onClick={onResetLayout}
        >
          Reset layout
        </button>
      </div>
    </section>
  );
}
