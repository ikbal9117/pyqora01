// Shared Firebase Web SDK configuration for PYQora User Web & Admin Web Portals.
// Connects to the exact same Firebase project and named Firestore database as the PYQora Android app.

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
