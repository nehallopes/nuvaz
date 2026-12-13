
import { useState } from "react";
import "./ChatWidget.css";

function ChatIcon({ name, size = 22 }) {
  const paths = {
    chat: <><path d="M21 11.5a8.4 8.4 0 0 1-.9 3.8 8.5 8.5 0 0 1-7.6 4.7 8.4 8.4 0 0 1-3.8-.9L3 21l1.9-5.7a8.4 8.4 0 0 1-.9-3.8 8.5 8.5 0 0 1 4.7-7.6 8.4 8.4 0 0 1 3.8-.9h.5a8.5 8.5 0 0 1 8 8v.5Z" /></>,
    send: <><path d="m22 2-7 20-4-9-9-4Z" /><path d="M22 2 11 13" /></>,
    close: <path d="m18 6-12 12M6 6l12 12" />,
    minimize: <path d="M5 12h14" />,
    sparkle: <><path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8Z" /><path d="m19 15 .9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9Z" /></>,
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
      {paths[name]}
    </svg>
  );
}

export default function ChatWidget({
  mainTheme = "light",
  navigationHidden = false,
}) {
  const [isOpen, setIsOpen] = useState(false);
  const [message, setMessage] = useState("");
  const [messages, setMessages] = useState([]);

  const oppositeTheme = mainTheme === "light" ? "dark" : "light";

  function sendMessage(event) {
    event.preventDefault();

    const trimmedMessage = message.trim();
    if (!trimmedMessage) return;

    const time = Date.now();

    setMessages((current) => [
      ...current,
      { id: time, text: trimmedMessage, sender: "user" },
      {
        id: time + 1,
        text: "Thanks for your message! Nuvaz AI responses will be connected here soon.",
        sender: "assistant",
      },
    ]);

    setMessage("");
  }

  return (
    <>
      <section
        className={[
          "chat-panel",
          `chat-${oppositeTheme}`,
          isOpen ? "chat-open" : "",
          navigationHidden ? "chat-nav-hidden" : "",
        ].join(" ")}
        aria-hidden={!isOpen}
      >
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

          <div className="chat-header-actions">
            <button
              className="chat-header-button"
              onClick={() => setIsOpen(false)}
              title="Minimize chat"
              aria-label="Minimize chat"
              tabIndex={isOpen ? 0 : -1}
            >
              <ChatIcon name="minimize" size={21} />
            </button>
            <button
              className="chat-header-button"
              onClick={() => setIsOpen(false)}
              title="Close chat"
              aria-label="Close chat"
              tabIndex={isOpen ? 0 : -1}
            >
              <ChatIcon name="close" size={21} />
            </button>
          </div>
        </header>

        <div className="chat-conversation" aria-live="polite">
          {messages.length === 0 ? (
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

        <form className="chat-composer" onSubmit={sendMessage}>
          <input
            value={message}
            onChange={(event) => setMessage(event.target.value)}
            placeholder="Ask anything about your career..."
            aria-label="Write a message"
            disabled={!isOpen}
            tabIndex={isOpen ? 0 : -1}
          />
          <button
            type="submit"
            disabled={!message.trim() || !isOpen}
            aria-label="Send message"
            tabIndex={isOpen ? 0 : -1}
          >
            <ChatIcon name="send" size={20} />
          </button>
        </form>
      </section>

      <button
        className={`chat-launcher ${isOpen ? "chat-launcher-open" : ""}`}
        onClick={() => setIsOpen((current) => !current)}
        aria-label={isOpen ? "Close Nuvaz Assistant" : "Open Nuvaz Assistant"}
        title="Nuvaz Assistant"
      >
        {isOpen ? (
          <ChatIcon name="close" size={23} />
        ) : (
          <ChatIcon name="chat" size={23} />
        )}
      </button>
    </>
  );
}
