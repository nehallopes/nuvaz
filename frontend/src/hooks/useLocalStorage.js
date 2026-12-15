
// React hooks used to manage component state and synchronize side effects.
import { useEffect, useState } from "react";

/**
 * Custom React hook that synchronizes state with browser localStorage.
 *
 * <p>Provides a state interface similar to React's useState while
 * automatically persisting values in localStorage.</p>
 *
 * <p>During initialization, the hook attempts to retrieve and parse
 * an existing stored value. If no value exists or parsing fails,
 * the supplied initial value is used instead.</p>
 *
 * <p>Whenever the state or storage key changes, the updated value
 * is serialized and saved under the corresponding localStorage key.</p>
 *
 * <p>Because localStorage is browser storage, values persist across
 * page reloads and browser sessions for the same origin, subject
 * to browser storage policies and user settings.</p>
 *
 * @param {string} key unique localStorage key used to identify the stored value
 * @param {*} initialValue fallback value used when no valid stored value is available
 * @returns {[*, Function]} current state value and its React state setter
 */
export default function useLocalStorage(key, initialValue) {

  /*
   * Initialize the React state using a lazy initializer.
   *
   * React executes this initializer when the state is first created,
   * allowing the hook to read the existing browser value without
   * repeating the storage lookup on every render.
   */
  const [value, setValue] = useState(() => {

    try {

      // Retrieve the previously persisted value for the supplied key.
      const stored = window.localStorage.getItem(key);

      /*
       * If no stored value exists, initialize state with the supplied
       * fallback value.
       *
       * Otherwise, deserialize the stored JSON string into a JavaScript value.
       */
      return stored === null ? initialValue : JSON.parse(stored);

    } catch {

      /*
       * Fall back to the initial value if localStorage cannot be accessed
       * or the stored value contains invalid JSON.
       *
       * This prevents storage-related failures from interrupting
       * component initialization.
       */
      return initialValue;
    }
  });

  /*
   * Synchronize React state with browser storage.
   *
   * The effect runs after rendering whenever either the storage key
   * or the state value changes.
   */
  useEffect(() => {

    try {

      /*
       * Serialize the current JavaScript value into JSON and persist it.
       *
       * JSON.stringify allows supported JavaScript data structures
       * to be stored as strings in localStorage.
       */
      window.localStorage.setItem(key, JSON.stringify(value));

    } catch (error) {

      /*
       * Handle persistence failures without interrupting the application.
       *
       * Failures may occur when browser storage is unavailable,
       * restricted, or has exceeded its available storage quota.
       */
      console.error(`Unable to persist ${key} to localStorage.`, error);
    }

  }, [key, value]);

  /*
   * Return the same value-and-setter structure used by React's useState.
   *
   * This allows consuming components to use the hook similarly
   * to ordinary React state while receiving automatic persistence.
   */
  return [value, setValue];
}
