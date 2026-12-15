# Nuvaz frontend architecture

## Why the code is organized this way
The frontend separates reusable interface elements, page composition, backend communication, and shared behavior. This reduces duplication and makes ownership clearer for a development team.

## Source folders
- `src/components/`: reusable UI components shared by multiple pages.
- `src/components/common/`: generic UI primitives such as `Icon`.
- `src/components/jobs/`: job discovery UI reused on Dashboard and Browse Jobs.
- `src/pages/`: page-level composition. Pages receive data and callbacks through props; they do not own global navigation or backend state.
- `src/services/`: backend HTTP requests. Keep URLs and request/response handling here rather than inside visual components.
- `src/hooks/`: reusable React hooks. `useLocalStorage` is a generic persistence helper.
- `src/styles/`: reserved for future CSS extraction. Existing `App.css`, `ChatWidget.css`, and `index.css` remain in place to avoid visual regressions during this first refactor pass.

## State ownership
`App.jsx` remains the application shell and state coordinator. It owns cross-page state (jobs, application tracking, timer, theme, navigation, and modals) and passes values/actions to page components. This avoids introducing a state-management dependency.

## Reuse examples
- `Icon` is imported by any component needing a consistent SVG icon.
- `JobsSection` is used by both Dashboard and Browse Jobs, with `dashboard` controlling preview behavior.
- `fetchLiveJobs` and `submitApplication` centralize API contracts for future hooks and other screens.
- `useLocalStorage` can persist any serializable state using a unique key.

## Commenting standard
Each source module starts with a concise purpose/ownership comment. Complex state transitions, persistence, timing, pagination, and API behavior should have comments explaining intent and important constraints. Avoid comments that merely restate a line of code.

## Suggested next extraction
Move job pagination and filtering from `App.jsx` into a `useJobs` hook, then move application submission and tracker persistence into `useApplications`. These are deliberately left as a follow-up because changing data ownership and API timing in the same pass would increase regression risk.
