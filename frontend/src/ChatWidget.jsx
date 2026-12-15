
/**
 * Nuvaz Assistant floating chat widget.
 *
 * Owns the chat panel's open/close state, message composer, conversation
 * rendering, input focus behavior, and automatic conversation scrolling.
 *
 * Assistant responses are currently local placeholders. The component can
 * later be connected to an AI service through a dedicated service layer.
 */
import { useEffect, useRef, useState } from "react";
import "./ChatWidget.css";

/**
 * Renders an SVG icon from the chat widget's local icon registry.
 *
 * @param {Object} props - Icon component properties.
 * @param {string} props.name - Name of the icon to render.
 * @param {number} [props.size=22] - Width and height of the icon in pixels.
 *
 * Centralizing these SVG definitions keeps icon styling consistent and
 * allows the widget to reuse the same visual assets across its controls.
 */
function ChatIcon({ name, size = 22 }) {
  // Each registry entry contains the SVG elements required for one icon.
  const paths = {
    chat: (
      <>
        <path d="M21 11.5a8.4 8.4 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.4 8.4 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.4 8.4 0 0 1 3.8-.9h.5a8.5 8.5 0 0 1 8 8v.5Z" />
      </>
    ),
    send: (
      <>
        <path d="m22 2-7 20-4-9-9-4Z" />
        <path d="M22 2 11 13" />
      </>
    ),
    close: <path d="m18 6-12 12M6 6l12 12" />,
    minimize: <path d="M5 12h14" />,
    sparkle: (
      <>
        <path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8Z" />
        <path d="m19 15 .9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9Z" />
      </>
    ),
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
      {/* Render the requested icon; an unknown name produces no icon paths. */}
      {paths[name]}
    </svg>
  );
}

/**
 * Floating career-assistant interface.
 *
 * @param {Object} props - Component configuration.
 * @param {"light"|"dark"} [props.mainTheme="light"] - Theme used by the main app.
 * @param {boolean} [props.navigationHidden=false] - Whether the main navigation is hidden.
 *
 * The widget maintains its own conversation state and visual theme. It is
 * mounted independently of individual page content so the conversation can
 * remain available while the candidate navigates through Nuvaz.
 */
export default function ChatWidget({
  mainTheme = "light",
  navigationHidden = false,
}) {
  // Controls whether the floating conversation panel is currently visible.
  const [isOpen, setIsOpen] = useState(false);

  // Holds the current draft entered in the message composer.
  const [message, setMessage] = useState("");

  // Stores the conversation displayed in the chat panel.
  // Each message has a unique id, text, and sender classification.
  const [messages, setMessages] = useState([]);

  // Provides direct access to the input and conversation DOM elements.
  const inputRef = useRef(null);
  const conversationRef = useRef(null);

  // The assistant intentionally uses the opposite theme from the main workspace.
  const oppositeTheme = mainTheme === "light" ? "dark" : "light";

  /**
   * Keeps the most recently added conversation content visible.
   *
   * Runs whenever messages change or the panel opens, ensuring the
   * conversation scroll position moves to the latest message.
   */
  useEffect(() => {
    if (conversationRef.current) {
      conversationRef.current.scrollTop =
        conversationRef.current.scrollHeight;
    }
  }, [messages, isOpen]);

  /**
   * Moves keyboard focus into the composer after the opening animation.
   *
   * The short delay allows the panel's transition to complete before the
   * input receives focus. Cleanup cancels the pending timer if the effect
   * is re-run or the component is unmounted.
   */
  useEffect(() => {
    if (isOpen) {
      const focusTimer = window.setTimeout(() => inputRef.current?.focus(), 220);
      return () => window.clearTimeout(focusTimer);
    }
  }, [isOpen]);

  /**
   * Validates and processes a submitted chat message.
   *
   * The current implementation appends the candidate's message and a local
   * placeholder response to the conversation. This is a UI demonstration,
   * not a request to an AI backend.
   *
   * @param {React.FormEvent<HTMLFormElement>} event - Form submission event.
   */
  function sendMessage(event) {
    // Prevent the browser from submitting the form through a page navigation.
    event.preventDefault();

    // Remove leading and trailing whitespace before processing the message.
    const trimmedMessage = message.trim();

    // Ignore empty or whitespace-only submissions.
    if (!trimmedMessage) return;

    // Generate a unique identifier for the two messages created by this submission.
    // Prefer the browser UUID API, with a timestamp/random fallback for compatibility.
    const id =
      typeof crypto !== "undefined" && crypto.randomUUID
        ? crypto.randomUUID()
        : `${Date.now()}-${Math.random().toString(36).slice(2)}`;

    // Append both messages without mutating the existing conversation array.
    setMessages((current) => [
      ...current,
      { id: `${id}-user`, text: trimmedMessage, sender: "user" },
      {
        id: `${id}-assistant`,
        text: "Thanks for your message! Nuvaz AI responses will be connected here soon.",
        sender: "assistant",
      },
    ]);

    // Clear the composer after the message has been accepted.
    setMessage("");

    // Restore input focus after React updates the rendered conversation.
    requestAnimationFrame(() => inputRef.current?.focus());
  }

  /**
   * Toggles the visibility of the assistant panel.
   *
   * Functional state updates ensure the next value is based on the
   * most recent state rather than a potentially stale render value.
   */
  function toggleChat() {
    setIsOpen((current) => !current);
  }

  return (
    <>
      {/* Main conversation panel. Theme and visibility classes are controlled
          by component state and the main application's layout preferences. */}
      <section
        className={[
          "chat-panel",
          `chat-${oppositeTheme}`,
          isOpen ? "chat-open" : "",
          navigationHidden ? "chat-nav-hidden" : "",
        ]
          .filter(Boolean)
          .join(" ")}
        aria-hidden={!isOpen}
        aria-label="Nuvaz Assistant conversation"
      >
        {/* Assistant identity and panel header. */}
        <header className="chat-header">
          <div className="chat-heading">
            <div className="chat-heading-icon">
              <ChatIcon name="sparkle" size={21} />
            </div>
            <div>
              <h2>Nuvaz Assistant</h2>
              <p>Your career companion</p>
            </div>
          </div>

          {/* Header action area reserved by the current layout.
              The floating launcher provides the open/close interaction. */}
          <div className="chat-header-actions" aria-hidden="true" />
        </header>

        {/* Conversation history.
            aria-live politely announces newly rendered conversation content
            to assistive technologies without interrupting the current task. */}
        <div className="chat-conversation" aria-live="polite" ref={conversationRef}>
          {messages.length === 0 ? (
            // Initial state shown before the candidate sends the first message.
            <div className="chat-welcome">
              <div className="chat-welcome-icon">
                <ChatIcon name="sparkle" size={25} />
              </div>
              <h3>Hi! Welcome to Nuvaz.</h3>
              <p>
                I'm your career assistant. You can ask me about job searching,
                resumes, interviews, and your career journey.
              </p>
              <span className="chat-coming-soon">
                AI-powered assistance coming soon
              </span>
            </div>
          ) : (
            // Render the conversation in its existing chronological order.
            <div className="chat-message-list">
              {messages.map((item) => (
                <div
                  key={item.id}
                  className={`chat-message ${
                    item.sender === "user"
                      ? "chat-user-message"
                      : "chat-assistant-message"
                  }`}
                >
                  {item.text}
                </div>
              ))}
            </div>
          )}
        </div>

        {/* Controlled message composer.
            The parent component owns the draft value through React state. */}
        <form className="chat-composer" onSubmit={sendMessage}>
          <input
            ref={inputRef}
            value={message}
            onChange={(event) => setMessage(event.target.value)}
            placeholder="Ask anything about your career..."
            aria-label="Write a message"
            disabled={!isOpen}
            tabIndex={isOpen ? 0 : -1}
          />

          {/* Submission is unavailable when the panel is closed or the draft is empty. */}
          <button
            type="submit"
            disabled={!message.trim() || !isOpen}
            aria-label="Send message"
            title="Send message"
            tabIndex={isOpen ? 0 : -1}
          >
            <ChatIcon name="send" size={20} />
          </button>
        </form>
      </section>

      {/* Persistent floating launcher.
          CSS controls the transition between the chat and close icons. */}
      <button
        className={[
          "chat-launcher",
          `chat-${oppositeTheme}`,
          isOpen ? "chat-launcher-open" : "",
          navigationHidden ? "chat-launcher-nav-hidden" : "",
        ]
          .filter(Boolean)
          .join(" ")}
        onClick={toggleChat}
        aria-label={isOpen ? "Close Nuvaz Assistant" : "Open Nuvaz Assistant"}
        aria-expanded={isOpen}
        aria-controls="nuvaz-assistant-panel"
        title={isOpen ? "Close Nuvaz Assistant" : "Nuvaz Assistant"}
        type="button"
      >
        <span className="chat-launcher-icon chat-launcher-chat">
          <ChatIcon name="chat" size={23} />
        </span>
        <span className="chat-launcher-icon chat-launcher-close">
          <ChatIcon name="close" size={23} />
        </span>
      </button>
    </>
  );
}
