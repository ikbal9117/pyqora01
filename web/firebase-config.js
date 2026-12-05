// Shared Firebase Web SDK configuration & App Check initialization for PYQora User Web & Admin Web Portals.
// Connects to the exact same Firebase project and named Firestore database as the PYQora Android app.
import {
  initializeAppCheck,
  ReCaptchaV3Provider
} from "https://www.gstatic.com/firebasejs/11.9.1/firebase-app-check.js";

// Paste your Google reCAPTCHA v3 Site Key below (from Firebase Console → App Check → Apps → Web):
export const RECAPTCHA_V3_SITE_KEY = "YOUR_RECAPTCHA_V3_SITE_KEY";

export const PYQORA_FIREBASE_DEFAULTS = {
  apiKey: "AIzaSyCFaSymXn9Rmb8sleGAIm3Z-0wSSY1Do1U",
  authDomain: "pyqora-8842c.firebaseapp.com",
  projectId: "pyqora-8842c",
  storageBucket: "pyqora-8842c.firebasestorage.app",
  messagingSenderId: "191512806734",
  appId: "1:191512806734:web:869fa77b7c1a26160e4a1f",
  measurementId: "G-JV3539M5KT",
  databaseId: "ai-studio-android-pyqcopil-252de0ab-fcc6-4576-910d-2c5063ed3790"
};

export function isLocalOrPreviewHost() {
  if (typeof window === "undefined" || !window.location) return false;
  const host = (window.location.hostname || "").toLowerCase();
  const protocol = (window.location.protocol || "").toLowerCase();
  return (
    protocol === "file:" ||
    host === "localhost" ||
    host === "127.0.0.1" ||
    host === "::1" ||
    host.endsWith(".local") ||
    host.endsWith(".run.app") ||
    (host.endsWith(".web.app") && host.includes("--"))
  );
}

/**
 * Initializes Firebase App Check immediately after initializeApp().
 * Enables debug tokens automatically on localhost and preview environments.
 */
export function initWebAppCheck(firebaseApp, cfg = null) {
  if (!firebaseApp) return null;
  try {
    if (isLocalOrPreviewHost()) {
      self.FIREBASE_APPCHECK_DEBUG_TOKEN = true;
    }
    const siteKey = String(cfg?.recaptchaSiteKey || RECAPTCHA_V3_SITE_KEY || "").trim();
    if (!siteKey) {
      console.warn("[PYQora App Check] Missing reCAPTCHA v3 site key.");
      return null;
    }
    if (siteKey === "YOUR_RECAPTCHA_V3_SITE_KEY" && !isLocalOrPreviewHost()) {
      console.warn(
        "[PYQora App Check] Placeholder site key detected. Replace YOUR_RECAPTCHA_V3_SITE_KEY in web/firebase-config.js with your real reCAPTCHA v3 site key."
      );
    }
    return initializeAppCheck(firebaseApp, {
      provider: new ReCaptchaV3Provider(siteKey),
      isTokenAutoRefreshEnabled: true
    });
  } catch (err) {
    console.warn("[PYQora App Check] Initialization warning:", err?.message || err);
    return null;
  }
}

const STORAGE_KEY = "pyqora_web_firebase_cfg_v1";

export function loadFirebaseConfig() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (raw) {
      const saved = JSON.parse(raw);
      const cleaned = {};
      for (const [k, v] of Object.entries(saved || {})) {
        if (typeof v === "string" ? v.trim().length > 0 : Boolean(v)) {
          cleaned[k] = v;
        }
      }
      return { ...PYQORA_FIREBASE_DEFAULTS, ...cleaned };
    }
  } catch {
    // Ignore malformed local storage
  }
  return { ...PYQORA_FIREBASE_DEFAULTS };
}

export function saveFirebaseConfig(partial) {
  const merged = { ...loadFirebaseConfig(), ...partial };
  localStorage.setItem(STORAGE_KEY, JSON.stringify(merged));
  return merged;
}

export function isFirebaseConfigured(cfg) {
  return Boolean(cfg && cfg.apiKey && cfg.apiKey.trim().length > 10 && cfg.projectId);
}

// Extracts apiKey, appId, authDomain, messagingSenderId if the user pastes
// the entire firebaseConfig snippet from Firebase Console.
export function extractConfigFromSnippet(text) {
  const out = {};
  const str = String(text || "");
  const fields = ["apiKey", "appId", "authDomain", "projectId", "storageBucket", "messagingSenderId"];
  for (const field of fields) {
    const m = str.match(new RegExp(`["']?${field}["']?\\s*:\\s*["']([^"']+)["']`));
    if (m && m[1]) out[field] = m[1].trim();
  }
  return out;
}
