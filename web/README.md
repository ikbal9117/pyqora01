# PYQora Web Portals (User Web + Admin Web)

Synced with the exact same Firebase project (`pyqora-8842c`) and named Firestore database (`ai-studio-android-pyqcopil-252de0ab-fcc6-4576-910d-2c5063ed3790`) used by the **PYQora** Android app.

## Included Portals

- **`/web/index.html`** — Landing page linking to Student & Admin portals
- **`/web/user/index.html`** — **PYQora Student Web Portal**
  - Sign in with **Email & Password** (Sign In / Sign Up with Name / Forgot Password), **Phone Number OTP**, or **Google**
  - Exam & Sub-Branch selection (direct open when no sub-branches exist)
  - Subject-wise progress bars (`>3` subjects collapsed behind **See more**)
  - 5-dropdown Practice filters (`All subjects`, `All chapters`, `All types`, `All years`, `All status`)
  - Interactive PYQ solver, bookmarks, and Light/Dark mode
- **`/web/admin/index.html`** — **PYQora Admin Web Panel**
  - Sign in with **Google**, **Email & Password**, or **Phone OTP** (admin access verified via `admins/{uid}` or verified admin email)
  - Add / remove extra exams (English, **Hindi / हिंदी**, Bilingual + 1-click Hindi presets)
  - Add / remove sub-branches on any exam
  - Upload questions via **Normal Text** (English & Hindi), **JSON**, or **Single Question**
  - Review Queue with 1-click **Approve & Publish All**

## Deploy to Firebase Hosting (2 Steps)

Your Firebase Web App config (`pyqora-8842c`) is already configured in `web/firebase-config.js`.

1. **Export Project ZIP** from AI Studio and unzip it on your computer.
2. **Upload to Firebase Hosting** from the unzipped project folder:
   ```bash
   npx firebase-tools login
   npx firebase-tools deploy --only hosting --config web/firebase.hosting.json --project pyqora-8842c
   ```
   Your live links will be:
   - Home: `https://pyqora-8842c.web.app/`
   - Student Portal: `https://pyqora-8842c.web.app/user/`
   - Admin Panel: `https://pyqora-8842c.web.app/admin/`

> **Note:** In Firebase Console → **Authentication → Settings → Authorized domains**, ensure `pyqora-8842c.web.app` and `pyqora-8842c.firebaseapp.com` are listed (Firebase adds them automatically).
