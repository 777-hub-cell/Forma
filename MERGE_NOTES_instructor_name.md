# Instructor name (13 December 2026)

Edit profile now has an "Instructor's name" field (max 24 characters; letters, digits, space, - ' . only).
Your profile shows it as "Instructor's name" ("Not named" if blank). Blank keeps "Your instructor" everywhere.

New file: `InstructorName.kt` (stored in the existing `forma_profile` preferences, key `instructor_name`).
Changed: `RecordScreens.kt`, `LessonScreen.kt`, `ConversationUi.kt`, `LanguagesScreen.kt`, `DrawingReview.kt`,
`DrawingCritique.kt`, `Instructor.kt`, `LanguageConversation.kt`.

The name is shown on the lesson instructor panel, the Japanese conversation card, the drawing critique, and the
"Ask ..." hints, and is added to the AI's instructions so it answers to that name.
Not compiled (no Android SDK here) - please run the CI build.
