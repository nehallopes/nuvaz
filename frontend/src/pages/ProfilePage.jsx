
/**
 * Candidate Profile page.
 *
 * Provides a form for candidates to enter their basic professional
 * information, including their name, email address and skills.
 *
 * Profile values are controlled by the parent application component.
 * This page is responsible for displaying the form, forwarding input
 * changes to the parent and triggering the save callback.
 *
 * Note: Profile data is currently held in parent application state
 * for the active session. Persistent storage is managed separately
 * if introduced by the parent application.
 *
 * @param {Object} props - Profile page properties.
 * @param {string} name - Candidate's full name.
 * @param {Function} setName - Updates the candidate's full name.
 * @param {string} email - Candidate's email address.
 * @param {Function} setEmail - Updates the candidate's email address.
 * @param {string} skills - Candidate's skills as text.
 * @param {Function} setSkills - Updates the candidate's skills.
 * @param {Function} onSave - Callback invoked when the form is submitted.
 * @returns {JSX.Element} Candidate profile form.
 */
export default function ProfilePage({
  name,
  setName,
  email,
  setEmail,
  skills,
  setSkills,
  onSave,
}) {
  return (
    <section className="content-page">
      {/* Page heading and introduction. */}
      <p className="eyebrow">YOUR PROFESSIONAL IDENTITY</p>
      <h1>Candidate Profile</h1>
      <p className="page-description">
        Add your information to prepare your Nuvaz profile.
      </p>

      {/* 
       * Controlled profile form.
       *
       * Prevent the browser's default form submission behaviour so the
       * application can handle the save operation through its callback.
       */}
      <form
        className="profile-form"
        onSubmit={(event) => {
          event.preventDefault();
          onSave();
        }}
      >
        {/* Candidate's full name. */}
        <label>
          Full name
          <input
            value={name}
            onChange={(event) => setName(event.target.value)}
            placeholder="Enter your name"
          />
        </label>

        {/* Candidate's contact email address. */}
        <label>
          Email address
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            placeholder="Enter your email"
          />
        </label>

        {/* 
         * Skills are currently represented as free-form text.
         * The parent component owns the value and its updates.
         */}
        <label>
          Skills
          <textarea
            value={skills}
            onChange={(event) => setSkills(event.target.value)}
            placeholder="Java, React, SQL..."
            rows="4"
          />
        </label>

        {/* Submitting the form invokes the parent save callback. */}
        <button className="primary-button" type="submit">
          Save Profile
        </button>
      </form>
    </section>
  );
}
