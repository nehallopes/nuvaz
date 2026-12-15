
/**
 * Shared icon component.
 *
 * Provides a centralized collection of inline SVG icons used throughout
 * the Nuvaz workspace.
 *
 * Centralizing icon definitions ensures consistent visual styling,
 * reduces duplicated SVG markup, and allows application components
 * to render icons through a simple name-based interface.
 *
 * Icons inherit their stroke color from the surrounding text color
 * through currentColor, allowing them to adapt to different themes.
 *
 * @param {Object} props component properties
 * @param {string} props.name identifier of the icon to render
 * @param {number} [props.size=20] width and height of the rendered icon in pixels
 * @returns {JSX.Element} accessible-hidden inline SVG icon
 */
export default function Icon({ name, size = 20 }) {

  /*
   * Central registry of supported icons.
   *
   * Each key represents an icon name that can be passed to the component.
   * Each value contains the SVG elements that define the icon's appearance.
   *
   * Keeping the definitions in one object makes icons reusable
   * across navigation, buttons, cards, forms, and other UI components.
   */
  const paths = {

    // Layout and workspace arrangement.
    layout: <><rect x="3" y="3" width="18" height="18" rx="2" /><path d="M9 3v18M9 9h12" /></>,

    // Idea or suggestion indicator.
    bulb: <><path d="M9 18h6M10 22h4M8 14c-1.2-1-2-2.5-2-4a6 6 0 1 1 12 0c0 1.5-.8 3-2 4-.8.7-1 1.2-1 2h-6c0-.8-.2-1.3-1-2Z" /></>,

    // Application settings and configuration.
    settings: <><circle cx="12" cy="12" r="3" /><path d="M19.4 15.2 21 16.5l-1.6 2.7-1.9-.6a8 8 0 0 1-1.6.9l-.3 2h-3.2l-.3-2a8 8 0 0 1-1.6-.9l-1.9.6L7 16.5l1.6-1.3a7 7 0 0 1 0-1.9L7 12l1.6-2.7 1.9.6a8 8 0 0 1 1.6-.9l.3-2h3.2l.3 2a8 8 0 0 1 1.6.9l1.9-.6L21 12l-1.6 1.3a7 7 0 0 1 0 1.9Z" /></>,

    // Search and discovery.
    search: <><circle cx="10.8" cy="10.8" r="7" /><path d="m16 16 5 5" /></>,

    // Job opportunities and employment.
    briefcase: <><rect x="3" y="7" width="18" height="14" rx="2" /><path d="M8 7V4h8v3M3 12h18M10 12v2h4v-2" /></>,

    // Sending messages or submitting information.
    send: <><path d="m22 2-7 20-4-9-9-4Z" /><path d="M22 2 11 13" /></>,

    // Documents and files.
    file: <><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8Z" /><path d="M14 2v6h6M8 13h8M8 17h8" /></>,

    // User profiles and account information.
    user: <><circle cx="12" cy="8" r="4" /><path d="M4 21a8 8 0 0 1 16 0" /></>,

    // Close or dismiss an interface element.
    close: <><path d="m18 6-12 12M6 6l12 12" /></>,

    // Alternative name for the close icon.
    x: <><path d="m18 6-12 12M6 6l12 12" /></>,

    // Split-panel workspace layout.
    split: <><rect x="3" y="3" width="18" height="18" rx="2" /><path d="M10 3v18" /></>,

    // Navigation menu.
    menu: <><path d="M4 6h16M4 12h16M4 18h16" /></>,

    // Location and geographic indicators.
    pin: <><path d="M20 10c0 5-8 12-8 12S4 15 4 10a8 8 0 1 1 16 0Z" /><circle cx="12" cy="10" r="2.5" /></>,

    // Successful actions and completed states.
    check: <path d="m5 12 4 4L19 6" />,

    // Directional navigation.
    "chevron-right": <path d="m9 18 6-6-6-6" />,

    // Upward movement or expansion.
    up: <path d="m6 14 6-6 6 6" />,

    // Downward movement or expansion.
    down: <path d="m6 10 6 6 6-6" />,

    // Saved or bookmarked items.
    bookmark: <><path d="M6 4.8A1.8 1.8 0 0 1 7.8 3h8.4A1.8 1.8 0 0 1 18 4.8V21l-6-4-6 4Z" /></>,

    // Time and scheduling indicators.
    clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,

    // External navigation or opening a link.
    "arrow-up-right": <><path d="M7 17 17 7M8 7h9v9" /></>,

    // Company and organization information.
    "building-2": <><path d="M3 21h18M5 21V5l7-2v18M19 21V9l-7-2" /><path d="M8 7h1M8 11h1M8 15h1M15 11h1M15 15h1" /></>,

    // Desktop and device-related interface elements.
    monitor: <><rect x="3" y="4" width="18" height="13" rx="2" /><path d="M8 21h8M12 17v4" /></>,

    // Grouped content and layered information.
    layers: <><path d="m12 3 9 5-9 5-9-5 9-5Z" /><path d="m3 12 9 5 9-5M3 16l9 5 9-5" /></>,

    // Refreshing or reloading data.
    "refresh-cw": <><path d="M20 7v5h-5M4 17v-5h5" /><path d="M5.5 9A7 7 0 0 1 18 6l2 6M4 12l2 6a7 7 0 0 0 12.5-3" /></>,

    // Search state indicating no matching results or clearing a search.
    "search-x": <><circle cx="10.8" cy="10.8" r="7" /><path d="m16 16 5 5M8.5 8.5l4.6 4.6m0-4.6-4.6 4.6" /></>,
  };

  /*
   * Render the selected icon as an inline SVG.
   *
   * The icon name is used as a key in the paths registry.
   * If the supplied name does not exist, no SVG path is rendered.
   */
  return (
    <svg
      // Apply the requested dimensions while keeping icons square.
      width={size}
      height={size}

      // Establish a consistent 24-by-24 coordinate system for all icons.
      viewBox="0 0 24 24"

      // Keep SVG interiors transparent.
      fill="none"

      // Inherit the surrounding element's text color for theme compatibility.
      stroke="currentColor"

      // Define consistent line thickness and rounded line styling.
      strokeWidth="1.8"
      strokeLinecap="round"
      strokeLinejoin="round"

      // Hide decorative icon graphics from assistive technology.
      aria-hidden="true"
    >
      {/* Render the requested icon, or nothing when the name is unsupported. */}
      {paths[name] || null}
    </svg>
  );
}
