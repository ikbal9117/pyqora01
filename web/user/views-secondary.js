// Secondary Full-Parity Views for PYQora Web Student Workspace
// Covers: Categorized Exam Catalog, Subject->Chapters Drill-down, Practice Engine (Builder/Runner/Results),
// Persistent AI Chat + Photo PYQ Scanner, Progress + PYQ Intelligence, Bookmarks, Notes, and Modals.

import {
  EXAM_CATEGORIES,
  categoryGroupFor,
  resolvedSubBranches,
  resolvedSubjects,
  deduplicateSubjects,
  resolvedChapters,
  subjectsMatch,
  chaptersMatch
} from "../exam-catalog.js";
import {
  icon,
  subjectIconName,
  renderMathText,
  extractOptionKeyAndBody,
  parseOptionSet,
  isStudentAnswerCorrect,
  getTopicsForExam,
  computeTopicAnalytics
} from "./pyq-engine.js";
import { getAiQuotaSummary } from "./ai-service.js";

function mathDiv(className, text, style = "") {
  const d = document.createElement("div");
  if (className) d.className = className;
  if (style) d.style.cssText = style;
  renderMathText(d, text);
  return d;
}

function formatTimer(secs) {
  const s = Math.max(0, Math.floor(secs || 0));
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${String(m).padStart(2, "0")}:${String(r).padStart(2, "0")}`;
}

// ============================================================================
// 1. EXPLORE PYQs — SUBJECTS / CHAPTERS DRILL-DOWN / YEARS / ALL-EXAMS CATALOG
// ============================================================================
export function renderExploreSection(ctx) {
  const { state, el, actions, helpers } = ctx;
  const exam = helpers.getActiveExam();
  const branch = helpers.getActiveBranch(exam);
  const scopedQs = helpers.getScopedQuestions(exam, branch);
  const solvedIds = new Set(state.attempts.map(a => a.questionId));

  const wrap = el("div", { class: "col" });

  // If no active exam (All Exams mode), show categorized graphical exam browser
  if (!exam) {
    wrap.appendChild(renderExamCatalogBrowser(ctx, {
      title: "Explore All Exams",
      subtitle: "Choose an exam category to unlock branch-specific subjects, chapters, and verified PYQs.",
      showSkip: false
    }));
    return wrap;
  }

  const examTitle = branch ? `${exam.shortName} • ${branch}` : exam.shortName;
  const subjects = deduplicateSubjects([
    ...resolvedSubjects(exam, branch),
    ...scopedQs.map(q => q.subjectName)
  ]);

  // DIRECT SUBJECT -> CHAPTERS DRILL-DOWN (matches Android ExploreScreen)
  if (state.exploreOpenedSubject) {
    const subj = state.exploreOpenedSubject;
    const subjQs = scopedQs.filter(q => subjectsMatch(q.subjectName, subj));
    const chapterNames = resolvedChapters(exam, subj, subjQs);
    const chapters = chapterNames.map(ch => {
      const list = subjQs.filter(q => chaptersMatch(q.topicName, ch));
      return {
        topicName: ch,
        total: list.length,
        solved: list.filter(q => solvedIds.has(q.id)).length,
        questions: list
      };
    }).sort((a, b) => (b.total - a.total) || a.topicName.localeCompare(b.topicName));

    const subjSolved = subjQs.filter(q => solvedIds.has(q.id)).length;
    const subjPct = subjQs.length ? Math.round((subjSolved * 100) / subjQs.length) : 0;

    wrap.appendChild(el("div", { class: "card col" },
      el("div", { class: "between" },
        el("div", { class: "row" },
          el("button", {
            class: "btn-sm",
            onClick: () => { state.exploreOpenedSubject = null; actions.render(); }
          }, icon("chevLeft", "ico-sm"), "All Subjects"),
          el("div", { class: "col-sm" },
            el("h2", { style: "font-size:18px;" }, subj),
            el("span", { class: "muted" }, `${examTitle} • ${chapters.length} Chapters • ${subjSolved}/${subjQs.length} solved (${subjPct}%)`)
          )
        ),
        el("div", { class: "row" },
          el("button", {
            class: "btn-soft btn-sm",
            disabled: !subjQs.length,
            onClick: () => {
              state.fSubject = subj;
              state.fChapter = "All chapters";
              state.exploreMode = "workspace";
              state.activeQuestionIndex = 0;
              state.tab = "home";
              actions.resetSolver();
              actions.render();
            }
          }, icon("book", "ico-sm"), "Browse in Solver"),
          el("button", {
            class: "btn-primary btn-sm",
            disabled: !subjQs.length,
            onClick: () => actions.startPracticeSession({
              examId: exam.id,
              subBranch: branch,
              subjectName: subj,
              topicName: "All chapters",
              yearFilter: null,
              questionTypeFilter: "All types",
              statusFilter: "All status",
              questionCount: 0, // All chapters mixed
              timedMode: false,
              durationMinutes: 15,
              immediateFeedback: true,
              aiGeneratedMode: false
            })
          }, icon("shuffle", "ico-sm"), `Practice All Chapters Mixed (${subjQs.length})`)
        )
      ),
      el("div", { class: "progress-track" },
        el("div", { class: "progress-fill", style: `width:${subjPct}%` })
      )
    ));

    if (!chapters.length) {
      wrap.appendChild(el("div", { class: "card muted" }, `No chapters configured yet for ${subj}.`));
      return wrap;
    }

    const chList = el("div", { class: "col" });
    chapters.forEach((ch, idx) => {
      const pct = ch.total ? Math.round((ch.solved * 100) / ch.total) : 0;
      chList.appendChild(el("div", { class: "chapter-row-card" },
        el("div", { class: "between" },
          el("div", { class: "col-sm", style: "flex:1; min-width:180px;" },
            el("div", { style: "font-weight:700; font-size:14.5px;" }, `${idx + 1}. ${ch.topicName}`),
            el("div", { class: "muted tabular" }, `${ch.solved} / ${ch.total} solved (${pct}%)`)
          ),
          el("div", { class: "row" },
            el("button", {
              class: "btn-ghost btn-sm",
              title: "View Topic Trends",
              onClick: () => {
                state.intelTopic = ch.topicName;
                state.progressSubTab = "intelligence";
                state.tab = "progress";
                actions.render();
              }
            }, icon("chart", "ico-sm"), "Trends"),
            el("button", {
              class: "btn-sm",
              disabled: !ch.total,
              onClick: () => {
                state.fSubject = subj;
                state.fChapter = ch.topicName;
                state.activeQuestionIndex = 0;
                state.tab = "home";
                actions.resetSolver();
                actions.render();
              }
            }, "Solve"),
            el("button", {
              class: "btn-primary btn-sm",
              disabled: !ch.total,
              onClick: () => actions.startPracticeSession({
                examId: exam.id,
                subBranch: branch,
                subjectName: subj,
                topicName: ch.topicName,
                yearFilter: null,
                questionTypeFilter: "All types",
                statusFilter: "All status",
                questionCount: Math.min(ch.total, 10),
                timedMode: false,
                durationMinutes: 10,
                immediateFeedback: true,
                aiGeneratedMode: false
              })
            }, icon("play", "ico-sm"), "Practice")
          )
        ),
        el("div", { class: "progress-track" },
          el("div", { class: "progress-fill blue", style: `width:${pct}%` })
        )
      ));
    });
    wrap.appendChild(chList);
    return wrap;
  }

  // EXPLORE HEADER + SUBTABS (Subjects | Years | All Chapters)
  wrap.appendChild(el("div", { class: "between" },
    el("div", { class: "col-sm" },
      el("h2", {}, `Explore ${examTitle} Archive`),
      el("span", { class: "muted" }, "Tap any subject to open all chapters with progress bars, or browse by year.")
    ),
    el("div", { class: "row" },
      ...[["subjects", "Subjects"], ["years", "Years"], ["chapters", "All Chapters"]].map(([id, label]) =>
        el("button", {
          class: "btn-sm " + (state.exploreSubTab === id ? "btn-primary" : ""),
          onClick: () => { state.exploreSubTab = id; state.exploreYearFilter = null; actions.render(); }
        }, label)
      )
    )
  ));

  if (state.exploreSubTab === "subjects") {
    const grid = el("div", { class: "grid-3" });
    subjects.forEach(subj => {
      const subjQs = scopedQs.filter(q => subjectsMatch(q.subjectName, subj));
      const chCount = resolvedChapters(exam, subj, subjQs).length;
      const solved = subjQs.filter(q => solvedIds.has(q.id)).length;
      const pct = subjQs.length ? Math.round((solved * 100) / subjQs.length) : 0;

      grid.appendChild(el("div", {
        class: "subject-card",
        onClick: () => { state.exploreOpenedSubject = subj; actions.render(); }
      },
        el("div", { class: "between" },
          el("div", { class: "row", style: "min-width:0; flex:1;" },
            el("div", { class: "exam-badge-icon" }, icon(subjectIconName(subj))),
            el("div", { class: "col-sm", style: "min-width:0;" },
              el("div", { style: "font-weight:600; font-size:14.5px;" }, subj),
              el("div", { class: "muted" }, `${chCount} chapters • ${subjQs.length} PYQs`)
            )
          ),
          el("span", { class: "pill pill-blue mono tabular" }, subjQs.length ? `${pct}%` : "0%")
        ),
        el("div", { class: "progress-track" },
          el("div", { class: "progress-fill blue", style: `width:${pct}%` })
        ),
        el("div", { class: "between" },
          el("span", { class: "muted mono tabular", style: "font-size:12px;" }, `${solved}/${subjQs.length} solved`),
          el("span", { style: "font-size:12.5px; font-weight:600; color:var(--primary);" }, "Open Chapters →")
        )
      ));
    });
    wrap.appendChild(grid);
  } else if (state.exploreSubTab === "years") {
    const yearMap = new Map();
    scopedQs.forEach(q => {
      const yr = Number(q.year);
      if (!yr) return;
      if (!yearMap.has(yr)) yearMap.set(yr, []);
      yearMap.get(yr).push(q);
    });
    const years = [...yearMap.keys()].sort((a, b) => b - a);
    if (!years.length) {
      wrap.appendChild(el("div", { class: "card muted" }, `No verified year-wise papers available for ${examTitle} yet.`));
    } else if (state.exploreYearFilter) {
      const list = yearMap.get(state.exploreYearFilter) || [];
      wrap.appendChild(el("div", { class: "between" },
        el("h3", {}, `${examTitle} ${state.exploreYearFilter} Paper (${list.length} PYQs)`),
        el("button", { class: "btn-sm", onClick: () => { state.exploreYearFilter = null; actions.render(); } }, "← All Years")
      ));
      list.forEach((q, idx) => {
        wrap.appendChild(el("div", {
          class: "chapter-row-card",
          style: "cursor:pointer;",
          onClick: () => actions.openQuestionInWorkspace(q, list)
        },
          el("div", { class: "between" },
            el("div", { class: "row" },
              el("span", { class: "pill pill-blue" }, `Q${idx + 1}`),
              el("span", { class: "pill" }, q.subjectName),
              el("span", { class: "pill" }, q.topicName),
              el("span", { class: "pill pill-indigo" }, q.questionType === "NUMERICAL" ? "NAT" : (q.questionType || "MCQ"))
            ),
            solvedIds.has(q.id) ? el("span", { class: "pill pill-emerald" }, "Solved") : null
          ),
          mathDiv("muted", String(q.questionText || "").slice(0, 220), "color:var(--text); font-size:14px;")
        ));
      });
    } else {
      const grid = el("div", { class: "grid-2" });
      years.forEach(yr => {
        const list = yearMap.get(yr);
        const solved = list.filter(q => solvedIds.has(q.id)).length;
        const pct = Math.round((solved * 100) / Math.max(1, list.length));
        grid.appendChild(el("div", {
          class: "subject-card",
          onClick: () => { state.exploreYearFilter = yr; actions.render(); }
        },
          el("div", { class: "between" },
            el("div", { class: "row" },
              el("div", { class: "exam-badge-icon" }, icon("calendar")),
              el("div", { class: "col-sm" },
                el("div", { style: "font-weight:700; font-size:15px;" }, `${examTitle} ${yr}`),
                el("div", { class: "muted" }, `${list.length} Verified PYQs`)
              )
            ),
            el("span", { class: "pill pill-emerald tabular" }, `${pct}%`)
          ),
          el("div", { class: "progress-track" },
            el("div", { class: "progress-fill", style: `width:${pct}%` })
          )
        ));
      });
      wrap.appendChild(grid);
    }
  } else {
    // All chapters across exam
    const allChapters = [];
    subjects.forEach(subj => {
      const sQs = scopedQs.filter(q => subjectsMatch(q.subjectName, subj));
      resolvedChapters(exam, subj, sQs).forEach(ch => {
        const list = sQs.filter(q => chaptersMatch(q.topicName, ch));
        allChapters.push({ subject: subj, topicName: ch, total: list.length, solved: list.filter(q => solvedIds.has(q.id)).length });
      });
    });
    allChapters.sort((a, b) => b.total - a.total || a.topicName.localeCompare(b.topicName));
    if (!allChapters.length) {
      wrap.appendChild(el("div", { class: "card muted" }, "Chapters will appear as soon as questions are added."));
    } else {
      allChapters.forEach((ch, idx) => {
        const pct = ch.total ? Math.round((ch.solved * 100) / ch.total) : 0;
        wrap.appendChild(el("div", { class: "chapter-row-card" },
          el("div", { class: "between" },
            el("div", { class: "col-sm" },
              el("div", { style: "font-weight:700;" }, `${idx + 1}. ${ch.topicName}`),
              el("span", { class: "muted" }, `${ch.subject} • ${ch.solved}/${ch.total} solved`)
            ),
            el("div", { class: "row" },
              el("button", {
                class: "btn-sm",
                disabled: !ch.total,
                onClick: () => {
                  state.fSubject = ch.subject;
                  state.fChapter = ch.topicName;
                  state.activeQuestionIndex = 0;
                  state.tab = "home";
                  actions.resetSolver();
                  actions.render();
                }
              }, "Open"),
              el("button", {
                class: "btn-primary btn-sm",
                disabled: !ch.total,
                onClick: () => actions.startPracticeSession({
                  examId: exam.id,
                  subBranch: branch,
                  subjectName: ch.subject,
                  topicName: ch.topicName,
                  questionCount: Math.min(ch.total, 10),
                  timedMode: false,
                  durationMinutes: 10,
                  immediateFeedback: true,
                  aiGeneratedMode: false
                })
              }, icon("play", "ico-sm"), "Practice")
            )
          ),
          el("div", { class: "progress-track" },
            el("div", { class: "progress-fill blue", style: `width:${pct}%` })
          )
        ));
      });
    }
  }
  return wrap;
}

// ============================================================================
// 2. CATEGORIZED EXAM CATALOG BROWSER (Onboarding & Change Exam Modal)
// ============================================================================
export function renderExamCatalogBrowser(ctx, { title, subtitle, showSkip }) {
  const { state, el, actions } = ctx;
  const wrap = el("div", { class: "col" });
  const chosenExam = state.exams.find(e => e.id === state.pickExamId) || null;
  const chosenBranches = chosenExam ? resolvedSubBranches(chosenExam) : [];

  wrap.appendChild(el("div", { class: "card col" },
    el("div", { class: "between" },
      el("div", { class: "col-sm" },
        el("h2", {}, title),
        el("p", { class: "muted" }, subtitle)
      ),
      showSkip ? el("button", {
        class: "btn-soft btn-sm",
        onClick: () => actions.saveExamSelection(null, null)
      }, "Skip — Browse All Exams") : null
    ),
    el("input", {
      type: "search",
      placeholder: "Search exams (JEE, GATE, NEET, UPSC, SSC, 11th, 9th...)",
      value: state.examSearch,
      onInput: (e) => { state.examSearch = e.target.value; actions.render(); }
    }),
    el("div", { class: "row" },
      el("button", {
        class: "btn-sm " + (state.selectedCategoryId === "all" ? "btn-primary" : ""),
        onClick: () => { state.selectedCategoryId = "all"; actions.render(); }
      }, `All (${state.exams.length})`),
      ...EXAM_CATEGORIES.filter(c => state.exams.some(e => categoryGroupFor(e).id === c.id)).map(c => {
        const count = state.exams.filter(e => categoryGroupFor(e).id === c.id).length;
        return el("button", {
          class: "btn-sm " + (state.selectedCategoryId === c.id ? "btn-primary" : ""),
          onClick: () => { state.selectedCategoryId = c.id; actions.render(); }
        }, `${c.shortLabel} (${count})`);
      })
    )
  ));

  if (chosenExam && chosenBranches.length > 0) {
    const previewBranch = state.pickBranch || chosenBranches[0];
    const previewSubjs = resolvedSubjects(chosenExam, previewBranch);
    wrap.appendChild(el("div", { class: "card col", style: "border:1.5px solid var(--primary);" },
      el("div", { class: "between" },
        el("h3", {}, `Choose ${chosenExam.shortName} Sub-Branch`),
        el("button", { class: "btn-sm", onClick: () => { state.pickExamId = null; state.pickBranch = null; actions.render(); } }, "Cancel")
      ),
      el("div", { class: "row" },
        ...chosenBranches.map(b =>
          el("button", {
            class: "btn-sm " + (previewBranch === b ? "btn-primary" : ""),
            onClick: () => { state.pickBranch = b; actions.render(); }
          }, b)
        )
      ),
      el("div", { class: "muted" }, `Subjects (${previewSubjs.length}): ${previewSubjs.join(" • ")}`),
      el("div", { class: "row" },
        el("button", {
          class: "btn-primary",
          onClick: () => actions.saveExamSelection(chosenExam, previewBranch)
        }, `Confirm ${chosenExam.shortName} • ${previewBranch}`)
      )
    ));
  }

  const q = state.examSearch.trim().toLowerCase();
  const filtered = state.exams.filter(ex => {
    const catOk = state.selectedCategoryId === "all" || categoryGroupFor(ex).id === state.selectedCategoryId;
    const qOk = !q ||
      (ex.name || "").toLowerCase().includes(q) ||
      (ex.shortName || "").toLowerCase().includes(q) ||
      (ex.category || "").toLowerCase().includes(q) ||
      resolvedSubBranches(ex).some(b => b.toLowerCase().includes(q));
    return catOk && qOk;
  });

  if (!filtered.length) {
    wrap.appendChild(el("div", { class: "card muted" }, "No matching exams found."));
    return wrap;
  }

  EXAM_CATEGORIES.forEach(cat => {
    const group = filtered.filter(ex => categoryGroupFor(ex).id === cat.id);
    if (!group.length) return;
    wrap.appendChild(el("div", { class: "between", style: "margin-top:4px;" },
      el("h3", {}, `${cat.label} (${group.length})`),
      el("span", { class: "muted" }, cat.tagline)
    ));
    const grid = el("div", { class: "exam-grid" });
    group.forEach(ex => {
      const branches = resolvedSubBranches(ex);
      const subjs = resolvedSubjects(ex, branches[0] || null);
      const pyqCount = state.questions.filter(qn => qn.examId === ex.id).length;
      const isSelected = state.profile?.primaryExamId === ex.id || state.pickExamId === ex.id;
      grid.appendChild(el("div", {
        class: "exam-card" + (isSelected ? " selected" : ""),
        onClick: () => {
          if (branches.length > 0) {
            state.pickExamId = ex.id;
            state.pickBranch = (state.profile?.primaryExamId === ex.id && state.profile?.primarySubBranch) || branches[0];
            actions.render();
          } else {
            actions.saveExamSelection(ex, null);
          }
        }
      },
        el("div", { class: "exam-thumb" },
          el("img", { src: cat.thumb, alt: ex.name, loading: "lazy" }),
          el("div", { class: "exam-thumb-scrim" },
            el("div", { class: "between" },
              el("span", { class: "pill", style: "background:rgba(15,23,42,0.78); color:#fff; border:none; width:fit-content;" }, cat.shortLabel),
              isSelected ? el("span", { class: "pill", style: "background:#155eef; color:#fff; border:none;" }, icon("checkCircle", "ico-sm"), "Active") : null
            ),
            el("div", { class: "exam-thumb-title" }, ex.shortName || ex.name)
          )
        ),
        el("div", { class: "col-sm", style: "padding:12px 14px; flex:1;" },
          el("div", { style: "font-weight:600; font-size:13.5px;" }, ex.name),
          el("div", { class: "muted", style: "font-size:12px;" },
            branches.length ? `Branches: ${branches.slice(0, 5).join(", ")}` : subjs.slice(0, 3).join(" • ")
          ),
          el("div", { class: "between", style: "margin-top:auto; padding-top:6px;" },
            el("span", { class: "pill pill-blue mono tabular" }, pyqCount > 0 ? `${pyqCount} PYQs` : `${subjs.length} Subjects`),
            el("span", { style: isSelected ? "font-size:12px; font-weight:600; color:#8ca8ff;" : "font-size:12px; font-weight:600; color:var(--primary);" }, branches.length ? "Pick Branch →" : (isSelected ? "Selected ✓" : "Select →"))
          )
        )
      ));
    });
    wrap.appendChild(grid);
  });

  return wrap;
}

// ============================================================================
// 3. MY PRACTICE ENGINE (Builder, Active Runner w/ Timer & Early Finish, Results)
// ============================================================================
export function renderPracticeSection(ctx) {
  const { state, el, actions, helpers } = ctx;
  const session = state.practiceSession;

  if (session) {
    return session.finished
      ? renderPracticeResults(ctx, session)
      : renderPracticeRunner(ctx, session);
  }

  const exam = helpers.getActiveExam();
  const branch = helpers.getActiveBranch(exam);
  const scopedQs = helpers.getScopedQuestions(exam, branch);
  const solvedIds = new Set(state.attempts.map(a => a.questionId));
  const latestByQ = new Map();
  state.attempts.forEach(a => {
    const prev = latestByQ.get(a.questionId);
    const ts = a.attemptedAt?.seconds || 0;
    if (!prev || ts >= (prev.attemptedAt?.seconds || 0)) latestByQ.set(a.questionId, a);
  });
  const incorrectIds = new Set([...latestByQ.values()].filter(a => !a.correct).map(a => a.questionId));
  const bookmarkedIds = new Set(state.bookmarks.map(b => b.questionId));

  const subjects = ["All subjects", ...deduplicateSubjects([
    ...resolvedSubjects(exam, branch),
    ...scopedQs.map(q => q.subjectName)
  ])];
  if (!subjects.some(s => s === state.pSubject)) state.pSubject = "All subjects";

  const chapterSubj = state.pSubject === "All subjects" ? null : state.pSubject;
  const chapters = ["All chapters", ...resolvedChapters(exam, chapterSubj, scopedQs).sort()];
  if (!chapters.includes(state.pChapter)) state.pChapter = "All chapters";

  const years = ["All years", ...[...new Set([
    ...scopedQs.map(q => q.year).filter(Boolean),
    ...(exam?.yearsAvailable || [])
  ])].sort((a, b) => b - a).map(String)];
  const types = ["All types", "MCQ", "MSQ", "NUMERICAL", "TEXT"];
  const statuses = ["All status", "Unattempted", "Solved", "Incorrect", "Bookmarked"];

  const matching = scopedQs.filter(q => {
    if (state.pSubject !== "All subjects" && !subjectsMatch(q.subjectName, state.pSubject)) return false;
    if (state.pChapter !== "All chapters" && !chaptersMatch(q.topicName, state.pChapter)) return false;
    if (state.pType !== "All types" && String(q.questionType || "MCQ").toUpperCase() !== state.pType) return false;
    if (state.pYear !== "All years" && String(q.year) !== state.pYear) return false;
    if (state.pStatus === "Unattempted" && solvedIds.has(q.id)) return false;
    if (state.pStatus === "Solved" && !solvedIds.has(q.id)) return false;
    if (state.pStatus === "Incorrect" && !incorrectIds.has(q.id)) return false;
    if (state.pStatus === "Bookmarked" && !bookmarkedIds.has(q.id)) return false;
    return true;
  });

  const makeSelect = (label, val, opts, onChange) => {
    const sel = el("select", { onChange: (e) => { onChange(e.target.value); actions.render(); } },
      ...opts.map(o => el("option", { value: o, selected: o === val }, o === "NUMERICAL" ? "NAT / Numerical" : o))
    );
    return el("div", { class: "col-sm" },
      el("label", { class: "muted", style: "font-size:12px; font-weight:600;" }, label),
      sel
    );
  };

  const examLabel = exam ? `${exam.shortName}${branch ? " • " + branch : ""}` : "All Exams";
  const countChoices = [5, 10, 20, 0];

  // Real Practice Performance Summary from Firestore attempts
  const scopedAttempts = exam ? state.attempts.filter(a => a.examId === exam.id) : state.attempts;
  const pracCorrect = scopedAttempts.filter(a => a.correct).length;
  const pracWrong = scopedAttempts.length - pracCorrect;
  const pracAcc = scopedAttempts.length ? Math.round((pracCorrect * 100) / scopedAttempts.length) : 0;
  const avgSec = scopedAttempts.length
    ? Math.round(scopedAttempts.reduce((acc, a) => acc + (Number(a.timeTakenSeconds) || 0), 0) / scopedAttempts.length)
    : 0;

  return el("div", { class: "col" },
    el("div", { class: "between" },
      el("div", { class: "col-sm" },
        el("h2", {}, `${examLabel} Practice Builder`),
        el("p", { class: "muted" }, "Build custom timed or untimed PYQ tests with instant check, MSQ multi-select, and early score completion.")
      ),
      el("span", { class: "pill pill-emerald mono tabular" }, `${matching.length} matching PYQs`)
    ),

    el("div", { class: "practice-split" },
      // Left 7-col Builder + Launch Cards
      el("div", { class: "col" },
        // 5-Dropdown Filter Card (matching Android PracticeScreen)
        el("div", { class: "card col" },
          el("div", { class: "grid-2" },
            makeSelect("Subject", state.pSubject, subjects, v => { state.pSubject = v; state.pChapter = "All chapters"; }),
            makeSelect("Chapter / Topic", state.pChapter, chapters, v => { state.pChapter = v; })
          ),
          el("div", { class: "grid-3" },
            makeSelect("Question Type", state.pType, types, v => { state.pType = v; }),
            makeSelect("Year", state.pYear, years, v => { state.pYear = v; }),
            makeSelect("Attempt Status", state.pStatus, statuses, v => { state.pStatus = v; })
          )
        ),

        // Session Options Card
        el("div", { class: "card col" },
          el("div", { class: "between" },
            el("div", { class: "col-sm" },
              el("strong", {}, "Question Count"),
              el("span", { class: "muted" }, "Choose a quick drill or attempt All matching PYQs.")
            ),
            el("div", { class: "row" },
              ...countChoices.map(cnt =>
                el("button", {
                  class: "btn-sm " + (state.pCount === cnt ? "btn-primary" : ""),
                  onClick: () => { state.pCount = cnt; actions.render(); }
                }, cnt === 0 ? `All (${matching.length})` : `${cnt}`)
              )
            )
          ),
          el("div", { class: "between", style: "padding-top:8px; border-top:1px solid var(--border);" },
            el("div", { class: "col-sm" },
              el("strong", {}, "Timed Test Mode"),
              el("span", { class: "muted" }, state.pTimed ? `${state.pDuration} min countdown timer` : "Self-paced untimed practice")
            ),
            el("button", {
              class: "btn-sm " + (state.pTimed ? "btn-primary" : ""),
              onClick: () => { state.pTimed = !state.pTimed; actions.render(); }
            }, icon("timer", "ico-sm"), state.pTimed ? "Timed: ON" : "Timed: OFF")
          ),
          state.pTimed ? el("div", { class: "row" },
            ...[5, 10, 15, 30].map(m =>
              el("button", {
                class: "btn-sm " + (state.pDuration === m ? "btn-soft" : ""),
                onClick: () => { state.pDuration = m; actions.render(); }
              }, `${m} mins`)
            )
          ) : null,
          el("div", { class: "between", style: "padding-top:8px; border-top:1px solid var(--border);" },
            el("div", { class: "col-sm" },
              el("strong", {}, "Instant Answer Check"),
              el("span", { class: "muted" }, state.pImmediate ? "Reveal verified key immediately on each question" : "Evaluate all answers at session end")
            ),
            el("button", {
              class: "btn-sm " + (state.pImmediate ? "btn-primary" : ""),
              onClick: () => { state.pImmediate = !state.pImmediate; actions.render(); }
            }, state.pImmediate ? "Instant Check: ON" : "Instant Check: OFF")
          )
        ),

        // Verified PYQ Launch + Supplemental AI Drill
        el("div", { class: "grid-2" },
          el("div", { class: "card col", style: "border-color:var(--emerald-border); background:var(--emerald-soft);" },
            el("span", { class: "pill pill-emerald", style: "width:fit-content;" }, icon("checkCircle", "ico-sm"), "Verified Official PYQs"),
            el("div", { style: "font-weight:600; font-size:15.5px; color:var(--emerald-on-soft);" },
              matching.length > 0 ? `${matching.length} verified PYQ(s) ready` : "No matching PYQs for these filters"
            ),
            el("p", { style: "font-size:13px; color:var(--emerald-on-soft); opacity:0.9;" },
              "Attempts sync directly to your PYQora Android & Web progress history."
            ),
            el("button", {
              class: "btn-primary",
              style: "margin-top:auto;",
              disabled: !matching.length || state.practiceLoading,
              onClick: () => actions.startPracticeSession({
                examId: exam?.id || "",
                subBranch: branch,
                subjectName: state.pSubject,
                topicName: state.pChapter,
                yearFilter: state.pYear === "All years" ? null : Number(state.pYear),
                questionTypeFilter: state.pType,
                statusFilter: state.pStatus,
                questionCount: state.pCount,
                timedMode: state.pTimed,
                durationMinutes: state.pDuration,
                immediateFeedback: state.pImmediate,
                aiGeneratedMode: false
              })
            }, icon("play", "ico-sm"), state.pCount === 0 && matching.length > 0 ? `Start Practice (All ${matching.length})` : "Start Verified Practice")
          ),

          el("div", { class: "card col" },
            el("span", { class: "pill pill-blue", style: "width:fit-content;" }, icon("sparkles", "ico-sm"), "Supplemental AI Drill"),
            el("div", { style: "font-weight:600; font-size:15.5px;" }, "Generate Extra AI Questions"),
            el("p", { class: "muted" }, "Need fresh conceptual drills? Generate up to 5 AI MCQs without affecting official PYQ stats."),
            el("button", {
              class: "btn-soft",
              style: "margin-top:auto;",
              disabled: state.practiceLoading,
              onClick: () => actions.startPracticeSession({
                examId: exam?.id || "",
                subBranch: branch,
                subjectName: state.pSubject,
                topicName: state.pChapter,
                questionTypeFilter: "MCQ",
                questionCount: state.pCount === 0 ? 5 : Math.min(5, state.pCount),
                timedMode: state.pTimed,
                durationMinutes: state.pDuration,
                immediateFeedback: state.pImmediate,
                aiGeneratedMode: true
              })
            }, icon("bulb", "ico-sm"), state.practiceLoading ? "Generating AI Drill..." : "Generate Supplemental Drill")
          )
        )
      ),

      // Right 5-col Practice Performance Summary (Dark Navy Banner + Stat Tiles)
      el("div", { class: "card col" },
        el("div", { class: "between" },
          el("h3", { style: "font-size:15.5px;" }, "Practice Performance"),
          el("span", { class: "pill mono tabular" }, `${examLabel}`)
        ),
        el("div", { class: "navy-banner" },
          el("div", { class: "col-sm", style: "gap:2px;" },
            el("span", { class: "navy-kicker" }, "Overall Accuracy"),
            el("div", { class: "navy-headline tabular" }, scopedAttempts.length ? `${pracAcc}%` : "—")
          ),
          el("div", { class: "col-sm", style: "gap:2px; text-align:right;" },
            el("span", { class: "navy-kicker" }, "Total Attempts"),
            el("div", { class: "navy-headline tabular" }, String(scopedAttempts.length))
          )
        ),
        el("div", { class: "grid-3" },
          el("div", { class: "card-compact", style: "border-radius:var(--radius-default); background:var(--emerald-soft); border:1px solid var(--emerald-border);" },
            el("div", { style: "font-size:11.5px; color:var(--emerald-on-soft); font-weight:500;" }, "Correct"),
            el("div", { class: "font-headline tabular", style: "font-size:22px; color:var(--emerald-on-soft);" }, String(pracCorrect))
          ),
          el("div", { class: "card-compact", style: "border-radius:var(--radius-default); background:var(--coral-soft); border:1px solid var(--coral-border);" },
            el("div", { style: "font-size:11.5px; color:var(--coral-on-soft); font-weight:500;" }, "Incorrect"),
            el("div", { class: "font-headline tabular", style: "font-size:22px; color:var(--coral-on-soft);" }, String(pracWrong))
          ),
          el("div", { class: "card-compact", style: "border-radius:var(--radius-default); background:var(--subtle); border:1px solid var(--border);" },
            el("div", { style: "font-size:11.5px; color:var(--text-secondary); font-weight:500;" }, "Avg Time"),
            el("div", { class: "font-headline tabular", style: "font-size:22px;" }, avgSec ? `${avgSec}s` : "—")
          )
        ),
        el("div", { class: "col-sm" },
          el("div", { class: "between" },
            el("span", { class: "muted" }, "Solved Archive Coverage"),
            el("span", { class: "mono tabular", style: "font-size:12px; font-weight:600;" }, `${scopedQs.filter(q => solvedIds.has(q.id)).length}/${scopedQs.length}`)
          ),
          el("div", { class: "progress-track" },
            el("div", { class: "progress-fill blue", style: `width:${scopedQs.length ? Math.round((scopedQs.filter(q => solvedIds.has(q.id)).length * 100) / scopedQs.length) : 0}%` })
          )
        ),
        incorrectIds.size > 0 ? el("button", {
          class: "btn-soft btn-sm",
          style: "width:100%;",
          onClick: () => { state.pStatus = "Incorrect"; actions.render(); }
        }, `Filter ${incorrectIds.size} Incorrect PYQ(s) to Retry`) : null
      )
    )
  );
}

function renderPracticeRunner(ctx, session) {
  const { state, el, actions } = ctx;
  const q = session.questions[session.currentIndex];
  if (!q) return el("div", { class: "card muted" }, "Session empty.");

  const qType = String(q.questionType || "MCQ").trim().toUpperCase();
  const isMsq = qType === "MSQ";
  const isChoice = (qType === "MCQ" || isMsq) && Array.isArray(q.options) && q.options.length > 0;
  const currentAns = session.answers[q.id] || "";
  const isEvaluated = session.submittedIds.has(q.id);
  const selectedSet = parseOptionSet(currentAns);
  const officialSet = parseOptionSet(q.officialAnswer);
  const answeredCount = session.questions.filter(item => Boolean(session.answers[item.id]?.trim())).length;

  const secsDisplay = session.config.timedMode
    ? Math.max(0, session.config.durationMinutes * 60 - session.elapsedSeconds)
    : session.elapsedSeconds;

  const pct = Math.round(((session.currentIndex + 1) * 100) / Math.max(1, session.questions.length));
  const aiExp = state.explanationCache[q.id] || null;

  const wrap = el("div", { class: "col" });

  // Top Session Bar with Timer + Finish & View Score early completion button
  wrap.appendChild(el("div", { class: "card card-compact col" },
    el("div", { class: "between" },
      el("div", { class: "row" },
        el("button", { class: "btn-sm", onClick: actions.exitPracticeSession }, icon("close", "ico-sm"), "Exit"),
        el("div", { class: "col-sm" },
          el("strong", {}, `${q.examShortName} ${q.year} • Q ${session.currentIndex + 1} / ${session.questions.length}`),
          el("span", { class: "muted tabular" }, `Answered: ${answeredCount}/${session.questions.length}${session.isAiGenerated ? " • AI Supplemental Drill" : ""}`)
        )
      ),
      el("div", { class: "row" },
        el("span", { class: "pill pill-blue mono tabular" }, icon("timer", "ico-sm"), formatTimer(secsDisplay)),
        el("button", {
          class: "btn-emerald btn-sm",
          onClick: actions.finishPracticeSession
        }, icon("checkCircle", "ico-sm"), "Finish & View Score")
      )
    ),
    el("div", { class: "progress-track" },
      el("div", { class: "progress-fill blue", style: `width:${pct}%` })
    )
  ));

  // Sub-tabs inside Runner: Question | AI Explanation
  wrap.appendChild(el("div", { class: "row" },
    el("button", {
      class: "btn-sm " + (session.activeTab === "question" ? "btn-primary" : ""),
      onClick: () => { session.activeTab = "question"; actions.render(); }
    }, "Question"),
    el("button", {
      class: "btn-sm " + (session.activeTab === "ai" ? "btn-primary" : ""),
      onClick: () => {
        session.activeTab = "ai";
        if (!state.explanationCache[q.id] && !state.explanationLoading) {
          actions.requestAiExplanation(q);
        }
        actions.render();
      }
    }, icon("sparkles", "ico-sm"), "Explain with AI")
  ));

  if (session.activeTab === "ai") {
    const aiCard = el("div", { class: "card col" });
    if (state.explanationLoading) {
      aiCard.appendChild(el("div", { class: "col" },
        el("div", { class: "skeleton", style: "height:22px; width:45%;" }),
        el("div", { class: "skeleton", style: "height:72px; width:100%;" }),
        el("div", { class: "skeleton", style: "height:72px; width:92%;" })
      ));
    } else if (state.explanationError) {
      aiCard.appendChild(el("div", { class: "alert-error" }, state.explanationError));
      aiCard.appendChild(el("button", { class: "btn-primary btn-sm", style: "width:fit-content;", onClick: () => actions.requestAiExplanation(q) }, "Retry AI Explanation"));
    } else if (aiExp) {
      aiCard.appendChild(el("div", { class: "result-banner correct" },
        el("div", {}, el("strong", {}, `Verified Answer: ${aiExp.answer}`))
      ));
      const steps = el("div", { class: "step-list" });
      (aiExp.solutionSteps || []).forEach((s, i) => {
        steps.appendChild(el("div", { class: "step-row" },
          el("span", { class: "step-num" }, String(i + 1)),
          mathDiv("step-content", s)
        ));
      });
      aiCard.appendChild(steps);
      if (aiExp.shortcutMethod) {
        aiCard.appendChild(el("div", { class: "formula-box" },
          el("strong", { style: "display:block; margin-bottom:4px;" }, "Exam-Hall Shortcut"),
          mathDiv("", aiExp.shortcutMethod)
        ));
      }
    } else {
      aiCard.appendChild(el("button", { class: "btn-primary", onClick: () => actions.requestAiExplanation(q) }, icon("sparkles", "ico-sm"), "Generate AI Explanation"));
    }
    wrap.appendChild(aiCard);
  } else {
    const card = el("div", { class: "question-card" },
      el("div", { class: "q-meta-tags" },
        el("span", { class: "pill pill-blue" }, q.subjectName),
        el("span", { class: "pill" }, q.topicName),
        el("span", { class: "pill pill-indigo" }, qType === "NUMERICAL" ? "NAT" : qType),
        q.difficulty ? el("span", { class: "pill" }, q.difficulty) : null
      ),
      mathDiv("q-stem", q.questionText),
      isMsq && isChoice ? el("div", { class: "msq-banner" }, "MSQ • Select one or more options, then click Check Official Answer") : null
    );

    if (isChoice) {
      const optList = el("div", { class: "options-list" });
      q.options.forEach((opt, idx) => {
        const { key, body } = extractOptionKeyAndBody(opt, idx);
        const isSel = isMsq ? selectedSet.has(key) : currentAns.trim().toUpperCase() === key;
        const isOff = officialSet.has(key);
        let cls = "option-item";
        if (isEvaluated && isOff) cls += " correct";
        else if (isEvaluated && isSel && !isOff) cls += " wrong";
        else if (isSel) cls += " selected";

        optList.appendChild(el("button", {
          class: cls,
          disabled: isEvaluated,
          onClick: () => {
            if (isMsq) {
              const next = new Set(selectedSet);
              if (next.has(key)) next.delete(key); else next.add(key);
              actions.selectPracticeAnswer(q.id, [...next].sort().join(", "), false);
            } else {
              actions.selectPracticeAnswer(q.id, key, true);
            }
          }
        },
          isMsq ? el("span", { class: "opt-checkbox" }, isSel ? "✓" : "") : null,
          el("span", { class: "opt-letter" + (isMsq ? " square" : "") }, key),
          mathDiv("opt-body", body),
          isEvaluated && isOff ? el("span", { class: "opt-status-ico" }, icon("checkCircle")) : null,
          isEvaluated && isSel && !isOff ? el("span", { class: "opt-status-ico" }, icon("xCircle")) : null
        ));
      });
      card.appendChild(optList);

      if (isMsq && session.config.immediateFeedback && !isEvaluated) {
        const selLabel = [...selectedSet].sort().join(", ");
        card.appendChild(el("button", {
          class: "btn-primary",
          disabled: !selectedSet.size,
          onClick: () => actions.selectPracticeAnswer(q.id, selLabel, true)
        }, selLabel ? `Check Official Answer (${selLabel})` : "Check Official Answer"));
      }
    } else {
      const inp = el("input", {
        type: "text",
        placeholder: qType === "NUMERICAL" ? "Enter numerical answer (NAT)..." : "Enter your answer...",
        value: currentAns,
        disabled: isEvaluated,
        onInput: (e) => { session.answers[q.id] = e.target.value; }
      });
      card.appendChild(inp);
      if (session.config.immediateFeedback && !isEvaluated) {
        card.appendChild(el("button", {
          class: "btn-primary",
          style: "width:fit-content;",
          onClick: () => actions.selectPracticeAnswer(q.id, (session.answers[q.id] || "").trim(), true)
        }, "Check Official Answer"));
      }
    }

    if (isEvaluated) {
      const ok = isStudentAnswerCorrect(q, currentAns);
      card.appendChild(el("div", { class: "result-banner " + (ok ? "correct" : "wrong") },
        el("div", { class: "col-sm" },
          el("strong", {}, ok ? `Correct! Official Answer: ${q.officialAnswer}` : `Incorrect • Official Answer: ${q.officialAnswer}`),
          q.verifiedSolution ? mathDiv("", q.verifiedSolution) : null
        )
      ));
    }

    wrap.appendChild(card);
  }

  // Question Navigator & Prev/Next Footer
  wrap.appendChild(el("div", { class: "card card-compact col" },
    el("div", { class: "between" },
      el("button", {
        disabled: session.currentIndex === 0,
        onClick: () => { session.currentIndex--; session.activeTab = "question"; actions.render(); }
      }, icon("chevLeft", "ico-sm"), "Previous"),
      session.currentIndex < session.questions.length - 1
        ? el("button", {
          class: "btn-primary",
          onClick: () => { session.currentIndex++; session.activeTab = "question"; actions.render(); }
        }, "Next", icon("chevRight", "ico-sm"))
        : el("button", {
          class: "btn-emerald",
          onClick: actions.finishPracticeSession
        }, icon("checkCircle", "ico-sm"), "Finish & View Score")
    ),
    el("div", { class: "q-palette" },
      ...session.questions.map((item, idx) => {
        const isCurr = idx === session.currentIndex;
        const isAns = Boolean(session.answers[item.id]?.trim());
        return el("button", {
          class: "q-dot-btn" + (isCurr ? " current" : (isAns ? " answered" : "")),
          onClick: () => { session.currentIndex = idx; session.activeTab = "question"; actions.render(); }
        }, String(idx + 1));
      })
    )
  ));

  return wrap;
}

function renderPracticeResults(ctx, session) {
  const { el, actions } = ctx;
  const total = session.questions.length;
  let attempted = 0, correct = 0, wrong = 0;
  session.questions.forEach(q => {
    const ans = (session.answers[q.id] || "").trim();
    if (!ans) return;
    attempted++;
    if (isStudentAnswerCorrect(q, ans)) correct++; else wrong++;
  });
  const acc = attempted ? Math.round((correct * 100) / attempted) : 0;

  return el("div", { class: "col" },
    el("div", { class: "card col" },
      el("div", { class: "between" },
        el("div", { class: "col-sm" },
          el("h2", {}, "Practice Session Completed"),
          el("span", { class: "muted" }, `Time spent: ${formatTimer(session.elapsedSeconds)} • ${attempted} of ${total} answered`)
        ),
        el("div", { class: "row" },
          (wrong > 0 || attempted < total) ? el("button", {
            class: "btn-soft",
            onClick: actions.retryIncorrectPractice
          }, "Retry Incorrect / Unanswered") : null,
          el("button", { class: "btn-primary", onClick: actions.exitPracticeSession }, "Back to Practice")
        )
      ),
      el("div", { class: "navy-banner" },
        el("div", { class: "col-sm", style: "gap:2px;" },
          el("span", { class: "navy-kicker" }, "Final Score"),
          el("div", { class: "navy-headline tabular" }, `${correct} / ${total}`)
        ),
        el("div", { class: "col-sm", style: "gap:2px; text-align:right;" },
          el("span", { class: "navy-kicker" }, "Session Accuracy"),
          el("div", { class: "navy-headline tabular" }, `${acc}%`)
        )
      ),
      el("div", { class: "grid-4" },
        el("div", { class: "stat-card" },
          el("div", { class: "stat-icon", style: "background:var(--emerald-soft); color:var(--emerald);" }, icon("checkCircle")),
          el("div", {}, el("div", { class: "stat-val tabular" }, `${correct}/${total}`), el("div", { class: "stat-label" }, "Correct"))
        ),
        el("div", { class: "stat-card" },
          el("div", { class: "stat-icon", style: "background:var(--coral-soft); color:var(--coral);" }, icon("xCircle")),
          el("div", {}, el("div", { class: "stat-val tabular" }, String(wrong)), el("div", { class: "stat-label" }, "Incorrect"))
        ),
        el("div", { class: "stat-card" },
          el("div", { class: "stat-icon", style: "background:var(--primary-soft); color:var(--primary);" }, icon("chart")),
          el("div", {}, el("div", { class: "stat-val tabular" }, `${acc}%`), el("div", { class: "stat-label" }, "Accuracy"))
        ),
        el("div", { class: "stat-card" },
          el("div", { class: "stat-icon", style: "background:var(--amber-soft); color:var(--amber);" }, icon("timer")),
          el("div", {}, el("div", { class: "stat-val tabular" }, formatTimer(session.elapsedSeconds)), el("div", { class: "stat-label" }, "Duration"))
        )
      )
    ),
    el("h3", {}, "Question Breakdown"),
    ...session.questions.map((q, idx) => {
      const ans = (session.answers[q.id] || "").trim();
      const ok = ans && isStudentAnswerCorrect(q, ans);
      return el("div", {
        class: "chapter-row-card",
        style: "cursor:pointer;",
        onClick: () => {
          actions.exitPracticeSession();
          actions.openQuestionInWorkspace(q, session.questions);
        }
      },
        el("div", { class: "between" },
          el("div", { class: "row" },
            el("span", { class: "pill pill-blue" }, `Q${idx + 1}`),
            el("span", { class: "pill" }, `${q.examShortName} ${q.year}`),
            el("span", { class: "pill" }, q.topicName)
          ),
          el("span", { class: "pill " + (!ans ? "" : (ok ? "pill-emerald" : "pill-coral")) },
            !ans ? "Skipped" : (ok ? `Correct (${ans})` : `Your: ${ans} • Key: ${q.officialAnswer}`)
          )
        ),
        mathDiv("", String(q.questionText || "").slice(0, 220))
      );
    })
  );
}

// ============================================================================
// 4. AI CHAT & SCAN PHOTO PYQ (Full Android AiChatAndScanScreen Parity)
// ============================================================================
export function renderAiChatAndScanSection(ctx) {
  const { state, el, actions } = ctx;
  const quota = getAiQuotaSummary(state.profile, state.isAdmin);

  const wrap = el("div", { class: "col" });
  wrap.appendChild(el("div", { class: "between" },
    el("div", { class: "col-sm" },
      el("h2", {}, "PYQora AI Doubt Assistant"),
      el("span", { class: "muted" }, quota.unlimited ? "Admin • Unlimited AI queries" : `Daily AI usage: ${quota.used} / ${quota.limit} queries`)
    ),
    el("div", { class: "row" },
      el("button", {
        class: "btn-sm " + (state.aiPageMode === "chat" ? "btn-primary" : ""),
        onClick: () => { state.aiPageMode = "chat"; actions.render(); }
      }, icon("chat", "ico-sm"), "AI Doubt Chat"),
      el("button", {
        class: "btn-sm " + (state.aiPageMode === "scan" ? "btn-primary" : ""),
        onClick: () => { state.aiPageMode = "scan"; actions.render(); }
      }, icon("camera", "ico-sm"), "Scan Photo PYQ")
    )
  ));

  if (state.aiPageMode === "scan") {
    wrap.appendChild(renderPhotoScanPane(ctx));
    return wrap;
  }

  // Persistent Multi-Session Chat Layout
  const sessionsCol = el("div", { class: "chat-sessions-col" },
    el("button", {
      class: "btn-primary btn-sm",
      style: "width:100%;",
      onClick: () => actions.startOrOpenChatSession(null)
    }, icon("plus", "ico-sm"), "New Study Chat")
  );
  if (!state.chatSessions.length) {
    sessionsCol.appendChild(el("div", { class: "muted", style: "padding:10px 6px;" }, "Your synced Android & Web chat threads appear here."));
  } else {
    state.chatSessions.forEach(sess => {
      sessionsCol.appendChild(el("button", {
        class: "chat-session-btn" + (sess.id === state.activeChatSessionId ? " active" : ""),
        onClick: () => actions.selectChatSession(sess.id)
      },
        el("div", { style: "font-weight:700; font-size:13px; width:100%; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;" }, sess.title || "PYQ Doubt"),
        el("div", { class: "muted", style: "font-size:11.5px; width:100%; overflow:hidden; text-overflow:ellipsis; white-space:nowrap;" }, sess.lastMessagePreview || `${sess.messageCount || 0} messages`)
      ));
    });
  }

  const msgScroll = el("div", { class: "chat-messages-scroll" });
  if (!state.activeChatMessages.length && state.streamingChatText === null) {
    msgScroll.appendChild(el("div", { class: "col", style: "margin:auto; text-align:center; max-width:420px; align-items:center;" },
      el("div", { class: "ai-avatar-badge", style: "width:48px; height:48px;" }, icon("sparkles", "ico-lg")),
      el("h3", {}, "Ask PYQora AI Anything"),
      el("p", { class: "muted" }, "Get step-by-step derivations, alternative shortcuts, formula breakdowns, or upload a question photo.")
    ));
  } else {
    state.activeChatMessages.forEach(m => {
      const bubble = el("div", { class: "chat-bubble " + (m.role === "user" ? "user" : "assistant") });
      if (m.hasImage) {
        bubble.appendChild(el("div", { style: "font-size:11.5px; font-weight:700; opacity:0.85; margin-bottom:4px;" }, "[Attached question image]"));
      }
      bubble.appendChild(mathDiv("", m.content));
      msgScroll.appendChild(bubble);
    });
  }
  if (state.streamingChatText !== null) {
    const sb = el("div", { class: "chat-bubble assistant", style: "border-color:var(--primary);" },
      el("div", { style: "font-size:11.5px; font-weight:700; color:var(--primary); margin-bottom:4px;" }, "PYQora AI is thinking..."),
      mathDiv("", state.streamingChatText || "Analyzing context...")
    );
    msgScroll.appendChild(sb);
  }
  if (state.chatError) {
    msgScroll.appendChild(el("div", { class: "alert-error" }, state.chatError));
  }

  const fileIn = el("input", {
    type: "file",
    accept: "image/*",
    class: "hidden",
    onChange: (e) => {
      const f = e.target.files?.[0];
      if (f) { state.chatImageFile = f; actions.render(); }
    }
  });
  const promptIn = el("input", {
    type: "text",
    placeholder: "Ask a follow-up question, derivation, or shortcut...",
    value: state.chatInputDraft,
    onInput: (e) => { state.chatInputDraft = e.target.value; },
    onKeydown: (e) => {
      if (e.key === "Enter" && !e.shiftKey) {
        e.preventDefault();
        actions.sendFullChatMessage();
      }
    }
  });

  const quickChips = [
    "Why is the official option correct?",
    "Explain in simple words",
    "Give an exam-hall shortcut",
    "Why are other options wrong?"
  ];

  const mainCol = el("div", { class: "chat-main-col" },
    msgScroll,
    el("div", { class: "chat-composer" },
      el("div", { class: "row" },
        ...quickChips.map(qp =>
          el("button", {
            class: "btn-sm",
            style: "font-size:12px;",
            disabled: state.streamingChatText !== null,
            onClick: () => { state.chatInputDraft = qp; actions.sendFullChatMessage(); }
          }, qp)
        )
      ),
      state.chatImageFile ? el("div", { class: "between", style: "padding:6px 10px; border-radius:8px; background:var(--primary-soft);" },
        el("span", { style: "font-size:12.5px; font-weight:600; color:var(--primary-on-soft);" }, `Attached: ${state.chatImageFile.name}`),
        el("button", { class: "btn-ghost btn-sm", onClick: () => { state.chatImageFile = null; actions.render(); } }, icon("close", "ico-sm"))
      ) : null,
      el("div", { class: "row", style: "flex-wrap:nowrap;" },
        fileIn,
        el("button", {
          class: "btn-icon",
          title: "Attach question image",
          onClick: () => fileIn.click()
        }, icon("camera", "ico-sm")),
        promptIn,
        el("button", {
          class: "btn-primary",
          disabled: state.streamingChatText !== null,
          onClick: actions.sendFullChatMessage
        }, icon("send", "ico-sm"), "Send")
      )
    )
  );

  requestAnimationFrame(() => { msgScroll.scrollTop = msgScroll.scrollHeight; });
  wrap.appendChild(el("div", { class: "chat-layout" }, sessionsCol, mainCol));
  return wrap;
}

function renderPhotoScanPane(ctx) {
  const { state, el, actions } = ctx;
  const fileIn = el("input", {
    type: "file",
    accept: "image/*",
    class: "hidden",
    onChange: (e) => {
      const f = e.target.files?.[0];
      if (f) {
        state.scanFile = f;
        state.scanPreviewUrl = URL.createObjectURL(f);
        actions.render();
      }
    }
  });

  const card = el("div", { class: "card col" },
    el("h3", {}, "Identify & Solve a Past Question"),
    el("p", { class: "muted" }, "Upload a photo of any question or paste its text. PYQora extracts equations via Vision OCR, checks our verified PYQ archive for exact/near/conceptual matches, and provides a grounded AI solution."),
    fileIn,
    el("div", { class: "row" },
      el("button", { class: "btn-soft", onClick: () => fileIn.click() }, icon("upload", "ico-sm"), "Upload Question Photo"),
      state.scanFile ? el("button", {
        class: "btn-sm",
        onClick: () => { state.scanFile = null; state.scanPreviewUrl = ""; actions.render(); }
      }, "Remove Photo") : null
    ),
    state.scanPreviewUrl ? el("img", { src: state.scanPreviewUrl, class: "q-stem-image", alt: "Uploaded question preview" }) : null,
    el("textarea", {
      placeholder: "Or paste / type the question text here (e.g., A Carnot engine operates between 600 K and 300 K...)",
      value: state.scanText,
      onInput: (e) => { state.scanText = e.target.value; }
    }),
    el("div", { class: "row" },
      el("button", {
        class: "btn-primary",
        disabled: state.scanLoading,
        onClick: actions.runPhotoIdentifyPipeline
      }, icon("search", "ico-sm"), state.scanLoading ? (state.scanStep || "Analyzing...") : "Identify & Solve"),
      state.scanResult ? el("button", {
        onClick: () => { state.scanResult = null; state.scanError = ""; state.scanText = ""; state.scanFile = null; state.scanPreviewUrl = ""; actions.render(); }
      }, "Reset") : null
    ),
    state.scanError ? el("div", { class: "alert-error" }, state.scanError) : null
  );

  const out = el("div", { class: "scan-split" }, card);
  if (state.scanResult) {
    const res = state.scanResult;
    const statusMap = {
      exact: { cls: "pill-emerald", label: "EXACT VERIFIED PYQ MATCH" },
      near: { cls: "pill-blue", label: "NEAR VARIANT MATCH" },
      concept: { cls: "pill-indigo", label: "CONCEPTUALLY SIMILAR PYQs" },
      none: { cls: "pill-amber", label: "NO EXACT ARCHIVE MATCH — AI SOLVED" }
    };
    const st = statusMap[res.topStatus] || statusMap.none;

    out.appendChild(el("div", { class: "card col" },
      el("span", { class: `pill ${st.cls}`, style: "width:fit-content;" }, st.label),
      res.vision ? el("div", { class: "formula-box" },
        el("strong", { style: "display:block; margin-bottom:4px;" }, `Extracted Question (OCR Confidence: ${res.vision.confidencePercent}%)`),
        mathDiv("", res.vision.extractedText)
      ) : null,
      res.matches.length ? el("div", { class: "col-sm" },
        el("strong", {}, `Matched Archive PYQs (${res.matches.length})`),
        ...res.matches.slice(0, 5).map(m =>
          el("div", {
            class: "chapter-row-card",
            style: "cursor:pointer;",
            onClick: () => actions.openQuestionInWorkspace(m.question, res.matches.map(x => x.question))
          },
            el("div", { class: "between" },
              el("span", { class: "pill pill-navy" }, `${m.question.examShortName} ${m.question.year} • ${m.question.topicName}`),
              el("span", { class: "pill pill-emerald mono tabular" }, `${m.matchStatus.toUpperCase()} (${m.confidencePercent}%)`)
            ),
            mathDiv("", String(m.question.questionText || "").slice(0, 190))
          )
        )
      ) : null,
      res.explanation ? el("div", { class: "col" },
        el("div", { class: "navy-banner" },
          el("div", { class: "col-sm", style: "gap:2px;" },
            el("span", { class: "navy-kicker" }, res.explanation.isOfficialAnswerVerified ? "Official Verified Answer" : "AI Solution Answer"),
            el("div", { class: "navy-headline" }, String(res.explanation.answer || "—"))
          ),
          el("span", { class: "pill pill-emerald" }, icon("checkCircle", "ico-sm"), "Verified")
        ),
        el("div", { class: "step-list" },
          ...(res.explanation.solutionSteps || []).map((s, i) =>
            el("div", { class: "step-row" },
              el("span", { class: "step-num" }, String(i + 1)),
              mathDiv("step-content", s)
            )
          )
        )
      ) : null
    ));
  } else {
    out.appendChild(el("div", { class: "card col", style: "align-items:center; text-align:center; justify-content:center; min-height:280px;" },
      el("div", { class: "ai-avatar-badge", style: "width:48px; height:48px;" }, icon("sparkles", "ico-lg")),
      el("h3", {}, "Verified Answer & Step-by-Step Solution"),
      el("p", { class: "muted", style: "max-width:360px;" }, "Upload a question photo or paste text on the left. PYQora extracts equations via Vision OCR, searches verified PYQs, and renders a grounded step-by-step derivation here.")
    ));
  }
  return out;
}

// ============================================================================
// 5. PROGRESS, HISTORY & PYQ INTELLIGENCE (Topic Trends)
// ============================================================================
export function renderProgressSection(ctx) {
  const { state, el, actions, helpers } = ctx;
  const exam = helpers.getActiveExam();
  const branch = helpers.getActiveBranch(exam);
  const scopedQs = helpers.getScopedQuestions(exam, branch);
  const examAttempts = exam ? state.attempts.filter(a => a.examId === exam.id) : state.attempts;
  const solvedIds = new Set(examAttempts.map(a => a.questionId));
  const solvedInScope = scopedQs.filter(q => solvedIds.has(q.id)).length;
  const totalAttempts = examAttempts.length;
  const correctAttempts = examAttempts.filter(a => a.correct).length;
  const accuracy = totalAttempts ? Math.round((correctAttempts * 100) / totalAttempts) : 0;

  const wrap = el("div", { class: "col" });
  wrap.appendChild(el("div", { class: "between" },
    el("div", { class: "col-sm" },
      el("h2", {}, `${exam ? exam.shortName : "Overall"} Progress & Intelligence`),
      el("span", { class: "muted" }, "Real-time mastery metrics and deterministic year-wise PYQ trends synced with Android.")
    ),
    el("div", { class: "row" },
      ...[["overview", "My Progress"], ["intelligence", "Topic Trends"], ["history", "Attempt History"]].map(([id, label]) =>
        el("button", {
          class: "btn-sm " + (state.progressSubTab === id ? "btn-primary" : ""),
          onClick: () => { state.progressSubTab = id; actions.render(); }
        }, label)
      )
    )
  ));

  if (state.progressSubTab === "overview") {
    wrap.appendChild(el("div", { class: "grid-3" },
      el("div", { class: "stat-card" },
        el("div", { class: "stat-icon", style: "background:var(--primary-soft); color:var(--primary);" }, icon("checkCircle")),
        el("div", {}, el("div", { class: "stat-val tabular" }, `${solvedInScope}/${scopedQs.length}`), el("div", { class: "stat-label" }, "Verified PYQs Solved"))
      ),
      el("div", { class: "stat-card" },
        el("div", { class: "stat-icon", style: "background:var(--emerald-soft); color:var(--emerald);" }, icon("chart")),
        el("div", {}, el("div", { class: "stat-val tabular" }, totalAttempts ? `${accuracy}%` : "—"), el("div", { class: "stat-label" }, `${correctAttempts}/${totalAttempts} Accurate`))
      ),
      el("div", { class: "stat-card" },
        el("div", { class: "stat-icon", style: "background:var(--amber-soft); color:var(--amber);" }, icon("bookmark")),
        el("div", {}, el("div", { class: "stat-val tabular" }, String(state.bookmarks.length)), el("div", { class: "stat-label" }, "Saved Bookmarks"))
      )
    ));

    const subjects = deduplicateSubjects([...resolvedSubjects(exam, branch), ...scopedQs.map(q => q.subjectName)]);
    const subjCard = el("div", { class: "card col" }, el("h3", {}, "Subject-wise Mastery & Accuracy"));
    subjects.forEach(subj => {
      const sQs = scopedQs.filter(q => subjectsMatch(q.subjectName, subj));
      const sSolved = sQs.filter(q => solvedIds.has(q.id)).length;
      const sAtt = examAttempts.filter(a => subjectsMatch(a.subjectName, subj));
      const sAcc = sAtt.length ? Math.round((sAtt.filter(a => a.correct).length * 100) / sAtt.length) : null;
      const pct = sQs.length ? Math.round((sSolved * 100) / sQs.length) : 0;

      subjCard.appendChild(el("div", {
        class: "col-sm",
        style: "padding:10px 12px; border-radius:10px; background:var(--bg); border:1px solid var(--border); cursor:pointer;",
        onClick: () => { state.exploreOpenedSubject = subj; state.tab = "explore"; actions.render(); }
      },
        el("div", { class: "between" },
          el("strong", {}, subj),
          el("span", { class: "muted tabular" }, `${sSolved}/${sQs.length} solved (${pct}%)${sAcc !== null ? ` • ${sAcc}% accuracy` : ""}`)
        ),
        el("div", { class: "progress-track" },
          el("div", { class: "progress-fill", style: `width:${pct}%` })
        )
      ));
    });
    wrap.appendChild(subjCard);
  } else if (state.progressSubTab === "intelligence") {
    const topics = getTopicsForExam(exam?.id || null, state.questions);
    if (!topics.length) {
      wrap.appendChild(el("div", { class: "card muted" }, "No verified historical questions recorded yet for trend analysis."));
      return wrap;
    }
    if (!state.intelTopic || !topics.some(([t]) => t.toLowerCase() === state.intelTopic.toLowerCase())) {
      state.intelTopic = topics[0][0];
    }
    const analytics = computeTopicAnalytics(exam, state.intelTopic, state.questions);

    wrap.appendChild(el("div", { class: "card col" },
      el("div", { class: "between" },
        el("strong", {}, `Select Chapter / Topic (${topics.length})`),
        el("button", {
          class: "btn-primary btn-sm",
          onClick: () => actions.startPracticeSession({
            examId: exam?.id || "",
            subBranch: branch,
            subjectName: analytics.subjectName || "All subjects",
            topicName: analytics.topicName,
            questionCount: Math.min(10, analytics.totalRecordedPyqs || 5),
            timedMode: false,
            durationMinutes: 10,
            immediateFeedback: true,
            aiGeneratedMode: false
          })
        }, icon("play", "ico-sm"), `Practice ${analytics.topicName}`)
      ),
      el("div", { class: "row" },
        ...topics.slice(0, 18).map(([t, cnt]) =>
          el("button", {
            class: "btn-sm " + (t.toLowerCase() === state.intelTopic.toLowerCase() ? "btn-primary" : ""),
            onClick: () => { state.intelTopic = t; actions.render(); }
          }, `${t} (${cnt})`)
        )
      )
    ));

    wrap.appendChild(el("div", { class: "disclaimer-banner" },
      icon("shield", "ico-sm"),
      el("span", {}, "Historical patterns are not guaranteed predictions of future examinations.")
    ));
    wrap.appendChild(el("div", { class: "alert-info" }, analytics.coverageNote));

    const maxCnt = Math.max(1, ...analytics.yearWiseFrequencies.map(y => y.count));
    const chart = el("div", { class: "bar-chart" });
    analytics.yearWiseFrequencies.forEach(item => {
      const hPct = Math.round((item.count * 100) / maxCnt);
      const isPeak = item.count > 0 && item.count === maxCnt;
      chart.appendChild(el("div", { class: "bar-col" },
        el("span", { class: "bar-val tabular" }, String(item.count)),
        el("div", { class: "bar-rect" + (item.count === 0 ? " zero" : (isPeak ? " peak" : "")), style: `height:${Math.max(8, hPct)}%;` }),
        el("span", { class: "bar-yr tabular" }, String(item.year))
      ));
    });

    wrap.appendChild(el("div", { class: "grid-2" },
      el("div", { class: "card col" },
        el("h3", {}, "Year-wise Frequency"),
        el("span", { class: "muted" }, `${analytics.examShortName} • ${analytics.subjectName} • ${analytics.topicName}`),
        chart
      ),
      el("div", { class: "card col" },
        el("h3", {}, "Difficulty & Concepts"),
        ...[["Easy", "progress-fill"], ["Medium", "progress-fill amber"], ["Hard", "progress-fill coral"]].map(([lvl, cls]) => {
          const c = analytics.difficultyDistribution[lvl] || 0;
          const p = analytics.totalRecordedPyqs ? Math.round((c * 100) / analytics.totalRecordedPyqs) : 0;
          return el("div", { class: "col-sm" },
            el("div", { class: "between" }, el("strong", {}, lvl), el("span", { class: "muted tabular" }, `${c} (${p}%)`)),
            el("div", { class: "progress-track" }, el("div", { class: cls, style: `width:${p}%` }))
          );
        }),
        analytics.repeatedConcepts.length ? el("div", { class: "row", style: "margin-top:6px;" },
          ...analytics.repeatedConcepts.map(([tag, cnt]) => el("span", { class: "pill pill-blue" }, `${tag} • ${cnt}`))
        ) : null
      )
    ));
  } else {
    // Attempt History
    const sorted = [...examAttempts].sort((a, b) => (b.attemptedAt?.seconds || 0) - (a.attemptedAt?.seconds || 0));
    if (!sorted.length) {
      wrap.appendChild(el("div", { class: "card muted" }, "No attempts recorded yet. Start solving PYQs to track your history."));
    } else {
      sorted.slice(0, 60).forEach(att => {
        const q = state.questions.find(x => x.id === att.questionId);
        wrap.appendChild(el("div", {
          class: "chapter-row-card",
          style: q ? "cursor:pointer;" : "",
          onClick: () => { if (q) actions.openQuestionInWorkspace(q, [q]); }
        },
          el("div", { class: "between" },
            el("div", { class: "row" },
              el("span", { class: "pill " + (att.correct ? "pill-emerald" : "pill-coral") }, att.correct ? "Correct" : "Incorrect"),
              el("span", { class: "pill pill-blue" }, `${att.examShortName} • ${att.subjectName}`),
              el("span", { class: "pill" }, att.topicName)
            ),
            el("span", { class: "muted" }, `Your ans: ${att.selectedAnswer || "—"} • ${att.practiceMode || "viewer"}`)
          ),
          q ? mathDiv("muted", String(q.questionText || "").slice(0, 170), "color:var(--text);") : null
        ));
      });
    }
  }
  return wrap;
}

// ============================================================================
// 6. BOOKMARKS & STUDY NOTES
// ============================================================================
export function renderBookmarksSection(ctx) {
  const { state, el, actions } = ctx;
  const examsInBm = ["All", ...new Set(state.bookmarks.map(b => b.examShortName).filter(Boolean))];
  const filtered = state.bookmarks.filter(b => state.bmFilter === "All" || b.examShortName === state.bmFilter);

  const wrap = el("div", { class: "col" },
    el("div", { class: "between" },
      el("div", { class: "col-sm" },
        el("h2", {}, `Saved Bookmarks (${state.bookmarks.length})`),
        el("span", { class: "muted" }, "High-yield PYQs synced between Android and Web.")
      ),
      el("div", { class: "row" },
        ...examsInBm.map(ex =>
          el("button", {
            class: "btn-sm " + (state.bmFilter === ex ? "btn-primary" : ""),
            onClick: () => { state.bmFilter = ex; actions.render(); }
          }, ex)
        )
      )
    )
  );

  if (!filtered.length) {
    wrap.appendChild(el("div", { class: "card muted" }, "No bookmarked PYQs yet. Click Bookmark on any question to save it for revision."));
    return wrap;
  }

  filtered.forEach(b => {
    const fullQ = state.questions.find(q => q.id === b.questionId);
    wrap.appendChild(el("div", { class: "chapter-row-card" },
      el("div", { class: "between" },
        el("div", { class: "row" },
          el("span", { class: "pill pill-blue" }, `${b.examShortName} ${b.year}`),
          el("span", { class: "pill" }, b.subjectName),
          el("span", { class: "pill" }, b.topicName),
          b.folderTag ? el("span", { class: "pill pill-amber" }, b.folderTag) : null
        ),
        el("div", { class: "row" },
          fullQ ? el("button", {
            class: "btn-soft btn-sm",
            onClick: () => actions.openQuestionInWorkspace(fullQ, [fullQ])
          }, "Solve PYQ") : null,
          el("button", {
            class: "btn-danger-soft btn-sm",
            onClick: () => actions.toggleBookmark(fullQ || { id: b.questionId })
          }, icon("trash", "ico-sm"), "Remove")
        )
      ),
      mathDiv("", b.questionSnippet || fullQ?.questionText || "")
    ));
  });
  return wrap;
}

export function renderNotesSection(ctx) {
  const { state, el, actions } = ctx;
  const q = state.noteSearch.trim().toLowerCase();
  const filtered = state.notes.filter(n =>
    !q ||
    (n.title || "").toLowerCase().includes(q) ||
    (n.noteText || "").toLowerCase().includes(q) ||
    (n.topicName || "").toLowerCase().includes(q)
  );

  const wrap = el("div", { class: "col" },
    el("div", { class: "between" },
      el("div", { class: "col-sm" },
        el("h2", {}, `My Study Notes (${state.notes.length})`),
        el("span", { class: "muted" }, "Personal shortcuts, formula sheets, and mistake logs synced with Android.")
      ),
      el("button", {
        class: "btn-primary btn-sm",
        onClick: () => actions.openNoteModal(null, null)
      }, icon("plus", "ico-sm"), "New Note")
    ),
    el("input", {
      type: "search",
      placeholder: "Search notes by title, chapter, or keyword...",
      value: state.noteSearch,
      onInput: (e) => { state.noteSearch = e.target.value; actions.render(); }
    })
  );

  if (!filtered.length) {
    wrap.appendChild(el("div", { class: "card muted" }, "No study notes yet. Create one above or attach a note while solving any PYQ."));
    return wrap;
  }

  const grid = el("div", { class: "grid-2" });
  filtered.forEach(note => {
    const linkedQ = note.questionId ? state.questions.find(x => x.id === note.questionId) : null;
    grid.appendChild(el("div", { class: "card col" },
      el("div", { class: "between" },
        el("div", { class: "col-sm" },
          el("strong", { style: "font-size:15px;" }, note.title),
          (note.examShortName || note.topicName)
            ? el("span", { class: "muted" }, [note.examShortName, note.topicName].filter(Boolean).join(" • "))
            : null
        ),
        el("div", { class: "row" },
          el("button", { class: "btn-icon btn-sm", title: "Edit note", onClick: () => actions.openNoteModal(note, linkedQ) }, icon("edit", "ico-sm")),
          el("button", { class: "btn-icon btn-sm btn-danger-soft", title: "Delete note", onClick: () => actions.deleteStudyNote(note.id) }, icon("trash", "ico-sm"))
        )
      ),
      mathDiv("", note.noteText, "font-size:13.5px; color:var(--text-secondary); white-space:pre-wrap;"),
      linkedQ ? el("button", {
        class: "btn-link",
        style: "width:fit-content;",
        onClick: () => actions.openQuestionInWorkspace(linkedQ, [linkedQ])
      }, "Open linked PYQ →") : null
    ));
  });
  wrap.appendChild(grid);
  return wrap;
}
