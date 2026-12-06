// Deterministic PYQ Matcher, Analytics Engine, Answer Evaluator, KaTeX Math Renderer & SVG Icon Library
// Kept in 100% logic parity with PYQora Android (PyqMatcher.kt, PyqAnalyticsEngine.kt, PyqAppViewModel.kt)

const STOP_WORDS = new Set([
  "the", "is", "are", "was", "were", "a", "an", "of", "in", "to", "for",
  "on", "at", "by", "with", "from", "as", "that", "this", "which", "what",
  "be", "has", "have", "it", "or", "and", "if", "then", "than", "into",
  "find", "value", "following", "given", "question", "option", "correct"
]);

export function normalizeText(input) {
  return String(input || "")
    .toLowerCase()
    .replace(/[^a-z0-9\s]/g, " ")
    .replace(/\s+/g, " ")
    .trim();
}

function tokenize(normalized) {
  return new Set(
    normalized.split(" ").filter(t => t.length >= 2 && !STOP_WORDS.has(t))
  );
}

function tokenFrequency(normalized) {
  const counts = new Map();
  for (const t of normalized.split(" ")) {
    if (t.length >= 2 && !STOP_WORDS.has(t)) {
      counts.set(t, (counts.get(t) || 0) + 1);
    }
  }
  return counts;
}

function cosineSimilarity(a, b) {
  if (!a.size || !b.size) return 0;
  let dot = 0, magA = 0, magB = 0;
  for (const [k, v] of a.entries()) {
    magA += v * v;
    if (b.has(k)) dot += v * b.get(k);
  }
  for (const v of b.values()) magB += v * v;
  const denom = Math.sqrt(magA) * Math.sqrt(magB);
  return denom === 0 ? 0 : dot / denom;
}

export function matchQueryAgainstCatalog(queryText, catalog, examFilterId = null) {
  const normQuery = normalizeText(queryText);
  if (normQuery.length < 4 || !Array.isArray(catalog) || !catalog.length) return [];

  const queryTokens = tokenize(normQuery);
  const queryVec = tokenFrequency(normQuery);
  const filtered = examFilterId ? catalog.filter(q => q.examId === examFilterId) : catalog;

  const scored = [];
  for (const q of filtered) {
    const normQ = (q.normalizedText && q.normalizedText.trim()) || normalizeText(q.questionText);
    const qTokens = tokenize(normQ);
    const qVec = tokenFrequency(normQ);

    if (
      normQ === normQuery ||
      (normQuery.length >= 28 && normQ.includes(normQuery)) ||
      (normQ.length >= 28 && normQuery.includes(normQ))
    ) {
      scored.push({
        question: q,
        matchStatus: "exact",
        confidencePercent: 98,
        reason: `Exact text match with verified ${q.examShortName} ${q.year} paper.`
      });
      continue;
    }

    let inter = 0;
    for (const t of queryTokens) if (qTokens.has(t)) inter++;
    const union = queryTokens.size + qTokens.size - inter;
    const jaccard = union === 0 ? 0 : inter / union;
    const cosine = cosineSimilarity(queryVec, qVec);

    const conceptBag = new Set();
    for (const tag of [...(q.conceptTags || []), q.topicName || "", q.subjectName || ""]) {
      for (const tk of tokenize(normalizeText(tag))) conceptBag.add(tk);
    }
    let conceptOverlap = 0;
    for (const t of queryTokens) if (conceptBag.has(t)) conceptOverlap++;
    const conceptBoost = Math.min(0.24, conceptOverlap * 0.08);

    const combined = cosine * 0.65 + jaccard * 0.35;
    if (combined >= 0.78) {
      scored.push({
        question: q,
        matchStatus: "exact",
        confidencePercent: Math.min(97, Math.max(85, Math.round(combined * 100))),
        reason: `High lexical & structural alignment with ${q.examShortName} ${q.year}.`
      });
    } else if (combined >= 0.42) {
      scored.push({
        question: q,
        matchStatus: "near",
        confidencePercent: Math.min(84, Math.max(55, Math.round(combined * 100))),
        reason: `Near match — similar wording or numerical variation in ${q.topicName}.`
      });
    } else if (combined + conceptBoost >= 0.22 || conceptOverlap >= 2) {
      scored.push({
        question: q,
        matchStatus: "concept",
        confidencePercent: Math.min(68, Math.max(30, Math.round((combined + conceptBoost) * 100))),
        reason: `Conceptually related in ${q.subjectName} → ${q.topicName}.`
      });
    }
  }

  const rank = { exact: 0, near: 1, concept: 2, none: 3 };
  return scored.sort((a, b) => (rank[a.matchStatus] - rank[b.matchStatus]) || (b.confidencePercent - a.confidencePercent));
}

export function findSimilarQuestions(source, catalog, limit = 6) {
  if (!source || !Array.isArray(catalog)) return [];
  const sourceNorm = (source.normalizedText && source.normalizedText.trim()) || normalizeText(source.questionText);
  const sourceVec = tokenFrequency(sourceNorm);
  const sourceTags = new Set((source.conceptTags || []).map(t => String(t).toLowerCase()));

  const matches = [];
  for (const cand of catalog) {
    if (cand.id === source.id) continue;
    const sameTopic = String(cand.topicName || "").toLowerCase() === String(source.topicName || "").toLowerCase();
    const sameSubject = String(cand.subjectName || "").toLowerCase() === String(source.subjectName || "").toLowerCase();
    const tagOverlap = (cand.conceptTags || []).filter(t => sourceTags.has(String(t).toLowerCase()));
    const candVec = tokenFrequency((cand.normalizedText && cand.normalizedText.trim()) || normalizeText(cand.questionText));
    const cosine = cosineSimilarity(sourceVec, candVec);

    const score = (sameTopic ? 0.45 : 0) + (sameSubject ? 0.15 : 0) + Math.min(0.28, tagOverlap.length * 0.14) + cosine * 0.4;
    if (score < 0.25) continue;

    const parts = [];
    if (sameTopic) parts.push(`Same chapter (${cand.topicName})`);
    else if (sameSubject) parts.push(`Same subject (${cand.subjectName})`);
    if (tagOverlap.length) parts.push(`Shared concept: ${tagOverlap[0]}`);
    if (!parts.length) parts.push("Semantic similarity");

    matches.push({
      question: cand,
      matchStatus: cosine >= 0.55 ? "near" : "concept",
      confidencePercent: Math.min(92, Math.max(35, Math.round(score * 100))),
      reason: parts.join(" • ")
    });
  }
  return matches.sort((a, b) => b.confidencePercent - a.confidencePercent).slice(0, limit);
}

// Deterministic PYQ Intelligence Engine
export function getTopicsForExam(examId, questions) {
  const counts = new Map();
  for (const q of questions || []) {
    if (examId && q.examId !== examId) continue;
    const t = String(q.topicName || "General").trim() || "General";
    counts.set(t, (counts.get(t) || 0) + 1);
  }
  return [...counts.entries()].sort((a, b) => b[1] - a[1]);
}

export function computeTopicAnalytics(exam, topicName, allVerifiedQuestions) {
  const examQs = (allVerifiedQuestions || []).filter(q => !exam || q.examId === exam.id);
  const coveredYears = [...new Set(examQs.map(q => Number(q.year)).filter(Boolean))].sort((a, b) => a - b);
  const topicQs = examQs.filter(q => String(q.topicName || "").toLowerCase() === String(topicName || "").toLowerCase());
  const subjectName = topicQs[0]?.subjectName || exam?.subjects?.[0] || "General";

  const yearMap = new Map();
  for (const q of topicQs) {
    const yr = Number(q.year);
    if (yr) yearMap.set(yr, (yearMap.get(yr) || 0) + 1);
  }
  const yearWiseFrequencies = coveredYears.map(year => ({ year, count: yearMap.get(year) || 0 }));
  const lastRecordedYear = topicQs.reduce((max, q) => Math.max(max, Number(q.year) || 0), 0) || null;
  const yearsWithout = yearWiseFrequencies.filter(y => y.count === 0).map(y => y.year);

  const difficultyDistribution = { Easy: 0, Medium: 0, Hard: 0 };
  const conceptMap = new Map();
  for (const q of topicQs) {
    const d = String(q.difficulty || "Medium").toLowerCase();
    if (d === "easy") difficultyDistribution.Easy++;
    else if (d === "hard") difficultyDistribution.Hard++;
    else difficultyDistribution.Medium++;
    for (const tag of q.conceptTags || []) {
      const clean = String(tag).trim();
      if (clean) conceptMap.set(clean, (conceptMap.get(clean) || 0) + 1);
    }
  }
  const repeatedConcepts = [...conceptMap.entries()].sort((a, b) => b[1] - a[1]).slice(0, 8);
  const paperCount = new Set(examQs.map(q => q.paperId || `${q.examId}_${q.year}`)).size;
  const yearSpan = coveredYears.length >= 2
    ? `${coveredYears[0]}–${coveredYears[coveredYears.length - 1]}`
    : (coveredYears[0] ? String(coveredYears[0]) : "N/A");

  return {
    examId: exam?.id || "",
    examShortName: exam?.shortName || "Exam",
    subjectName,
    topicName,
    totalRecordedPyqs: topicQs.length,
    availablePapersCount: paperCount,
    coveredYears,
    yearWiseFrequencies,
    lastRecordedYear,
    yearsWithoutRecordedQuestions: yearsWithout,
    difficultyDistribution,
    repeatedConcepts,
    relatedClusterQuestions: [...topicQs].sort((a, b) => (b.year || 0) - (a.year || 0)),
    coverageNote: paperCount === 0
      ? `No verified historical papers are available for ${exam?.shortName || "this exam"} yet.`
      : `Computed deterministically from ${paperCount} verified paper(s) across ${yearSpan}. Reflects recorded archive papers only.`
  };
}

// Option Key & Answer Evaluation (MCQ, MSQ, NAT/NUMERICAL, TEXT)
export function extractOptionKeyAndBody(rawOption, idx) {
  const trimmed = String(rawOption || "").trim();
  const m = trimmed.match(/^\(?([A-Fa-f])\)?[).:\-]\s*(.*)$/);
  if (m) {
    return { key: m[1].toUpperCase(), body: (m[2] || "").trim() || trimmed };
  }
  return { key: String.fromCharCode(65 + idx), body: trimmed };
}

export function parseOptionSet(str) {
  return new Set(
    String(str || "")
      .toUpperCase()
      .split(/[,;/\s]+/)
      .map(s => s.trim())
      .filter(Boolean)
  );
}

export function isStudentAnswerCorrect(q, userAnswer) {
  const official = String(q?.officialAnswer || "").trim();
  const given = String(userAnswer || "").trim();
  if (!official || !given) return false;
  const qType = String(q?.questionType || "MCQ").trim().toUpperCase();

  if (qType === "MSQ") {
    const offSet = parseOptionSet(official);
    const usrSet = parseOptionSet(given);
    return offSet.size > 0 && offSet.size === usrSet.size && [...offSet].every(k => usrSet.has(k));
  }
  if (qType === "NUMERICAL" || qType === "NAT") {
    const usrNum = Number(given);
    if (!Number.isNaN(usrNum)) {
      const rangeMatch = official.match(/^(-?\d+(?:\.\d+)?)\s*(?:to|-)\s*(-?\d+(?:\.\d+)?)$/i);
      if (rangeMatch) {
        const lo = Number(rangeMatch[1]);
        const hi = Number(rangeMatch[2]);
        return usrNum >= Math.min(lo, hi) && usrNum <= Math.max(lo, hi);
      }
      const offNum = Number(official);
      if (!Number.isNaN(offNum)) {
        return Math.abs(usrNum - offNum) <= 0.05;
      }
    }
    return given.toLowerCase() === official.toLowerCase();
  }
  return given.toUpperCase() === official.toUpperCase();
}

// Safe DOM Math & Text Renderer (supports LaTeX $...$, $$...$$, \(...\), \[...\] via KaTeX without unsafe raw HTML)
export function renderMathText(container, text) {
  container.textContent = "";
  const raw = String(text || "");
  if (!raw) return;

  const katexLib = typeof window !== "undefined" ? window.katex : null;
  if (!katexLib) {
    container.textContent = raw;
    return;
  }

  // Split by $$...$$, \[...\], $...$, \(...\)
  const regex = /(\$\$[\s\S]+?\$\$|\\\[[\s\S]+?\\\]|\$(?!\s)(?:\\.|[^$\n])+?(?<!\s)\$|\\\((?:\\.|[^)])+?\\\))/g;
  let lastIndex = 0;
  let match;

  while ((match = regex.exec(raw)) !== null) {
    if (match.index > lastIndex) {
      appendTextWithLineBreaks(container, raw.slice(lastIndex, match.index));
    }
    const token = match[0];
    let expr = token;
    let displayMode = false;
    if (token.startsWith("$$") && token.endsWith("$$")) {
      expr = token.slice(2, -2);
      displayMode = true;
    } else if (token.startsWith("\\[") && token.endsWith("\\]")) {
      expr = token.slice(2, -2);
      displayMode = true;
    } else if (token.startsWith("\\(") && token.endsWith("\\)")) {
      expr = token.slice(2, -2);
    } else if (token.startsWith("$") && token.endsWith("$")) {
      expr = token.slice(1, -1);
    }

    const span = document.createElement(displayMode ? "div" : "span");
    if (displayMode) span.style.margin = "8px 0";
    try {
      katexLib.render(expr.trim(), span, {
        displayMode,
        throwOnError: false,
        strict: false,
        trust: false
      });
    } catch {
      span.textContent = token;
    }
    container.appendChild(span);
    lastIndex = regex.lastIndex;
  }

  if (lastIndex < raw.length) {
    appendTextWithLineBreaks(container, raw.slice(lastIndex));
  }
}

function appendTextWithLineBreaks(container, str) {
  const lines = str.split("\n");
  lines.forEach((line, idx) => {
    if (idx > 0) container.appendChild(document.createElement("br"));
    container.appendChild(document.createTextNode(line));
  });
}

// Parse verifiedSolution text into structured steps if numbered/multiline
export function parseSolutionIntoSteps(solutionText) {
  const raw = String(solutionText || "").trim();
  if (!raw) return [];
  const byLines = raw
    .split(/\n+/)
    .map(l => l.replace(/^(?:step\s*\d+[:.)-]*|\d+[.)]\s*|[-•]\s*)/i, "").trim())
    .filter(Boolean);
  if (byLines.length >= 2) return byLines;
  const bySentences = raw.split(/(?<=[.!?])\s+(?=[A-Z0-9])/).map(s => s.trim()).filter(Boolean);
  return bySentences.length >= 2 ? bySentences : [raw];
}

// Crisp Lucide-style SVG Icon Factory (safe SVG DOM creation, zero emojis)
const ICON_PATHS = {
  home: '<path d="M3 10.5L12 3l9 7.5"/><path d="M5 9.5V20a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1V9.5"/><path d="M9 21v-6h6v6"/>',
  search: '<circle cx="11" cy="11" r="7.5"/><path d="m20 20-3.8-3.8"/>',
  compass: '<circle cx="12" cy="12" r="9"/><polygon points="16 8 14 14 8 16 10 10 16 8"/>',
  chat: '<path d="M21 12a8 8 0 0 1-8 8H5l-2 2 1-4.5A8 8 0 1 1 21 12Z"/><path d="M8.5 11.5h7"/><path d="M8.5 15h4.5"/>',
  practice: '<rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 7h6"/><path d="m9 12 2 2 4-4"/><path d="M9 17h6"/>',
  chart: '<path d="M4 20h16"/><rect x="6" y="12" width="3" height="6" rx="1"/><rect x="11" y="8" width="3" height="10" rx="1"/><rect x="16" y="4" width="3" height="14" rx="1"/>',
  bookmark: '<path d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1Z"/>',
  bookmarkFilled: '<path fill="currentColor" d="M6 3h12a1 1 0 0 1 1 1v17l-7-4-7 4V4a1 1 0 0 1 1-1Z"/>',
  notes: '<path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9Z"/><path d="M14 3v6h6"/><path d="M8 13h8"/><path d="M8 17h5"/>',
  camera: '<path d="M4 7h3l2-2h6l2 2h3a1 1 0 0 1 1 1v10a2 2 0 0 1-2 2H4a2 2 0 0 1-2-2V8a1 1 0 0 1 1-1Z"/><circle cx="12" cy="13" r="3.5"/>',
  sparkles: '<path d="m12 3 1.6 4.4L18 9l-4.4 1.6L12 15l-1.6-4.4L6 9l4.4-1.6L12 3Z"/><path d="m19 15 .8 2.2L22 18l-2.2.8L19 21l-.8-2.2L16 18l2.2-.8L19 15Z"/>',
  bell: '<path d="M18 8a6 6 0 1 0-12 0c0 7-3 8-3 8h18s-3-1-3-8"/><path d="M10.3 20a2 2 0 0 0 3.4 0"/>',
  sliders: '<path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h16"/><circle cx="9" cy="6" r="2" fill="var(--surface)"/><circle cx="15" cy="12" r="2" fill="var(--surface)"/><circle cx="10" cy="18" r="2" fill="var(--surface)"/>',
  shuffle: '<path d="M16 3h5v5"/><path d="M4 20 21 3"/><path d="M21 16v5h-5"/><path d="m15 15 6 6"/><path d="m4 4 5 5"/>',
  chevLeft: '<path d="m15 18-6-6 6-6"/>',
  chevRight: '<path d="m9 18 6-6-6-6"/>',
  chevDown: '<path d="m6 9 6 6 6-6"/>',
  check: '<path d="m5 12 5 5L20 7"/>',
  checkCircle: '<circle cx="12" cy="12" r="9"/><path d="m9 12 2 2 4-4"/>',
  xCircle: '<circle cx="12" cy="12" r="9"/><path d="m15 9-6 6"/><path d="m9 9 6 6"/>',
  close: '<path d="M18 6 6 18"/><path d="m6 6 12 12"/>',
  send: '<path d="m22 2-7 20-4-9-9-4 20-7Z"/><path d="M22 2 11 13"/>',
  bulb: '<path d="M9 18h6"/><path d="M10 22h4"/><path d="M12 2a7 7 0 0 0-4 12.7V16h8v-1.3A7 7 0 0 0 12 2Z"/>',
  play: '<polygon fill="currentColor" points="7 5 19 12 7 19 7 5"/>',
  flag: '<path d="M4 21V4"/><path d="M4 4h12l-2 4 2 4H4"/>',
  cap: '<path d="m2 10 10-5 10 5-10 5-10-5Z"/><path d="M6 12v5c0 1.7 2.7 3 6 3s6-1.3 6-3v-5"/>',
  book: '<path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v17H6.5A2.5 2.5 0 0 0 4 22V5.5Z"/><path d="M8 7h8"/>',
  sun: '<circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.9 4.9 1.4 1.4"/><path d="m17.7 17.7 1.4 1.4"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m4.9 19.1 1.4-1.4"/><path d="m17.7 6.3 1.4-1.4"/>',
  moon: '<path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8Z"/>',
  menu: '<path d="M4 6h16"/><path d="M4 12h16"/><path d="M4 18h16"/>',
  timer: '<circle cx="12" cy="13" r="8"/><path d="M12 9v4l2.5 2"/><path d="M9 2h6"/>',
  calendar: '<rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4"/><path d="M8 3v4"/><path d="M3 10h18"/>',
  crown: '<path d="m3 17 2-9 5 4 2-6 2 6 5-4 2 9H3Z"/><path d="M3 20h18"/>',
  shield: '<path d="M12 3 4 6v6c0 5 3.5 8.5 8 10 4.5-1.5 8-5 8-10V6l-8-3Z"/>',
  logout: '<path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><path d="m16 17 5-5-5-5"/><path d="M21 12H9"/>',
  plus: '<path d="M12 5v14"/><path d="M5 12h14"/>',
  trash: '<path d="M3 6h18"/><path d="M8 6V4h8v2"/><path d="M6 6l1 14h10l1-14"/>',
  edit: '<path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4Z"/>',
  atom: '<circle cx="12" cy="12" r="1.5" fill="currentColor"/><ellipse cx="12" cy="12" rx="9" ry="3.8"/><ellipse cx="12" cy="12" rx="9" ry="3.8" transform="rotate(60 12 12)"/><ellipse cx="12" cy="12" rx="9" ry="3.8" transform="rotate(120 12 12)"/>',
  flask: '<path d="M9 3h6"/><path d="M10 3v5.5L4.5 18a2 2 0 0 0 1.7 3h11.6a2 2 0 0 0 1.7-3L14 8.5V3"/>',
  sigma: '<path d="M18 5H6l6 7-6 7h12"/>',
  cpu: '<rect x="6" y="6" width="12" height="12" rx="2"/><path d="M9 2v4"/><path d="M15 2v4"/><path d="M9 18v4"/><path d="M15 18v4"/><path d="M2 9h4"/><path d="M2 15h4"/><path d="M18 9h4"/><path d="M18 15h4"/>',
  upload: '<path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="m17 8-5-5-5 5"/><path d="M12 3v12"/>',
  user: '<circle cx="12" cy="8" r="4"/><path d="M5 20a7 7 0 0 1 14 0"/>',
  settings: '<circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06A1.65 1.65 0 0 0 4.6 15a1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06A1.65 1.65 0 0 0 9 4.6a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06A1.65 1.65 0 0 0 19.4 9c.26.6.85 1 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z"/>'
};

export function icon(name, sizeClass = "") {
  const wrap = document.createElement("span");
  wrap.className = `ico ${sizeClass}`.trim();
  wrap.setAttribute("aria-hidden", "true");
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("viewBox", "0 0 24 24");
  svg.innerHTML = ICON_PATHS[name] || ICON_PATHS.book;
  wrap.appendChild(svg);
  return wrap;
}

export function subjectIconName(subjectName) {
  const s = String(subjectName || "").toLowerCase();
  if (s.includes("phys")) return "atom";
  if (s.includes("chem") || s.includes("bio")) return "flask";
  if (s.includes("math") || s.includes("aptitude") || s.includes("quant")) return "sigma";
  if (s.includes("comp") || s.includes("data") || s.includes("algo") || s.includes("oper") || s.includes("dbms") || s.includes("network") || s.includes("digital")) return "cpu";
  return "book";
}
