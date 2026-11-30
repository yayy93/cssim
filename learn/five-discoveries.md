# Five discoveries — CSSIM (Learn Skills)

**Learner:** Aaron  
**Project:** Cybersecurity Training Simulator (`cssim`)  
**Skills installed from:** [Ic3b3rg/learn-skills](https://github.com/Ic3b3rg/learn-skills) → copied into `.agents/skills/`  
**Entry skill:** `/start-learn` on existing code (Scenario A)  
**Focus named at start:** “How the app keeps the answer key off the student’s browser, and how attempts and login actually work.”

Baseline carried forward (estimated): **developing → approaching proficient** on the request/auth/scoring path.

---

## Discovery 1 — Skill: `explain-and-check`

**Code focus:** `ScenarioDto` + `OptionDto` (student-facing API shape)

**What I thought before**  
I thought “hiding answers” meant the frontend simply didn’t display them, or that JavaScript somehow filtered them out after download.

**What I learned**  
The answer key never leaves the server in the first place. When scenarios are listed for a student, the API builds a `ScenarioDto` that includes title, text, evidence, points, and options — but **not** which option is correct and **not** the explanation. Each option becomes an `OptionDto` with only `id` and `text`. The explanation and correct option id arrive only after submit, in the grading response.

**Where it shows in the code**
- `src/main/java/com/cssim/web/dto/ScenarioDto.java` — class comment and `from(...)` omit correct/explanation  
- `src/main/java/com/cssim/web/dto/OptionDto.java` — “no `correct` flag”

**One-sentence classmate pitch (no code open)**  
“The browser only gets the question and the choice labels; the server is the only place that knows which choice is right until you submit.”

---

## Discovery 2 — Skill: `quiz-me`

**Code focus:** `ScoringService` (server-side grading)

**What I thought before**  
I assumed scoring might be a big rules engine, or that wrong answers might still give partial credit somehow in the UI math.

**What I learned**  
Grading is deliberately tiny and testable: pick the scenario’s correct option, compare ids, award either the scenario’s full points or zero. Percentages and labels like “Excellent” / “Needs review” are separate helpers on the same service. Unknown option ids just score zero — no crash.

**Where it shows in the code**
- `src/main/java/com/cssim/service/ScoringService.java` — `grade(...)`, `percentage(...)`, `performanceBand(...)`  
- Used from `AttemptService.submitResponse(...)` when a student answers

**One-sentence classmate pitch**  
“Correctness is a straight id match on the server: right gets the points, wrong gets zero, then the app turns the total into a percentage band.”

---

## Discovery 3 — Skill: `connect-to-what-you-know`

**Code focus:** `AttemptService.start(...)` (resumable labs)

**What I thought before**  
I thought starting a lab always created a brand-new attempt, like starting a quiz over from scratch each time you click the lab.

**What I learned**  
It’s more like a saved game slot than a new quiz every click. If you already have an `IN_PROGRESS` attempt for that lab, `start` returns that same attempt. Also: if the teacher adds questions while your attempt is still open, the open attempt can stretch to the new length — finished attempts are left alone.

**Where it shows in the code**
- `src/main/java/com/cssim/service/AttemptService.java` — `start(...)` looks up `findFirstByUserIdAndLabIdAndStatus(..., IN_PROGRESS)`; `extendToCurrentLesson(...)`

**Analogy that held (and where it breaks)**  
Holds: like a video game save file you resume. Breaks: completed attempts don’t reopen as that save; you get a new run if you start again after finishing.

**One-sentence classmate pitch**  
“Leaving mid-lab doesn’t wipe your progress — the server hands you back the same in-progress attempt when you return.”

---

## Discovery 4 — Skill: `ask-me-questions`

**Code focus:** `HomeController` + `SecurityConfig` (what `/` does for visitors vs signed-in users)

**What I thought before**  
I thought `index.html` was always the home page, and that Spring Security alone decided which HTML you saw.

**What I learned**  
`/` is a tiny controller that **forwards** to different static pages: visitors get `landing.html`, signed-in users get `index.html`. Security still matters — static assets and login endpoints are `permitAll`, but most `/api/**` needs a session. Failed API calls get **401 JSON**, not a browser redirect to a login form, because the client is JavaScript.

**Where it shows in the code**
- `src/main/java/com/cssim/web/HomeController.java` — `home(Authentication)`  
- `src/main/java/com/cssim/config/SecurityConfig.java` — `permitAll` matchers, `HttpStatusEntryPoint(UNAUTHORIZED)`, CSRF disabled with a classroom note

**One-sentence classmate pitch**  
“The slash route picks landing vs app based on whether you’re signed in; the API then uses a session cookie and returns 401 JSON if you’re not.”

---

## Discovery 5 — Skill: `learn-by-doing`

**Code focus:** account lockout (`UserService` + `AppUserPrincipal`)

**What I thought before**  
I thought lockout might be infinite, or that Spring Security’s default lockout somehow “just worked” without our code.

**What I learned**  
Failed logins are counted on the user document. After **5** failures, `lockedUntil` is set to **now + 15 minutes**. Spring asks `isAccountNonLocked()` on `AppUserPrincipal`, which returns false while that timestamp is still in the future. A successful login clears both the counter and the lock. Exercises for this area are in `learn/lockout-exercises.md`.

**Where it shows in the code**
- `src/main/java/com/cssim/service/UserService.java` — `recordFailedLogin` / `recordSuccessfulLogin`  
- `src/main/java/com/cssim/service/AppUserPrincipal.java` — `isAccountNonLocked()`  
- `src/main/java/com/cssim/model/User.java` — `failedLoginAttempts`, `lockedUntil`

**One-sentence classmate pitch**  
“Five bad passwords start a 15-minute lock; the user record stores the timer, and a good login resets it.”

---

## Ready-to-explain pick (for a classmate)

**Best without looking at code: Discovery 1 (answer key never reaches the browser).**

Talking points:
1. Student fetches scenarios → only question text + option labels.  
2. Student submits a choice → server grades with `ScoringService`.  
3. Only then does feedback/explanation come back.  
4. Why it matters: viewing page source or Network tab on the list call doesn’t reveal the key.
