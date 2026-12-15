# Frontend source map

- `App.jsx`: app shell, global state, navigation, timer lifecycle, application modal and notes drawer.
- `components/common/Icon.jsx`: reusable SVG icon primitive.
- `components/jobs/JobsSection.jsx`: reusable search and job-list UI for dashboard preview and full browse view.
- `pages/`: page-level components. Data and actions are passed in through props.
- `services/`: backend HTTP contracts (`jobService`, `applicationService`).
- `hooks/useLocalStorage.js`: reusable JSON persistence hook.
- `ChatWidget.jsx` / `ChatWidget.css`: standalone floating assistant experience.
- `App.css` / `index.css`: existing workspace and global styles, retained to minimize styling regressions.

All modules should start with a short responsibility comment. Add explanatory comments for non-obvious business rules, state transitions, API behavior, persistence, and timing.
