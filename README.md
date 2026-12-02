# Cybersecurity Training Simulator

A web application for practising cybersecurity decision-making. Students work through
simulated scenarios (phishing emails, suspicious URLs, log extracts), submit an answer,
and get an immediate explanation and a score that is stored against their account.

Everything is simulated. The application never attacks, scans, or connects to any external
system, and the labs contain only fictional companies, domains, and log lines.

It also includes a first-person **escape game** (Unity 6, WebGL) that turns the same question
bank into procedurally generated maze floors and a boss fight. See [The Unity escape run](#the-unity-escape-run-optional).

| Maze floor | Security question barrier | Sentinel boss |
| --- | --- | --- |
| ![A maze corridor ending at a glowing barrier](src/main/resources/static/images/game/maze-dark.jpg) | ![A question barrier in the escape game](src/main/resources/static/images/game/question-dark.jpg) | ![The sentinel boss floor](src/main/resources/static/images/game/boss-dark.jpg) |

## This prototype

**What it does (end to end).** A student can register or sign in, open a lab, work through
scenarios, submit answers, get immediate feedback with an explanation, finish the lab, and
see a score stored on their account. An admin can manage labs from the UI. The optional
Unity escape run uses the same question bank when a WebGL build is present.

**What it does not do yet.** This is a classroom prototype, not a production product. It
does not include password reset, email verification, account lockout, CSRF tokens, or a
role-management screen. The Unity client is optional and is not required to demo the main
flow. Demo passwords are for local development only.

## Stack

| Layer | Choice |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 (Spring Web MVC) |
| Database | MongoDB via Spring Data MongoDB |
| Security | Spring Security, session-based, BCrypt password hashing |
| Frontend | Hand-written HTML, CSS, and JavaScript (no build step) |
| Tests | JUnit 5, Mockito, AssertJ |
| Build | Maven (wrapper included, no local Maven install needed) |

## Running it

To put it online for free (Render + MongoDB Atlas), see [HOSTING.md](HOSTING.md).

Prerequisites: a JDK (21 or newer) and a MongoDB server on `localhost:27017`. Start
MongoDB before the app, or startup fails with a connection error.

> **New here?** [**SETUP.md**](SETUP.md) is a step-by-step install guide with
> troubleshooting for the errors people actually hit. Start there if you have not run a
> Java project before.

macOS / Linux:

```bash
./mvnw spring-boot:run
```

Windows (PowerShell or Command Prompt):

```bat
mvnw.cmd spring-boot:run
```

Then open <http://localhost:8001>.

On the first run against an empty database the application seeds nine labs (52 scenarios)
and two demo accounts:

| Account | Password | Role |
| --- | --- | --- |
| `student` | `Student123!` | USER |
| `admin` | set by you (see below) | ADMIN |

The admin password has no built-in default, so a hosted copy never ships with a guessable
admin login. Set `CSSIM_ADMIN_PASSWORD` before the first run, or leave it unset and the first
run makes a random one and prints it once in the startup log (look for `one-time password`).
The student password is a demo convenience; change it with `CSSIM_STUDENT_PASSWORD` before
using this anywhere real. Set `cssim.seed.enabled=false` to skip seeding entirely. Seeding
inserts labs whose titles are not stored yet and does not rewrite the other labs. On
startup it also replaces the scenarios in Spotting AI-Generated Pictures with the merged
picture questions, removes Which Picture Was Generated? if that lab is still stored, and
appends any missing scenarios on AI Voice and Phone Scams. It does not rewrite phone
scenarios that already have media. Edits to every other lab survive a restart.

### Configuration

| Property | Default | Notes |
| --- | --- | --- |
| `spring.mongodb.uri` | `mongodb://localhost:27017/cssim` | Override with `MONGODB_URI`. Note Boot 4 renamed this from `spring.data.mongodb.uri`, which is now ignored |
| `server.port` | `8001` | Override with `PORT` |
| `cssim.seed.enabled` | `true` | First-run demo data |

### Tests

```bash
./mvnw test
```

39 tests covering the scoring rules, attempt lifecycle, lab administration, and progress
roll-up. `CssimApplicationTests` starts the full context and needs MongoDB running; it uses
a separate `cssim-test` database and does not seed.

## Look and feel

The landing page (`/` for visitors) and the signed-in app share one handmade, printed look:
a clean off-white page, white cards and buttons with ink outlines and hard offset shadows
(they press in when clicked), yellow tape and a marker underline here and there. Behind
everything sit three big see-through glass shapes in the printing primaries: a red circle, a
yellow square and a blue triangle, each a grainy gradient speckled in a deeper shade of its
own colour. Once signed in, the shapes and button shadows step back so the lessons come
first. Text is Inter, starting at 17px, and wording stays plain.

- **One theme for every page.** Colours, type, buttons, the header, the backdrop and the theme
  toggle live in `css/theme.css` and `js/theme.js`. Page layouts are in `css/landing.css` and
  `css/styles.css`. Retuning the palette means editing the tokens at the top of `theme.css`.
- **Light and dark mode.** Pages follow the operating system until someone presses the
  toggle in the header; that choice is remembered in the browser. Dark mode is a clean
  neutral dark with the same shapes, dimmer.
- **Each lesson has a printing colour** for its number stamp, and nothing else, so the lab
  list stays calm.
- **Right and wrong never rely on colour alone.** Feedback is green or orange-red and always
  says in words whether the answer was right.
- **Game previews are pictures.** The escape game previews on the landing page are still
  images rendered once from the game's real geometry, so visitors' browsers never run 3D.

## The labs

| # | Lab | Level | Focus |
| --- | --- | --- | --- |
| 1 | Phishing Email Identification | Beginner | Lookalike domains, urgency, BEC. Includes legitimate mail, so "always phishing" scores badly |
| 2 | Suspicious URL Identification | Beginner | Reading a hostname right to left, the `@` trick, what HTTPS does and does not promise |
| 3 | Password Security | Beginner | Length over complexity, credential stuffing, password managers, how systems should store passwords |
| 4 | Multi-Factor Authentication Decisions | Intermediate | MFA fatigue, factor strength, code-phishing calls, SIM swapping |
| 5 | Social Engineering Awareness | Intermediate | Tailgating, vishing, dropped USB drives, pretexting |
| 6 | Security Log Analysis | Advanced | Brute force, SQL injection, impossible travel, C2 beaconing, recon |
| 7 | Spotting AI-Generated Pictures | Beginner | Ten questions, alternating one picture with a side-by-side choice. Warped text, a nonsense dial, reused faces. Includes real photos, so "always AI" scores badly |
| 8 | Spotting AI Videos and Ads | Intermediate | Synthetic ads, a presidential deepfake used to spread a false rule, and a settlement clip that is not confirmed Judge Judy footage. The form asking for private data is the harm |
| 9 | AI Voice and Phone Scams | Intermediate | Family, bank, warranty, and boss calls, a clinic callback, and two text bots |

Administrators can add, edit, and delete labs and scenarios from the **Manage labs** screen
or the admin API, with no redeploy.

## The escape game (in the website)

The escape run is also built into the website, so anyone signed in can play it from Home with
nothing to install. It is `js/escape.js`: three maze floors and a sentinel floor with the same
rules as the Unity version, drawn as flat shapes on a canvas in the site's own colours, so it
follows light and dark mode and matches the landing page previews.

- **Light by design.** It only redraws after a step, a turn or an answer. There is no animation
  loop and no 3D library, and the canvas is capped at 1.5x pixel density, so it runs on older
  laptops and phones.
- **Works anywhere.** Arrow keys or W A S D on a computer, big on-screen buttons on a phone, and
  a map of the squares you have already seen.
- **Practice only.** Questions come from `/api/scenarios` and are graded by
  `/api/scenarios/{id}/answer`, which never records anything against the official score.
- **Feedback teaches.** After each answer you see what you picked, the safer answer, one line to
  remember and a "Why?" for the full explanation (`js/feedback.js`, shared with the lessons).

### Sound

- **Music** plays only in the escape game: two calm CC0 loops ("Mirrorshade" by James Gargette,
  from OpenGameArt), one for the maze and one for the sentinel. Credits are in
  `static/audio/CREDITS.md`.
- **Sound effects** (steps, the key, barriers, right and wrong answers) are made in the browser
  with the Web Audio API in `js/sound.js`, so there are no extra files or licences.
- **Easy to turn off.** The speaker button in the header has a switch for each, and the same
  switches sit next to the game. The choice is remembered on that device.

## The Unity escape run (optional)

`sim-unity/` is a Unity 6 project that turns the same question bank into a first-person
escape game. It is a client only: questions come from the REST API and are graded by the
Java `ScoringService`, so the answer key never reaches the browser.

**The run.** Three maze floors and then a boss floor. Each maze floor hides an access key
and a firewall; the key opens the firewall and the firewall leads to the next floor.
Corridors are blocked by barriers that ask a security question. Because each maze is
*perfect* — exactly one route between any two cells — barriers sit on the only path to the
key and to the exit, so they cannot be walked around.

| Rule | Value |
| --- | --- |
| Score | +100 per correct answer, shown at the top throughout and on the end screen |
| Player health | 100 HP; a wrong answer costs 20 |
| Lives | 3. Dying restarts the current floor at full health; running out ends the run |
| Wrong answer | The barrier holds, and a *different* question replaces it |
| Question pools | 10 per floor, cycled. Floor 1 beginner, floor 2 intermediate, floor 3 and the boss the hardest labs |
| Boss | 350 HP |
| Player damage | 20, plus 10 for every floor cleared, so 50 by the boss: seven correct answers |
| Boss counter | A wrong answer lets the sentinel hit for 20 |

The end screen shows the total score at the top and a **Retry** button at the bottom, for
both outcomes.

### Running it

```bash
./build-sim.sh
```

**No Unity?** Fetch the prebuilt build instead — this is what collaborators should use:

```bash
./get-sim.sh     # macOS/Linux;  get-sim.ps1 on Windows (untested there)
```

It pulls `cssim-sim.zip` from the latest release and unpacks it into place. The releases
page also serves it for a plain browser download.

The output lands in `src/main/resources/static/sim/` and Spring Boot serves it at
`/sim/index.html`. A **SOC console** button then appears on every lab card; the web client
probes for the build first, so the button stays hidden until you have built it. The build
is a generated artifact and is gitignored. Typical build: about 40 seconds, roughly 33 MB.

Query parameters:

| Parameter | Effect |
| --- | --- |
| `?level=N` | Start on floor N (1-4). Damage scales as though the earlier floors were cleared |
| `?debug=1` | Log level layout, player cell, and score/health transitions to the browser console |
| `?mode=console` | The original seated SOC console, which walks one lab as a normal attempt |

**Requirements:** Unity `6000.4.3f1` with the Web (WebGL) build module, and an active Unity
licence. Check the licence with:

```bash
"/Applications/Unity Hub.app/Contents/Frameworks/UnityLicensingClient_V1.app/Contents/MacOS/Unity.Licensing.Client" --showEntitlements
```

If that prints "No licenses were found", open Unity Hub and sign in before building;
`build-sim.sh` detects this case and says so rather than dumping a stack trace.

### How it is put together

The project deliberately contains **no scene, prefab or model assets** — only C#.
`SimBootstrap` runs on `RuntimeInitializeOnLoadMethod` and builds the room, monitors,
lighting, camera and UI from primitives at startup. That keeps the repository free of
binary Unity assets and makes every part of the simulation reviewable as source.

| Script | Role |
| --- | --- |
| `SimBootstrap` | Entry point; picks the escape run or the console mode |
| `GameDirector` | Floors, score, health, lives, and what each answer costs |
| `GameConfig` | Every tunable number in one place |
| `MazeGrid` | Perfect-maze carving, shortest paths, distance fields |
| `MazeLevel` | Floor geometry, barrier placement, key and firewall |
| `BossArena` | The final chamber, the sentinel and its health bar |
| `PlayerRig` | First-person movement and pointer lock |
| `QuestionBank` | Per-floor pools by difficulty, cycled |
| `QuestionPanel` | The question modal; grading goes to the server |
| `GameHud` | Score, level, health, lives, banners, end screen |
| `GameMaterials` | Runtime materials, including the transparent barrier shader setup |
| `ApiClient` | `UnityWebRequest` wrapper, JSON parsing, error reporting |
| `UiKit` | uGUI construction helpers and the shared palette |
| `SocRoomBuilder`, `ScreenSurface`, `AmbientFeeds`, `SimController`, `CameraRig` | The `?mode=console` view |
| `Editor/BuildSim` | Batch-mode WebGL build invoked by `build-sim.sh` |

Two details worth knowing if you change it:

- **Session sharing.** The build is served from the same origin as the API, so the browser
  attaches the existing session cookie and the simulation needs no login of its own. If you
  open it while signed out it says so and links back to the sign-in page.
- **Shaders are pinned.** Materials are created at runtime with `Shader.Find`, and a player
  only contains shaders something references, so `BuildSim` adds `Standard`, `Unlit/Color`,
  `UI/Default` and `Sprites/Default` to the always-included list before building.

All the telemetry is invented for atmosphere and uses the RFC 5737 documentation address
ranges, so nothing in the room refers to a real host (NFR-7).

## API

All endpoints return JSON. Authentication is a session cookie established by
`POST /api/auth/login`; every endpoint except register and login requires it.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/api/auth/register` | Create an account |
| POST | `/api/auth/login` | Sign in and start a session |
| POST | `/api/auth/logout` | End the session |
| GET | `/api/auth/me` | The signed-in user |
| GET | `/api/labs` | Available labs, with scenario counts and total points |
| GET | `/api/labs/{id}` | One lab |
| GET | `/api/labs/{id}/scenarios` | Scenarios **without** the answer key |
| GET | `/api/scenarios?difficulty=` | A question pool for one difficulty, answer key stripped |
| POST | `/api/scenarios/{id}/answer` | Grades one answer without recording it, so a question can repeat |
| POST | `/api/attempts` | Start a lab, or resume the one already open |
| GET | `/api/attempts/{id}` | Attempt state |
| POST | `/api/attempts/{id}/responses` | Submit one answer, get graded feedback |
| POST | `/api/attempts/{id}/complete` | Finish the lab and store the final score |
| GET | `/api/attempts/{id}/result` | Re-read a scored attempt |
| GET | `/api/users/{id}/progress` | Progress dashboard (self, or any user for an admin) |
| GET | `/api/users/me/progress` | Own progress |

Administrator only (`ROLE_ADMIN`):

| Method | Path |
| --- | --- |
| POST / PUT / DELETE | `/api/admin/labs`, `/api/admin/labs/{labId}` |
| GET / POST | `/api/admin/labs/{labId}/scenarios` |
| PUT / DELETE | `/api/admin/labs/{labId}/scenarios/{scenarioId}` |

Errors come back in one shape: `{status, error, message, fieldErrors, timestamp}`.

## Design notes

**The answer key never reaches the student's browser.** `GET /api/labs/{id}/scenarios`
serves a `ScenarioDto` that omits both the `correct` flag and the explanation. Both arrive
only in the response to a submitted answer. Reading the page source does not give the
answers away.

**Grading is server-side.** `ScoringService` is plain Java with no database or web
dependencies, which is what makes it straightforward to unit test.

**Attempts are resumable.** Starting a lab you already have open returns the existing
attempt rather than a second one, so leaving mid-lab and coming back continues where you
stopped. Each answer is written as it is submitted, so nothing is lost if the browser
closes.

**Repeating a lab shows your best.** The progress dashboard keeps the highest score per
lab, so a second run can improve your standing but never lowers it.

**Mongo document design.** Answer options are embedded in their scenario and responses are
embedded in their attempt, since neither is ever read separately from its parent. Scenarios
are their own collection because they are fetched per lab.

## Known limitations

- **CSRF protection is disabled** on the API. The client is same-origin and the session
  cookie is `SameSite=Lax`, which blocks cross-site POSTs, but token-based CSRF protection
  is the first thing to add before this is exposed beyond a classroom.
- Seeded demo passwords are in `application.properties` and must be changed for real use.
- No password reset, email verification, or account lockout after repeated failed logins.
- Administrators are created by seeding or by promoting a user directly in the database;
  there is no role-management screen.
- `spring-boot:run` serves static files from `target/classes`, so edits to
  `src/main/resources/static` need a restart to appear.

## Layout

```
src/main/java/com/cssim/
  model/       Mongo documents and enums
  repository/  Spring Data repositories
  service/     Scoring, attempts, labs, progress, authentication
  web/         REST controllers, DTOs, error handling
  config/      Security, seed data, the lab catalogue
src/main/resources/static/   The browser client
src/test/java/com/cssim/     Unit tests
```

Adding a lab in code means adding one method to `config/LabContent.java`; adding one at
runtime means using the admin screen.

## Team

| Person | Contribution |
| --- | --- |
| Aaron | Documented prototype scope, Windows run steps, team credits, and an AI setup failure in this README |
| Anaya | Clarified that MongoDB must be running before app startup |
| Sanaa | Added the future improvements / accessibility roadmap |
| Yonas | Repository setup and core app (Spring Boot API, scoring, labs), the Unity escape game (procedural mazes, boss floor, WebGL release), adaptive difficulty, and the setup guide |

Teammates should update their own row when they land a pull request.

## Something the AI got wrong

**What I asked.** Help start the project from the README (`./mvnw spring-boot:run`).

**What it produced.** The Spring Boot process started and then crashed. The stack trace
ended in a MongoDB timeout: `Connection refused` on `localhost:27017`.

**What was wrong.** The README listed MongoDB as a prerequisite, but nothing was listening
on port 27017 yet — MongoDB was not installed or not running. Jumping straight to
`spring-boot:run` was not enough on a fresh Windows machine.

**How we fixed it.** Installed MongoDB Server, confirmed the `MongoDB` Windows service was
running and port 27017 was open, then started the app again. After that, the home page
loaded and the demo `student` login worked.

### Future Improvements & Roadmap

To improve accessibility for younger audiences who struggle with complex terminology, we plan to refine content clarity and question difficulty. While an adaptive onboarding survey was considered to dynamic-route users based on comprehension, we are prioritizing a lower-friction approach to avoid onboarding drop-off and excessive maintenance overhead:

* **Targeted Language Simplification:** Defaulting to plain language, reducing jargon, and providing inline tooltips/glossaries across all simulations to lower the barrier to entry for every age group without fragmenting the codebase.
* **Streamlined Mode Toggle:** Replacing pre-test surveys with a direct "Junior Mode" vs. "Standard Mode" selection at launch, giving younger users immediate access to appropriately framed content.
* **A/B Testing & Measurable Success:** Validating comprehension improvements by measuring completion rates, click accuracy, and time-to-finish against a controlled, non-adjusted user cohort to ensure content adjustments directly drive performance gains.
