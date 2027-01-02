# EOCAlert for Android

Design and decisions live in the EOCAlert book; this repo's README covers setup.

- Start the name of a boolean with `is`: `isLoading`, not `loading` or `showsProgress`.
- Name a boolean for what's so when it's true, never with a "not": `isAtEnd`, not `isNotAtEnd`. It's
  quicker to understand, above all in an `if !`.
