# SlideMD — Project State (Discovery Phase)

Last updated: 2026-12-31
Phase: **Implementation bootstrap** — discovery remains paused. The skeleton
was verified (run 53050444737) and the Material 3 Android UI redesign is
implemented, compiled, and pushed. Latest verified code is commit `2d8b911`
(run 53053154518, including the UI redesign `5d5ee82` and a disabled-button
contrast follow-up). Core tests and debug APK builds are **verified**; app
runtime/visual behavior remains unverified (see section 3a).

This file is the living record of confirmed decisions, proposals, open questions,
and status. It is updated after each discovery conversation.

---

## 1. Environment (verified)

| Item | Finding |
| --- | --- |
| Working directory | `/mnt/sdcard/Documents/Codes/Slide.md` (empty at start, not a git repo) |
| Host | aarch64 Linux, PRoot/Fedora proot on Android |
| OpenCode | v2.6.4 |
| EGM plugin | `opencode-egm` 0.1.3, installed from npm cache and listed by `opencode plugin list` |
| Android toolchain | `java`, `gradle`, `adb` not installed (local APK builds are out of scope by design) |
| Git | 2.56.1; local repo on `main`; remote `origin` = `git@github.com:Hysm25/Slide.md.git`; skeleton (`7f645b3`) and Material 3 UI redesign (`5d5ee82`, follow-up `2d8b911`) pushed to `origin/main` on 2026-12-31 (SSH + `gh` authenticated as `Hysm25`) |

## 2. EGM Plugin (verified against installed source and `plugin.json`)

- **Correct name:** Elephant-Goldfish Model (EGM). The plugin is an unofficial
  OpenCode V2 adapter (`opencode-egm` 0.1.3) for Google's EGM skill pack.
  No "Catfish" component exists in the installed package; only `opencode-egm`
  is configured (`~/.config/opencode/opencode.json`).
- **Registered content:** 7 skills, 10 subagent personas, 7 slash commands.
- **Subagents available to the main agent:**
  `egm-zoom-out`, `egm-design`, `egm-comprehension`, `egm-implementation-readiness`,
  `egm-codebase-details`, `egm-structural`, `egm-style`, `egm-synthesizer`,
  `egm-bootstrap-orchestrator`, `egm-goldfish-explorer`.
  Reviewer personas are read-only; synthesizer and bootstrap orchestrator may
  write and spawn nested subagents.
- **Commands (user-invoked):** `/egm-brainstorm`, `/egm-draft`, `/egm-review`,
  `/egm-review-loop`, `/egm-resolve`, `/egm-bootstrap`, `/egm-drift-report`.
- **Configuration gap:** `experimental.subagent_depth` is not set. The plugin
  recommends `2` so the synthesizer and bootstrap orchestrator can spawn
  reviewers/scouts. Without it, the main agent must dispatch each subagent
  directly. Change this before running a full EGM review.
- **Constraint:** slash commands are typed by the user. The main agent can
  dispatch the registered `egm-*` subagents directly and follow EGM standards,
  but cannot trigger a `/egm-*` command itself.

### Planned EGM use (proposed, not yet agreed with user)

1. **Discovery (now):** conversational interview; decisions recorded in this file.
2. **Requirements consolidation:** produce a concepts brief / requirements spec
   in EGM style; optionally the user runs `/egm-draft` on it.
3. **Independent review:** dispatch fresh-context EGM reviewer personas against
   the requirements and architecture documents (at minimum: design critic,
   comprehension, implementation readiness, zoom-out). Resolve findings with user.
4. **During implementation:** `egm-drift-report` to detect docs-vs-code drift;
   `egm-bootstrap` to maintain module README contracts where useful.

## 3. Confirmed Decisions (from the user's brief)

### Product
- Native Android app for creating academic presentations in an extended
  Markdown-based language called **SlideMD**.
- Writing-first Markdown editor.
- Live presentation preview.
- Automatic and manually controlled layouts.
- Academic components: equations, diagrams, charts, tables, images, callouts.
- Custom themes and styling.
- Offline-first operation.
- PDF export.

### Technology
- Kotlin, Jetpack Compose, Material 3.
- Presentation language and core engine must stay independent of Android UI
  wherever practical.
- Android APK builds via GitHub Actions. No local APK builds on the phone or in
  Termux/proot Fedora.
- GitHub repository creation/publishing was deferred during discovery; on
  2026-12-31 the existing remote `Hysm25/Slide.md` was connected and the
  skeleton pushed. Builds remain GitHub Actions only.

### Product scope (Topic 1 — answered 2026-12-31)
- **Primary user:** the user personally. This is a personal tool, not initially a
  general-public/distributed app.
- **Devices:** both phone and tablet matter from day one.
  - Phone: quick edits, reviewing, presenting.
  - Tablet: main authoring device.
- Opening questions still pending on this topic: whether distribution to others
  is a later goal, and what presenting on-device must include (next question).

### Delivery (Topic 2 — answered 2026-12-31)
- **In-app presenting + PDF export.**
  - Present full-screen directly from SlideMD on the phone/tablet.
  - Export PDF for handouts, archiving, and sharing.
  - Not required: external display/projector output, presenter view, speaker-note
    second screen. (Whether simple on-device speaker notes exist is still open.)

### Deck storage (Topic 3 — first part answered 2026-12-31)
- **Plain files in a user-selected folder.** Decks are `.md` files with sibling
  assets in a folder the user grants access to via Android's SAF file picker.
- Files are the source of truth; external editors, git, and file-sync tools can
  operate on them. The app indexes the chosen folder and edits files in place.
- Implications accepted: storage-permission UX, conflict handling if a file
  changes outside the app, and no hidden app-owned copy.
- **Multi-device transfer (3a):** a folder-sync tool (e.g., Syncthing) mirrors
  the folder across phone and tablet. No app-owned cloud/backend. The app must
  tolerate files changing outside it and handle conflicting edits gracefully
  (exact conflict behavior to be designed).

### SlideMD format direction (Topic 4 — answered 2026-12-31)
- **Marp-inspired, with SlideMD's own extensions.** Not Marp-compatible; no
  promise to render existing Marp decks identically.
- Working shape implied by that choice (details still to confirm): optional YAML
  frontmatter, `---` between slides, plain Markdown body, directives and fenced
  blocks for layouts and academic components.

### Layout and overflow (Topic 5 — answered 2026-12-31)
- **Auto-fit, warn, never auto-split.**
  - The layout engine chooses among a finite, deterministic set of layout
    templates based on slide content; manual directives override.
  - Within limits it may scale typography/spacing to fit.
  - If content still does not fit, the editor shows a warning. The engine never
    creates continuation slides; only `---` adds slides.
- **Overflow display (T18a, answered 2026-12-31; amended by V4, 2026-12-31):**
  clip at the minimum allowed scale. Presenting and PDF show the same clean
  clipped result. The authoring Preview shows the same clipped content plus an
  owner-facing indicator on overflowing slides (high-contrast frame + corner
  badge, e.g. "Overflow — content clipped"); the editor issue list keeps the
  details (slide number, amount clipped). No indicator reaches the audience or
  the PDF.

### Manual layout control (Topic 6 — answered 2026-12-31)
- **Named templates + slot blocks.** Authors pick a vetted layout template and
  fill named slots using fenced blocks.
- An author-defined custom grid is explicitly deferred (possible later escape
  hatch), not part of the first language version.
- An explicit layout directive overrides the engine's automatic template choice.

### Layout templates for the first version (Topic 7 — answered 2026-12-31)
All seven proposed families are wanted in v1:
1. Title & section slides (deck title, section dividers)
2. Text layouts (title + body, two-column, three-column)
3. Image layouts (image left/right with text, full-bleed image, multi-image grid)
4. Statement layouts (quote, key message / big number, comparison cards)
5. Equation layout (centered equation or short derivation with per-line annotations)
6. References layout (bibliography list, denser/smaller type)
7. Blank layout (no automatic structure; explicit blocks only)

Scope note: this is a large template surface for a first version; each family
adds parser, auto-fit, rendering, and PDF test cases. Candidate for phasing
within v1 once MVP is defined.

### Diagrams (Topic 8a — answered 2026-12-31): Pele
- **Decision:** diagrams are written in fenced ` ```mermaid ` blocks and rendered
  with **Pele**, not Mermaid.js. This replaces the proposed Mermaid.js option.
- **Pele — verified 2026-12-31 from github.com/obsidianmd/pele and pele.run:**
  - Open source, MIT, by Obsidian (kepano); JavaScript library (TypeScript
    source). Announced October 2026; young project (v1.x).
  - `render(source, options)` returns `{ svg, width, height, type, ... }`
    synchronously; zero runtime dependencies; synchronous and DOM-free
    rendering (text measurement uses a built-in width table when no canvas).
  - Supports every diagram type in Mermaid 12.1.0 syntax with its own layout and
    visual style — output is **not** pixel-identical to Mermaid.js.
  - Theme via CSS custom properties (`--pele-*`); render options include
    `fontFamily`, `fontSize`, `maxWidth`, `responsive`, `autoDirection`,
    `directionBreakpoint`, `idPrefix`, `config`, `limit`/`outputLimit`/`maxEdges`,
    `links`, `images`.
  - Errors: `PeleError` with `code` (`unsupported-diagram`, `syntax`, `semantic`,
    `limit`), `line`, `column`, `snippet`.
  - Does **not** include a math typesetter; labels containing `$$...$$` need a
    `math` resolver callback (e.g., MathJax/KaTeX SVG output).
  - `mount()` and zoom controls are browser/DOM features; not relevant if we only
    use `render()` to obtain SVG.
  - Source limit defaults to 50,000 characters; SVG output limit 4 MB.
- **Architectural consequence (not yet decided):** Pele is still JavaScript. On
  Android it needs a JS runtime (WebView, or an embedded JS engine such as
  QuickJS) plus an SVG renderer (WebView, AndroidSVG/Coil, or direct PDF
  vector drawing). Choosing Pele removes Mermaid.js's size/speed/asynchrony
  problems but does not by itself make diagram rendering native.
- Third-party native ports exist (e.g., `pelers` Rust/WASM, alpha; `pele-go` Go);
  they are unofficial and not selected. Revisit only if avoiding JS for
  diagrams becomes a requirement.

### Charts (Topic 8b — answered 2026-12-31): inline-data chart blocks
- Charts are written as fenced chart blocks containing a chart type and an inline
  CSV/TSV data table. Minimum chart types for v1: **bar, line, scatter, pie**.
- No external CSV/TSV data files and no function plotting in v1.
- Engine not yet chosen (a bundled JS chart library vs. a custom SVG chart
  renderer). Requirements: vector (SVG) output for crisp PDF, theme-driven
  colors, clear editor errors for malformed data.

### Academic components (Topic 8c — answered 2026-12-31)
- **Baseline in v1** (from the brief): LaTeX math (`$...$` inline, `$$...$$`
  display), callout boxes (at least note/definition/theorem/warning/example),
  standard Markdown tables, images.
- **Extras confirmed for v1:**
  - Code blocks with a language label and theme-aware syntax highlighting.
  - Numbered theorem/equation environments with label-based cross-references.
- **Not in v1:** citation/bibliography engine (BibTeX/CSL), footnotes, chemistry
  `mhchem` notation. The References layout therefore renders a manually written
  list for now; citations can be revisited later.
- Numbering model (per deck vs per section, forward references, syntax) and the
  highlighting engine are still to be specified.

### Slide format (Topic 9 — answered 2026-12-31)
- Slides are always landscape.
- **Default 16:9; 4:3 selectable per deck** (frontmatter). PDF page size follows
  the deck ratio. Both ratios must be covered by layout and export tests.
- Arbitrary custom ratios are out of scope.

### Input setup (Topic 10 — answered 2026-12-31)
- **Touch-first; keyboard shortcuts as a bonus.** Editor optimized for on-screen
  keyboards on phone and tablet: large touch targets, formatting/insert toolbar,
  careful IME behavior. Attached physical keyboards/mice get standard shortcuts
  where cheap; no separate desktop/DeX layout is promised.
- No stylus handwriting recognition.

### Presenting features (Topic 11 — answered 2026-12-31)
- v1 presenting includes, beyond full-screen next/previous navigation:
  - **Slide overview & jump** (thumbnail grid).
  - **Incremental reveals** (tap to reveal bullets/blocks step by step).
  - **Slide transitions/animation**.
- Not selected for v1: speaker notes (rehearsal or otherwise), presenter timer.
  Note: speaker notes were not selected even in the rehearsal-only form.
- **Reveals in PDF (T11a, answered):** final state only. All revealed blocks
  are shown on their slide; PDF page count equals slide count. Transitions are
  omitted from PDF.
- **Transition scope (T11b, answered):** slide-level presets only (none, fade,
  slide/push). Chosen deck-wide or per slide. Revealed blocks simply appear.
  Transitions honor the system reduce-motion setting and can be turned off.
  No per-element entrance animations, no custom timelines.
- **Presenting controls (T18b, answered 2026-12-31):**
  - Enter from the current slide; landscape locked while presenting; immersive
    full-screen; screen kept on; system bars restored on exit.
  - Next: tap right third, swipe left, or ArrowRight / Space / PageDown.
    Back: tap left third, swipe right, or ArrowLeft / PageUp. Reveals advance or
    step back first, then slides.
  - Center tap toggles a minimal overlay (slide counter, section label, overview,
    exit); nothing persistent is drawn on the slide itself.
  - Overview: thumbnail grid; tap a slide to jump. System Back exits presenting.

### PDF export mechanics (Topic 19 — answered 2026-12-31)
- Export writes `<deck-name>.pdf` beside the deck's `.md` in the deck folder.
- If that PDF already exists, prompt before overwriting.
- After export, show **Share** and **Open** actions.
- The PDF travels with the folder sync to the other device. PDF metadata
  (title/author from frontmatter) and PDF outline/bookmarks per section or slide
  are still open details.
- Open details: which reveal syntax and which elements can be revealed; default
  transition when unspecified (likely none).

### Recurring slide elements (Topic 12 — answered 2026-12-31)
- Supported in v1: **slide numbers**, **progress indicator** (bar or dots),
  **current section label** (from the most recent section divider), and
  **footer text with variables** (deck title, short title, author, date, or
  custom string).
- Not included: corner logo image.
- These elements define reserved zones that layouts and auto-fit must respect.
  Their exact placement and behavior (e.g., excluding title/blank slides from
  numbering) are theme/config details to specify.

### Themes (Topic 13 — answered 2026-12-31): built-ins + CSS theme files
- A small set of polished built-in themes plus **CSS theme files**. Authors can
  write CSS/CSS-variable sheets to restyle decks.
- Consequence flagged to the user: arbitrary CSS needs a browser-grade CSS
  engine to keep live preview, presenting, and PDF identical. This makes a
  WebView/HTML rendering pipeline the leading architectural candidate and puts
  the burden on the PDF export path (see rendering architecture, PDF export).
- Still to define: theme file location/name resolution, the CSS surface exposed
  to theme authors (SlideMD classes, variables, layout hooks), how unsupported
  CSS is reported, and how user CSS is kept safe/offline.

### PDF output fidelity (Topic 14 — answered 2026-12-31)
- **Slide-sized vector pages.** Every PDF page must have exactly the deck's
  aspect ratio (16:9 or 4:3), no margins; text stays selectable; math, diagrams,
  and charts are vector; fonts are embedded. This is a hard requirement for the
  export design.

#### Research notes on Android PDF generation (sources, not decisions)
- Android's documented HTML printing route: `WebView.createPrintDocumentAdapter()`
  + `PrintManager.print()` opens the system print UI; the printed PDF from that
  path is reported to contain vector, selectable text. Documented limits include
  no headers/footers/page ranges and unreliable CSS print control. Saving
  directly to an app-chosen file and using a custom slide-shaped paper size are
  not part of the documented flow.
- Drawing a WebView into a `PdfDocument` page canvas yields a raster PDF
  (non-selectable text) per practitioner reports.
- Android WebView exposes no public `printToPDF` API (unlike desktop Chromium's
  DevTools `Page.printToPDF`). Driving the WebView print adapter programmatically
  or via local DevTools are unofficial approaches that need device testing.
- Native `android.graphics.pdf.PdfDocument` + `Canvas` produces true vector PDFs
  with full control over page size, but requires a native renderer.
- Sources reviewed 2026-12-31: developer.android.com "Printing HTML documents"
  and "Printing custom documents"; StackOverflow "Printing a WebView HTML content
  directly to a PDF file"; GitHub nsgo-dev/nsgo issue #6793.

#### Math rendering research notes (2026-12-31; candidates only, not decisions)
- **RaTeX** (github.com/erweixin/RaTeX): MIT; pure-Rust LaTeX engine exposing a
  display list; claims KaTeX-compatible syntax (>99.5% coverage), mhchem, and
  proof trees; Android via JNI + Kotlin + Canvas AAR; also SVG/PDF outputs with
  embedded KaTeX fonts. Repo shows ~1.6k stars and 500+ commits; new (2026),
  third-party Compose wrapper `RaTeX-CMP`. Auto-numbering is per formula string;
  deck-wide equation numbering/references would still be handled by SlideMD.
  Young project — needs a spike (formula coverage, JNI ABI size, CI build,
  PDF font embedding, API stability, license/notices).
- **JLaTeXMath-Android** (noties): Java LaTeX renderer for Android Canvas;
  GPL-2.0 (with linking exception); archived July 2023; forks exist. Broad
  amsmath support, older and not KaTeX-compatible in metrics/syntax.
- **AndroidLaTeXMath / cLaTeXMath** (io.nano): Apache-2.0, older (2018), not
  recently verified.
- Browser typesetters (KaTeX/MathJax) would require a WebView or a DOM-capable
  JS environment; not a clean fit for the chosen embedded QuickJS + native SVG
  route.

### Math under native rendering (Topic 15c — answered 2026-12-31)
- **Native math engine, validated by spike.** Target a RaTeX-style engine
  (MIT, display-list output, KaTeX-compatible syntax claims, Android AAR) that
  feeds the same Compose and PDF draw backends; formula fonts embedded for PDF.
- A validation spike must pass before committing: coverage of the LaTeX
  constructs the user actually writes, offline build in GitHub Actions, ABI/APK
  size, PDF vector/text output, and API stability/maintenance risk. Fallback:
  JLaTeXMath-Android (GPL-2.0 with linking exception, archived; acceptable for a
  personal app, licensing to be revisited if distributed).
- SlideMD's core owns deck-wide equation/theorem numbering and label references;
  the math engine renders each formula.
- **Validation criteria (V2, answered 2026-12-31) — CONFIRMED:**
  - Math is **always LTR**, including inside Arabic decks; Arabic surrounding a
    formula is ordinary text. Arabic inside `\text{...}` is best-effort only:
    unsupported input produces a warning, not a spike failure.
  - Spike pass = offline GitHub Actions build (arm64 device ABI + an emulator
    ABI, e.g. x86_64), a fixed ~30-formula academic test set (fractions, scripts,
    roots, Greek, operators/relations, sums/integrals/limits, matrices, cases,
    aligned derivations, `\text{}`) renders without errors in Compose and PDF,
    vector output with embedded math fonts, Latin glyphs selectable in PDF,
    acceptable APK size, and acceptable maintenance risk (active repo, API
    usable without heavy patching).
  - **Fallback trigger:** fall back to JLaTeXMath-Android if a hard item above
    fails with no quick upstream fix; execution remains BLOCKED until CI exists.

### Fonts (Topic 16 — answered 2026-12-31)
- **Bundled curated set + deck-local custom fonts.** Ship a small set of
  open-licensed (OFL) fonts covering sans, serif, and monospace, with license
  notices. A deck may add `.ttf`/`.otf` files in its folder and reference them
  from its theme; missing fonts fall back to a declared default.
- Fonts live with the deck, so they travel with the folder sync across phone and
  tablet. App-wide font importing is not in scope.
- Math fonts come with the math engine (RaTeX bundles KaTeX fonts).
- Open detail: exact bundled font list, file layout of deck fonts, validation of
  bad/malicious font files, and font-licence display.

### Editor layout and live preview (Topic 17 — answered 2026-12-31)
- **Tablet:** source editor and live preview side by side with an adjustable
  split; the preview shows the current slide and follows the editor cursor
  (the slide containing the cursor). Slide list/thumbnails available alongside.
- **Phone:** one pane at a time, with a bottom switch between Edit, Preview, and
  Present, plus access to the slide list.
- Source remains Markdown text (writing-first); no WYSIWYG slide-canvas editor
  and no inline rendered blocks in the editor.

### Saving and undo (Topic 17a — answered 2026-12-31)
- **Autosave directly to the .md file** after a short typing pause; no explicit
  Save button and no hidden working copy. Crash loses at most the last moments
  of typing.
- **Undo/redo covers the current editing session** only; no persistent revision
  history in v1.
- Accepted consequence: the sync tool sees frequent small writes from the
  autosave cadence; the save debounce interval and safe-write strategy need to
  be chosen with sync churn in mind (design detail).

### External changes and conflicts (Topic 17b — answered 2026-12-31)
- **Reload when safe, ask when disruptive.**
  - External change while the editor is idle: reload and show a brief
    non-blocking notice.
  - External change while actively typing, or one that would replace keystrokes
    not yet autosaved: show a banner offering Reload external version / Keep my
    version / Save my version as a copy.
  - Sync-conflict files created by the sync tool appear as separate decks.
  - Never silently overwrite an external change. External deletion/move of the
    open file is handled by its own always-asked banner (see V5c below).

### Rendering architecture (Topic 15 — answered 2026-12-31): native
- **Decision:** native Compose renderer + native PDF (Android `PdfDocument`).
  No WebView-based slide rendering.
- **Candidate structure (proposed, to be confirmed in architecture doc):** the
  core computes layout into a renderer-agnostic display list (absolutely
  positioned text runs, shapes, images, vector paths, clips); a Compose backend
  draws it on screen and a `PdfDocument` Canvas backend draws the same geometry
  into vector PDF pages. Same layout for preview, presenting, and PDF.
- **Conflicts created with earlier decisions — unresolved, asked one at a time:**
  1. **T13 CSS theme files** vs. native renderer (no browser CSS engine). Either
     a Kotlin CSS-subset interpreter for themes, or switch to a declarative
     theme format. Contrast with the user's earlier explicit choice of CSS
     theme files.
  2. **T8a Pele (JavaScript)** vs. native renderer. Needs an embedded JS engine
     (e.g., QuickJS via JNI) or a native port (Go/Rust/WASM), or an offscreen
     WebView used only for embeds (a hybrid), or dropping text diagrams.
  3. **Math typesetting**: KaTeX is browser JS; native options are a JLaTeXMath-
     class library (subset of LaTeX), embedded JS producing SVG, or images.
  4. Syntax highlighting and inline-data charts are straightforward natively
     (Kotlin highlighter; custom Compose/Canvas chart renderer for bar, line,
     scatter, pie).
- Native PDF via `PdfDocument` Canvas gives vector pages of arbitrary size,
  selectable text, and font embedding; parity depends on both backends consuming
  the same display list and the same measured text layout.
- A short technical validation is still expected before implementation, now
  focused on the native questions: SVG rendering quality of Pele output, math
  library coverage, font embedding, and PDF text extraction.

### Theme format under native rendering (Topic 15a — answered 2026-12-31)
- **CSS-syntax theme subset.** Theme files keep `.css`-style syntax, but only
  documented custom properties (`--…`) and a whitelist of simple properties for
  SlideMD's named parts (palette, fonts, sizes, spacing, radius, borders).
- Parsed and validated in Kotlin. Unsupported CSS produces warnings, not silent
  acceptance. No layout CSS (flex/grid/positioning/arbitrary selectors).
- Effectively a typed token set carried in CSS syntax; supersedes the
  "arbitrary CSS theme files" interpretation from T13.

### Pele under the native renderer (Topic 15b — answered 2026-12-31)
- **Embedded JS engine + native SVG drawing.** Bundle a small JS engine
  (QuickJS-class, via JNI) to run Pele's JS offline; take the SVG string from
  `render()`; draw that SVG natively in both Compose and the PDF backend.
- No WebView. Costs accepted: native library per ABI, JNI bridge, and an
  SVG-to-native drawing layer (paths, text, shapes, transforms, clip/mask
  coverage to be scoped).
- Implementation notes/risks to validate in a spike:
  - Pele is DOM-free in `render()` and falls back to a built-in text-width table
    when no canvas exists, so QuickJS execution is plausible but unproven.
  - Pele colors/fonts come from CSS custom properties (`--pele-*`); a native SVG
    consumer must resolve those variables (e.g., substitute theme values before
    drawing) or feed explicit values.
  - SVG text should be drawn as text (not outlined) where possible so PDF text
    stays selectable; check Pele's output for `<text>`, embedded icons, links,
    and `foreignObject` (must be absent/rejected).
  - Enforce Pele's source/output limits; treat diagram source as untrusted.
- **Validation criteria (V3, PROPOSED; execution BLOCKED):**
  - QuickJS via JNI runs bundled Pele offline on device + emulator ABI; renders
    the core Mermaid types (flowchart, sequence, class, state, ER, gantt, pie,
    mindmap, timeline) inside limits; the native SVG parser/drawer handles Pele's
    SVG in Compose and PDF with labels as text (no `foreignObject`, scripts, or
    external URLs); cancellable with a memory ceiling; result cache keyed by
    source + theme; typed error (code, line, column, snippet).
  - `DiagramRenderer` is an interface in the core; Pele/QuickJS types never leak
    into the core so the backend can be replaced (another JS engine, native port,
    or an image fallback) without touching documents or layouts.
- **Failure display (V3, answered 2026-12-31) — CONFIRMED:** the editor shows
  the full Pele error (code, line, column, snippet). Preview, Presenting, and PDF
  show the same neutral placeholder box (muted border, short label such as
  "Diagram unavailable", nothing else). Failure never blocks PDF export.

#### V4 — Overflow UX revisited (status: CONFIRMED, 2026-12-31)
- **CONFIRMED: Preview frame + corner badge; Presenting and PDF stay clean.**
  - In the authoring Preview only, an overflowing slide gets a high-contrast
    frame and a corner badge (e.g. "Overflow — content clipped").
  - Presenting and PDF remain clean, clipped, and identical to each other; no
    badge or frame ever appears there.
  - The editor issue list keeps details (slide number, amount clipped).
  - This amends T18a: Preview is no longer pixel-identical to Presenting when a
    slide overflows; otherwise the shared layout/display list is unchanged.
  - Elements cut off are not individually highlighted (that was an option, not
    chosen).

#### V6 — Assets (status: CONFIRMED, 2026-12-31)
- **CONFIRMED: neutral placeholder + editor warning; export allowed.**
  - A missing image (deleted, moved, renamed, wrong path) renders as the same
    neutral placeholder box (muted border, "Image unavailable") in Preview,
    Presenting, and PDF. The editor issue list shows the path and reason.
  - PDF export is never blocked by a missing asset; the placeholder is part of
    all three outputs, and rendering auto-recovers when the file reappears.
  - **Path rules (confirmed with the choice):** image paths are relative to the
    deck file's folder and may point into subfolders; paths escaping the deck
    folder (`..`), absolute device paths, and remote `http(s)` URLs are not
    fetched and count as invalid/missing. Assets are re-checked as files change.
  - PROPOSED detail: the placeholder takes the image slot's box (declared slot
    dimensions or a default aspect) so layout does not jump; it is not omitted
    and surrounding content does not reflow around its absence.

#### V5 — Document reliability (consolidated; sub-questions V5a–V5c)
- **V5a — Atomic saves (CONFIRMED, 2026-12-31): temp + atomic replace, fallback
  with notice.**
  - Write the full new text to a sibling temp file in the deck folder, flush and
    close, then rename over the `.md`; only then is it "saved". Debounce ~1–2 s,
    with immediate flush when leaving the editor or backgrounding the app.
  - If a provider refuses rename-over-existing, fall back to an in-place write
    and show a one-time notice for that folder.
  - Temp files are cleaned up on start; the sync tool may briefly see a temp
    file (sync ignore rules can address that later).
  - Source: T17a autosave directly to the `.md`; T17b reload/conflict rules
    remain in force.
- **V5b — Undo/redo boundaries (CONFIRMED, 2026-12-31): reset on external reload
  and on closing the deck.**
  - Undo/redo lives as long as the deck stays open (across pane switches,
    backgrounding, autosaves).
  - Cleared when the deck is closed, and whenever an external version replaces
    the buffer (idle auto-reload, or Reload chosen in the conflict banner).
  - Keep mine / Save as copy keep the local history. Undo never crosses a
    reload boundary.
- **V5c — External deletion/move (CONFIRMED, 2026-12-31): always pause and ask.**
  - Autosave pauses immediately; typing stays in memory (undo still works).
  - A banner always appears: "Deck was deleted or moved outside SlideMD" with
    **Recreate file** (writes current text atomically and resumes), **Save a
    copy as…**, and **Close**. Nothing is written unless the user chooses.
  - Applies whether idle or typing; a move/rename is handled by closing and
    reopening from the new location (no automatic relinking).

#### V7 — Accessibility and RTL (sub-questions V7a–V7d)
- **V7a — Direction model and mirroring (CONFIRMED, 2026-12-31).**
  - Deck direction: frontmatter `direction: rtl | ltr`; default is auto-detected
    from the deck's first strong character (title / first slide). Per-slide
    override is allowed (`dir: rtl | ltr` for a slide).
  - On an RTL slide, layout templates mirror horizontally: columns flow
    right-to-left, image-left slots move to the right, titles/body/lists/
    footer/section label align right, progress direction mirrors.
  - Inside paragraphs, Unicode bidi still applies: English paragraphs, Latin
    terms, numbers, math, and code keep their natural direction (math and code
    are always LTR, per V2). Digits are rendered as typed; no automatic
    conversion between Western and Arabic-Indic digits.
  - PROPOSED syntax detail: the per-slide override is a slide directive/comment
    in the deck header rather than a new YAML block inside the body; exact
    directive spelling is settled with the SlideMD syntax spec.
- **V7b — RTL navigation (CONFIRMED, 2026-12-31): mirror spatial controls for
  RTL decks.**
  - In an RTL deck: next = tap left third, swipe right, ArrowLeft; back is the
    mirror (tap right third, swipe left, ArrowRight). Slide/push transitions run
    right-to-left.
  - Space / PageDown / PageUp keep next/previous. Determined by the **deck**
    direction only; per-slide direction overrides never change navigation.
  - Applies to presenting (and mirrored tap zones are only a presenting
    interaction; the editor preview has no tap zones).
- **V7c — Accessibility scope (CONFIRMED, 2026-12-31).**
  - Editor and presenting controls are TalkBack/Voice Access friendly: labels on
    icon buttons, logical focus order, 48 dp touch targets, visible focus,
    contrast, never relying on color alone.
  - App chrome honors the system font scale; the fixed slide canvas does not
    scale with it (slide layout is a fixed slide, as designed).
  - In presenting, TalkBack can read the current slide's title and text content;
    Markdown image alt text is surfaced to accessibility services (and kept in
    the editor's image info).
  - PDF stays **untagged** in v1: selectable/searchable text, but no PDF/UA
    structure tree, tagged reading order, or alt text in the exported PDF.
    Tagged PDF would need a custom tagging layer and its own spike — out of v1.
- **V7d — App UI language (CONFIRMED, 2026-12-31).**
  - App chrome is **English (LTR)**: menus, buttons, banners, issue messages.
  - Decks may be Arabic, English, or mixed; slide content, footers, numbering
    labels, and equations follow the deck's own direction/language.
  - Arabic UI is deferred; adding it later must not require redesign.

### Validation and alignment program (user directive — 2026-12-31)
In answer to the T20 interop question the user redirected discovery to a focused
program: **complete the remaining requirements and resolve important technical
uncertainties before implementation**, without writing application code yet.
The program has ten areas, discussed **one at a time**, each recorded here with
its own status.

Status vocabulary used throughout the program:
- **CONFIRMED** — decided by the user; binding for the spec.
- **PROPOSED** — recommended by the agent; awaits the user's confirmation.
- **UNRESOLVED** — open question; user has not decided.
- **BLOCKED** — cannot yet be verified: the spike code is not written yet, or
  verification needs a device/emulator path that CI does not provide yet
  (builds still run only on GitHub Actions). A blocked assumption is never
  recorded as fact.

| # | Area | Status |
| --- | --- | --- |
| V1 | PDF proof of concept: slide-sized vector pages, selectable Arabic/English text, embedded fonts, equations, SVG text | CONFIRMED criteria (strict logical-order Arabic; fix PDF layer); execution BLOCKED (spike not written yet) |
| V2 | Math engine: validate RaTeX-style on Android; JLaTeXMath fallback | CONFIRMED criteria (fixed academic test set, LTR math, fallback on hard failure); execution BLOCKED (spike not written yet) |
| V3 | Diagram engine: Pele + embedded QuickJS, SVG parsing, memory, errors; backend replaceable | CONFIRMED failure display (neutral placeholder); spike criteria PROPOSED, execution BLOCKED (spike not written yet) |
| V4 | Overflow UX: owner-facing overflow indicator in Preview (revisits T18a) | CONFIRMED (Preview frame + corner badge; Presenting/PDF clean) |
| V5 | Document reliability: atomic saves, undo/redo, external changes, conflicts | CONFIRMED (V5a atomic saves; V5b undo boundaries; V5c deletion banner) |
| V6 | Assets: missing, moved, or deleted referenced assets | CONFIRMED (neutral placeholder; editor warning; export allowed; relative paths only) |
| V7 | Accessibility and RTL: Arabic RTL, mixed Arabic/English, navigation, accessibility | CONFIRMED V7a–V7d (direction/mirroring, RTL navigation, accessibility, UI language); V7e text rules PROPOSED |
| V8 | Academic numbering: equations/theorems, references, reordering | UNRESOLVED |
| V9 | Themes and fonts: missing themes, font fallback, deck-local fonts | UNRESOLVED |
| V10 | Presentation state kept separate from the Markdown document model | UNRESOLVED |

**Requirement confirmed by the directive (2026-12-31):** slide content must
support **Arabic and English**, and the PDF proof of concept must verify
selectable Arabic/English text. Detailed RTL/accessibility rules are discussed
under V7.

#### V1 — PDF proof of concept (status: UNRESOLVED criteria; execution BLOCKED)
- **Why BLOCKED:** the repository and CI now exist (section 3a), but the PDF
  proof-of-concept spike has not been written yet; the host still has no
  Java/Gradle/Android SDK, and on-device copy verification needs a
  device/emulator path not yet set up in CI. No PoC has been executed or
  measured, so all results below remain unverified assumptions, not facts.
- **Desk research (sources, not results):**
  - Native `PdfDocument` draws through Skia's PDF backend. Skia shapes text with
    HarfBuzz and emits embedded subset fonts with ToUnicode maps, but RTL runs
    are commonly written to the content stream in **visual glyph order**.
    Extractors then return Arabic/Hebrew reversed or disconnected unless the
    writer emits `/ActualText` spans or logical-order text.
  - Public issue reports (2026) show several PDF-producing tools hit exactly
    this: WordCraft ("Hebrew and Arabic text extracts reversed... searching and
    copy-paste fail"), react-pdf ("RTL text layer: ligature glyphs' ToUnicode
    in logical order ... pdf.js extracts swapped pairs"), and the PDF craft
    project, which added `/ActualText` per line to preserve typing order.
    Conclusion: **selectable, correctly ordered Arabic is a real risk, not a
    given**; whether Android's `PdfDocument` handles it is unknown until the
    PoC runs.
  - ToUnicode maps cannot fix ordering by themselves; `/ActualText` marked
    content or logical-order glyph emission is the known remedy, and its
    support differs between extractors (Poppler, PDFium, pdf.js). The PoC must
    test extraction, not just visual rendering.
- **PoC harness to be defined (proposal):** an Android instrumentation test /
  small debug screen in a spike module that renders one PDF per case with
  `PdfDocument` at exact 16:9 (13.333×7.5 in) and 4:3 (10×7.5 in) page sizes:
  1. English paragraph (text extraction, embedded font, no margins)
  2. Arabic paragraph (visual shaping, bidi with Latin/digits, extraction order)
  3. Mixed Arabic/English heading and bullet list
  4. Display formula + inline formula (vector, glyphs extractable?)
  5. Vector diagram sample (from the Pele/SVG path) + SVG text
  6. Table with Arabic cells; callout text
  Outputs: PDF files + extraction reports from at least two independent
  extractors (e.g., Poppler `pdftotext`, PDFium/pdf.js) + on-device copy test.
- **CONFIRMED (V1, 2026-12-31): strict logical-order selectable Arabic.**
  - Copy, search, and text extraction of Arabic must return logical-order
    characters with mixed Latin and digits intact, verified with at least two
    independent extractors (Poppler `pdftotext`, PDFium/pdf.js) and an on-device
    copy test. Arabic is never converted to outlines.
  - If `PdfDocument`/Skia emits visual-order text, keep the Compose renderer and
    fix only the PDF writer (a PDF post-processing pass adding `/ActualText` /
    logical ordering, or a custom PDF writer) before considering anything else.
  - Page size, margins, embedded fonts, equations, and SVG text are verified by
    the same PoC; execution remains **BLOCKED** until a repo/CI or device run.
  - Caveat: ActualText/span support varies by reader (Poppler honours it
    generally; pdf.js has gaps); the PoC must name which readers pass, and the
    on-device viewer/copy test matters for the personal workflow.

### Process
- Interactive requirements discovery before any implementation.
- Questions asked progressively, one topic at a time; technical choices
  explained, alternatives suggested, unclear or conflicting requirements challenged.
- Documentation maintained throughout: confirmed decisions, proposed ideas,
  unresolved questions, development status.
- EGM plugin used as part of the workflow.

## 3a. Implementation Bootstrap (started 2026-12-31)

Discovery was **paused by the user** ("I am tired, start on coding") after V7d.
The remaining topics are carried forward, not cancelled: V7e mixed Arabic/English
text rules, V8 academic numbering, V9 themes/fonts, V10 presentation state,
T20 interop, T21 naming/distribution, T22 core/parser/minSdk policy, T23
build/CI/repo layout, T24 MVP scope. V1–V3 spike criteria are settled on paper
but the spike modules are not written yet, so execution stays BLOCKED.

### Provisional defaults (UNCONFIRMED — chosen only to unblock the skeleton)
- App name **SlideMD**; applicationId / namespace `com.slidemd.app`; core
  package `com.slidemd.core` (final naming is T21).
- `minSdk = 26`, `compileSdk = targetSdk = 35`, JDK 17.
- Toolchain: **Gradle 8.10.2, AGP 8.7.3, Kotlin 2.1.0, Compose BOM 2024.12.01,
  activity-compose 1.9.3, core-ktx 1.15.0, lifecycle 2.8.7, JUnit 4.13.2.**
  Deliberately an established, mutually compatible stack rather than the newest
  Dec 2026 releases (AGP 9.6/9.7 alphas, Kotlin 2.5.0, Compose BOM 2026.12.00,
  Gradle 9.9.4 are current) to avoid AGP 9 built-in-Kotlin changes until CI can
  validate them. Every pinned artifact URL was checked (HTTP 200) on 2026-12-31;
  upgrading is a later, deliberate step. Gradle was corrected from 8.11.1 to
  **8.10.2**: AGP 8.7.3 requires Gradle ≥ 8.9, and Kotlin 2.1.0 is officially
  supported/tested up to Gradle 8.10, so 8.10.2 satisfies both; 8.11.1 was
  outside the Kotlin-supported range.
- Modules: `:core` (pure Kotlin/JVM library, no Android dependencies) and
  `:app` (Android application, Compose). Version catalog in
  `gradle/libs.versions.toml`; no Gradle wrapper jar is committed yet — CI
  installs Gradle 8.10.2 via `gradle/actions/setup-gradle@v6`.
- Build path: `.github/workflows/android.yml` on GitHub Actions runs
  `gradle :core:test` and `gradle :app:assembleDebug` and uploads the debug APK.
  No local builds on the phone/Termux. Workflow actions are `actions/checkout@v7`,
  `actions/setup-java@v6` (Temurin 17), `android-actions/setup-android@v4`
  (platform 35 + build-tools 35.0.0), `gradle/actions/setup-gradle@v6`
  (Gradle 8.10.2, `cache-provider: basic`), and `actions/upload-artifact@v7`.
  All five major tags and the input names used were checked against their
  upstream `action.yml` on 2026-12-31.

### What exists now (first slice)
- `core/.../model/Deck.kt`: `Direction`, `AspectRatio` (13.333×7.5 in and
  10×7.5 in), `DeckMeta`, `Slide`, `Deck`.
- `core/.../parse/DeckParser.kt`: optional frontmatter (`title`, `short_title`,
  `author`, `date`, `direction`, `aspect`; unknown keys ignored), slide split on
  `---` outside ```/~~~ fenced blocks, CRLF/BOM normalization, no blank slides.
- `core/src/test/.../DeckParserTest.kt`: 12 unit tests — the 8 original tests
  plus 4 added during skeleton stabilization (consecutive/padded/trailing
  separators, unclosed leading delimiter, malformed frontmatter lines,
  Markdown + indentation + Unicode preservation).
- `app` (Material 3 UI redesign, 2026-12-31):
  - `theme/Color.kt` + `theme/Theme.kt`: Material 3 `SlideMDTheme` using
    Android 12+ dynamic color with a blue-seed light/dark fallback palette; all
    screens read semantic `MaterialTheme.colorScheme` roles.
  - `MainActivity.kt`: `enableEdgeToEdge()` + `SlideMDTheme { SlideMDApp() }`.
  - `ui/EditorWorkspace.kt`: `SlideMDApp` state + adaptive shell. Phone
    (`maxWidth < 600 dp`): `Scaffold` + `TopAppBar` + bottom `NavigationBar`
    with Edit / Preview destinations. Wide windows (`>= 600 dp`, tablets and
    landscape phones): `Scaffold` + `NavigationRail` with Edit / Split /
    Preview modes; wide split defaults to Split on `>= 840 dp` and single-pane
    modes are width-capped; `imePadding()` applied to the scaffold and saved
    state (`rememberSaveable`) for source, slide index and mode.
  - `ui/EditorPane.kt`: full-height multiline `OutlinedTextField` with explicit
    theme text/container/border/cursor/placeholder colors, monospace 15 sp /
    24 sp line height.
  - `ui/PreviewPane.kt`: preview card with `BoxWithConstraints` stage that fits
    the slide to both width and height while preserving `DeckMeta.aspectRatio`;
    `LinearProgressIndicator`, accessible Previous / Next `FilledTonalButton`s
    (48 dp minimum height, explicit theme-role disabled colors for readable
    boundary states), current-slide header. Slide text is still the raw
    placeholder renderer with heading emphasis (not the final SlideMD renderer).
  - `ui/UiComponents.kt` (`PaneHeader`, `SplitPaneIcon`) and `ui/SampleDeck.kt`.
  - New dependency: `androidx.compose.material:material-icons-core` (BOM-managed,
    1.7.6) for the Edit / PlayArrow / keyboard-arrow icons.
- `README.md`, `.gitignore` (build outputs, local SDK config, `.kotlin/`),
  `.github/workflows/android.yml`. Skeleton commit `7f645b3`, docs commit
  `b8048ba`, UI redesign commits `5d5ee82` and `2d8b911` pushed to `origin`. Repo-local Git
  identity set from the verified GitHub account (`Hysm25` /
  `302650875+Hysm25@users.noreply.github.com`, GitHub noreply address).
- `README.md`, `.gitignore` (build outputs, local SDK config, `.kotlin/`),
  `.github/workflows/android.yml`. Initial skeleton commit `7f645b3` on `main`
  was pushed to `origin` (`git@github.com:Hysm25/Slide.md.git`). Repo-local Git
  identity set from the verified GitHub account (`Hysm25` /
  `302650875+Hysm25@users.noreply.github.com`, GitHub noreply address).

### Classification (as of 2026-12-31, after CI run 53053154518)
- **Implemented**: core model + parser + 12 unit tests; Material 3 adaptive
  editor/preview UI (theme, phone and tablet scaffolds, editor pane, preview
  pane with ratio-fit stage and slide navigation); Gradle config; CI workflow;
  docs.
- **Tested and verified**: GitHub Actions run
  [#53050444737](https://github.com/Hysm25/Slide.md/actions/runs/53050444737)
  (push to `main`, commit `7f645b3`, conclusion **success**, job `build` took
  2m47s) succeeded end to end on its first run:
  - `:core:test` — BUILD SUCCESSFUL; the 12 JUnit tests in `DeckParserTest`
    ran and passed (see "Build verification status").
  - `:app:assembleDebug` — BUILD SUCCESSFUL; the debug APK was built and
    uploaded as artifact `slidemd-debug-apk`.
  - JDK 17, Android SDK (platform 35, build-tools 35.0.0), Gradle 8.10.2, and
    dependency resolution all worked in CI.
  - Material 3 UI redesign verified by
    [#53052636426](https://github.com/Hysm25/Slide.md/actions/runs/53052636426)
    (push, commit `5d5ee82`, conclusion **success**, job `build` 3m0s), then the
    disabled-button contrast follow-up verified by
    [#53053154518](https://github.com/Hysm25/Slide.md/actions/runs/53053154518)
    (push, commit `2d8b911`, conclusion **success**, job `build` 1m20s):
    `:core:test` passed and `:app:assembleDebug` compiled the UI, built the
    APK, and uploaded artifact `slidemd-debug-apk`.
- **Implemented but not yet verified**: runtime and visual behavior of the
  Compose UI on a device or emulator — edge-to-edge/status-bar insets, keyboard
  and `imePadding` behavior, phone vs tablet/landscape layouts, light/dark and
  dynamic colors, editor readability, preview aspect-ratio rendering, button
  states and TalkBack labels. The APK compiles and packages, but no
  UI/instrumented test runs, the app has not been launched, and **no runtime
  screenshots have been captured** (no device/emulator available; CI only
  builds and runs JVM tests). Also unverified: on-device installation, release
  builds/signing, and parser edge cases outside the 12 tests.
- **Planned**: real parser/Markdown, SAF storage and autosave, layout engine,
  display list, Compose/PDF renderers, themes/fonts, math, diagrams, charts,
  code highlighting, numbering/references, RTL mirroring, presenting, PDF
  export, settings, spike modules V1–V3.
- **Unresolved**: V7e, V8, V9, V10, T20, T21, T22, T23, T24; the provisional
  bootstrap defaults above (app ID, package names, SDK levels, toolchain)
  remain unconfirmed.

### What is NOT implemented yet
SAF folder picking, real file load/save and autosave, inline Markdown rendering,
layout engine and display list, themes, fonts, math, diagrams, charts, code
highlighting, numbering/references, RTL layout mirroring, presenting, PDF
export, settings, and all spike modules.

### Build verification status: VERIFIED by first CI run (2026-12-31)
- **Workflow run:** [Android CI #53050444737](https://github.com/Hysm25/Slide.md/actions/runs/53050444737),
  triggered by pushing `7f645b3` to `main`; conclusion **success**.
- **Android SDK setup:** `android-actions/setup-android@v4` installed
  `platforms;android-35` and `build-tools;35.0.0`; step succeeded.
- **Core unit tests:** `gradle :core:test` — BUILD SUCCESSFUL; the task
  executed (not up-to-date) and all 12 tests passed.
- **Debug APK:** `gradle :app:assembleDebug` — BUILD SUCCESSFUL; the APK upload
  step succeeded (artifact `slidemd-debug-apk`).
- **Material 3 UI redesign runs:** [Android CI #53052636426](https://github.com/Hysm25/Slide.md/actions/runs/53052636426)
  (commit `5d5ee82`, conclusion **success**) and
  [#53053154518](https://github.com/Hysm25/Slide.md/actions/runs/53053154518)
  (commit `2d8b911`, disabled-button contrast follow-up, conclusion **success**,
  job `build` 1m20s) both ran `:core:test` and `:app:assembleDebug` and uploaded
  the APK successfully.
- **Not verified by these runs:** app runtime/UI behavior on a device or
  emulator (no emulator, instrumented, or UI tests in CI), installing/launching
  the APK, visual screenshots, release builds/signing, and every feature listed
  under "Planned".
- **Process notes:** Review corrected the local Gradle version from 8.11.1 to
  8.10.2 before the first run (Kotlin 2.1.0 supported range), refreshed workflow
  action majors, and added four parser tests. These changes were validated by
  the successful run above.

## 4. Proposed Ideas (unconfirmed — do not treat as decisions)

- Core as a pure Kotlin multiplatform/JVM module (`:core` or KMP `commonMain`)
  with no Android dependencies; Android app consumes it. Exact module layout TBD.
- ~~Renderer strategy undecided~~ — settled by T15/T15a/T15b/T15c (native
  Compose renderer + native PDF; embedded JS engine for Pele; native math
  engine). The display-list split and the native SVG layer are proposals to be
  detailed in the architecture document, not yet confirmed design.
- ~~Presentation source stored as plain-text files vs database~~ — settled by
  T3 (plain `.md` files in a user-selected folder are the source of truth).

## 5. Interview Backlog

Status: `[x]` answered (details in section 3), `[>]` asking now, `[ ]` pending.

- [x] T1 Primary user, usage context, devices
- [x] T2 Delivery modes (presenting, PDF, external display)
- [x] T3 Deck storage, source of truth, multi-device transfer
- [x] T4 SlideMD syntax lineage
- [x] T5 Layout philosophy and overflow
- [x] T6 Manual layout model
- [x] T7 Layout template set for the first version (all seven families)
- [x] T8a Diagram engine: Mermaid syntax rendered with Pele (not Mermaid.js)
- [x] T8b Charts: chart blocks with inline CSV/TSV; bar, line, scatter, pie
- [x] T8c Components: baseline + syntax-highlighted code + numbered
      theorem/equation references; no citations, footnotes, or mhchem in v1
- [x] T9 Slide format: 16:9 default, 4:3 per-deck option, landscape only
- [x] T10 Input setup: touch-first, shortcuts as a bonus, no stylus recognition
- [x] T11 Presenting: overview/jump, incremental reveals, transitions; no notes/timer
- [x] T11a Reveals in PDF: final state only; page count equals slide count
- [x] T11b Transitions: slide-level presets only; reveals appear; reduce-motion honored
- [x] T12 Recurring elements: slide numbers, progress indicator, section label,
      footer text with variables; no corner logo
- [x] T13 Themes: built-in themes + CSS theme files
- [x] T14 PDF output: slide-sized vector pages, no margins, selectable text,
      embedded fonts
- [x] T15 Rendering architecture: native Compose renderer + native PDF
      (display-list backends); WebView-based rendering rejected
- [x] T15a Theme format: CSS-syntax theme subset (tokens + whitelisted simple
      properties), validated in Kotlin, warnings for unsupported CSS
- [x] T15b Pele under native rendering: embedded JS engine (QuickJS-class) runs
      Pele offline; SVG drawn natively in Compose and PDF; CSS vars resolved
- [x] T15c Math: native math engine (RaTeX-style), validated by spike; fallback
      JLaTeXMath-Android
- [x] T16 Fonts: bundled OFL set + deck-local custom fonts; fallback declared;
      fonts travel with the deck; no app-wide font library
- [x] T17 Editor layout: tablet split view with cursor-following slide preview;
      phone single pane with Edit/Preview/Present modes and slide list
- [x] T17a Saving: debounced autosave directly to the .md file; session-only
      undo/redo; no hidden copy or revision history
- [x] T17b External changes: reload when idle with a notice; banner with
      Reload / Keep mine / Save as copy when disruptive; conflict copies listed
      as separate decks; never silently overwrite
- [x] T18a Overflow display: clip at minimum scale; editor-only warning;
      preview, presenting, and PDF identical
- [x] T18b Presenting controls: tap thirds + swipes + keys; center-tap overlay;
      landscape locked, immersive, screen kept on; thumbnail overview; Back exits
- [x] T19 PDF destination: `<deck>.pdf` beside the deck with overwrite prompt;
      Share and Open actions; PDF syncs with the folder
- [ ] T20 Interop — **deferred, not answered**: user redirected the T20 question
      to the validation/alignment program (V1–V10) below
- [x] V1 PDF PoC: strict logical-order selectable Arabic/English; fix PDF layer if
      needed; Arabic never outlined; execution BLOCKED
- [x] V2 Math engine: fixed ~30-formula academic test set, LTR math, Arabic in
      \text{} best-effort; fallback to JLaTeXMath on hard failure; execution BLOCKED
- [x] V3 Diagram engine: neutral placeholder in preview/presenting/PDF; failure
      never blocks export; spike criteria proposed; replaceable backend
- [x] V4 Overflow UX: Preview frame + corner badge on overflowing slides;
      Presenting and PDF clean and identical; T18a amended
- [x] V5a Atomic saves: temp file + atomic rename over SAF; in-place fallback
      with a one-time notice; debounce ~1–2 s + flush on leave/background
- [x] V5b Undo: lives while deck stays open; reset on external reload and on
      closing the deck; never crosses a reload boundary
- [x] V5c External deletion: autosave pauses; banner Recreate file / Save a copy
      as… / Close; never writes unless chosen
- [x] V6 Assets: neutral 'Image unavailable' placeholder in Preview/Presenting/
      PDF; editor lists path + reason; export allowed; relative deck-folder
      paths only, no remote fetch, auto-recovers
- [x] V7a RTL direction model: deck direction + per-slide override; layouts
      mirror in RTL; paragraph bidi, math/code LTR
- [x] V7b RTL navigation: spatial controls mirror in RTL decks; Space/Page keys
      stay logical; deck direction only
- [x] V7c Accessibility: accessible app chrome + TalkBack slide reading + image
      alt text; PDF untagged (no PDF/UA) in v1
- [x] V7d App UI language: English LTR app chrome; Arabic/English/mixed deck
      content; Arabic UI deferred
- [ ] V7e Mixed Arabic/English text rules (proposed standard bidi rules; carry
      into syntax/renderer spec)
- [ ] V8 Equation/theorem numbering and references
- [ ] V9 Missing themes, font fallback, deck-local font handling
- [ ] V10 Presentation state separation
- [ ] T21 Naming and distribution: app name, package ID, personal-only vs later release
- [ ] T22 Core module shape and parser strategy; minSdk/targetSdk; dependency policy
- [ ] T23 Build/CI: repo layout, Gradle setup, GitHub Actions, signing, artifacts
- [ ] T24 MVP scope, phasing within v1, success criteria

## 6. Status Log

- **2026-12-31** — Environment inspected; EGM plugin verified. Discovery started.
  No code written.
- **2026-12-31** — Topic 1 answered: personal tool; phone + tablet both
  first-class (tablet authors, phone edits/reviews/presents).
- **2026-12-31** — Topic 2 answered: in-app full-screen presenting + PDF export;
  no external display/presenter view.
- **2026-12-31** — Topic 3 answered: plain files in a user-selected folder (SAF),
  source of truth is the files.
- **2026-12-31** — Topic 3a answered: folder-sync tool moves files between
  phone and tablet; app must tolerate outside changes/conflicts.
- **2026-12-31** — Topic 4 answered: Marp-inspired with own extensions, no Marp
  compatibility promise.
- **2026-12-31** — Topic 5 answered: auto-fit within deterministic templates;
  overflow warns in editor; never auto-split.
- **2026-12-31** — Topic 6 answered: named templates + slot blocks; custom grid
  deferred; explicit layout overrides automatic choice.
- **2026-12-31** — Topic 7 answered: all seven template families wanted in v1
  (title/section, text, image, statement, equation, references, blank). Topic 8
  (academic components) asked.
- **2026-12-31** — Topic 8a answered: diagrams use Mermaid syntax rendered with
  Pele. Verified Pele is a JS library (MIT), so it still requires a JS runtime
  and SVG renderer on Android. Topic 8b (charts) asked.
- **2026-12-31** — Topic 8b answered: chart blocks with inline CSV/TSV data;
  bar, line, scatter, pie; no external data files or function plots in v1.
  Topic 8c (remaining academic components) asked.
- **2026-12-31** — Topic 8c answered: v1 adds syntax-highlighted code blocks
  and numbered theorem/equation environments with cross-references; no citation
  engine, footnotes, or mhchem. Topic 9 (slide format/aspect ratio) asked.
- **2026-12-31** — Topic 9 answered: landscape; 16:9 default, 4:3 per-deck
  option; PDF pages follow deck ratio. Topic 10 (input setup) asked.
- **2026-12-31** — Topic 10 answered: touch-first with keyboard shortcuts as a
  bonus; no stylus handwriting. Topic 11 (presenting features) asked.
- **2026-12-31** — Topic 11 answered: presenting includes overview/jump,
  incremental reveals, and slide transitions/animation; speaker notes and
  presenter timer are not in v1. Follow-up T11a (reveals in PDF export) asked.
- **2026-12-31** — Topic 11a answered: PDF export shows the final state of all
  reveals (one page per slide); transitions omitted from PDF. Follow-up T11b
  (transition/animation scope) asked.
- **2026-12-31** — Topic 11b answered: slide-level transition presets only;
  revealed blocks appear without per-element animation; honors reduce-motion.
  Topic 12 (recurring elements) asked.
- **2026-12-31** — Topic 12 answered: slide numbers, progress indicator,
  current section label, and variable-based footer text; no corner logo.
  Topic 13 (theme customization model) asked.
- **2026-12-31** — Topic 13 answered: built-in themes plus CSS theme files.
  Flagged that this makes a browser-grade CSS engine (WebView) the leading
  renderer candidate and concentrates risk in PDF export. Topic 14 (PDF output
  fidelity) asked next, before rendering architecture.
- **2026-12-31** — Topic 14 answered: slide-sized vector PDF pages required
  (exact deck ratio, no margins, selectable text, embedded fonts). Researched
  Android PDF options; exact 16:9 vector output is feasible but requires an
  early technical spike. Topic 15 (rendering architecture) asked.
- **2026-12-31** — Topic 15 answered: native Compose renderer + native
  PdfDocument, using a shared display list. Conflicts flagged with T13 (CSS
  themes), T8a (Pele is JS), and math. Follow-up T15a (theme format) asked.
- **2026-12-31** — Topic 15a answered: CSS-syntax theme subset (tokens plus
  whitelisted simple properties), Kotlin validator, warnings for unsupported
  CSS. Follow-up T15b (running Pele natively) asked.
- **2026-12-31** — Topic 15b answered: embedded JS engine (QuickJS-class) + native
  SVG drawing for Pele; CSS custom properties resolved natively. Researched
  native math options (RaTeX MIT/Rust, young; JLaTeXMath-Android GPL, archived).
  Follow-up T15c (math) asked.
- **2026-12-31** — Topic 15c answered: native math engine (RaTeX-style) with a
  validation spike; JLaTeXMath-Android as fallback. Core owns deck-wide
  equation/theorem numbering. Topic 16 (typography/fonts) asked.
- **2026-12-31** — Topic 16 answered: bundled curated OFL font set plus
  deck-local custom fonts in the deck folder; declared fallback; no app-wide
  font library. Topic 17 (editor layout and live preview) asked.
- **2026-12-31** — Topic 17 answered: tablet split view (editor + live current
  slide preview following the cursor); phone single-pane Edit/Preview/Present
  modes with slide list. Follow-up T17a (saving model) asked.
- **2026-12-31** — Topic 17a answered: debounced autosave directly to the .md
  file; undo/redo limited to the current editing session. Follow-up T17b
  (external-change/conflict behavior) asked.
- **2026-12-31** — Topic 17b answered: reload when idle with notice; banner
  (Reload / Keep mine / Save as copy) when disruptive; conflict copies listed as
  separate decks; external changes never silently overwritten. Follow-up T18a
  (overflow display in presenting/PDF) asked.
- **2026-12-31** — Topic 18a answered: clip at minimum auto-fit scale; overflow
  warning only in the editor; preview, presenting, and PDF identical. Follow-up
  T18b (presenting controls) asked.
- **2026-12-31** — Topic 18b answered: accepted tap zones + swipes + key
  navigation, center-tap minimal overlay, thumbnail overview, landscape lock,
  immersive full-screen, screen on. Topic 19 (PDF export mechanics) asked.
- **2026-12-31** — Topic 19 answered: PDF saved beside the deck as
  `<deck>.pdf`, overwrite prompt, Share/Open actions, syncs with folder. Topic
  20 (interop) asked.
- **2026-12-31** — T20 interop question answered with a redirect (not a choice):
  the user directed a focused validation/alignment program with ten areas
  (V1–V10), one-at-a-time discussion, CONFIRMED/PROPOSED/UNRESOLVED/BLOCKED
  status labels, no application code yet, ending in an implementation-ready
  specification plus required technical spikes. Added the program table and
  backlog items; T20 deferred.
- **2026-12-31** — V1 answered: strict logical-order selectable Arabic/English in
  PDF; if PdfDocument emits visual-order RTL, fix the PDF writer layer (ActualText
  post-process or custom writer), keep Compose renderer; Arabic never outlined.
  Execution of the PoC stays BLOCKED on repo/CI/device.
- **2026-12-31** — V2 answered: fixed academic formula test set, math always LTR,
  Arabic inside \text{} best-effort; fall back to JLaTeXMath-Android if a hard
  spike item fails. Execution BLOCKED.
- **2026-12-31** — V3 answered: broken/unsupported diagrams show a neutral
  placeholder in Preview, Presenting, and PDF (editor shows full Pele error);
  never blocks export. Spike criteria proposed; backend behind replaceable
  `DiagramRenderer` interface. V4 (overflow indicator in Preview) asked.
- **2026-12-31** — V4 answered: Preview shows a high-contrast frame + corner
  badge on overflowing slides; Presenting and PDF stay clean and identical;
  T18a amended. V5a (atomic save strategy) asked.
- **2026-12-31** — V5a answered: temp file + atomic rename in the deck folder,
  in-place fallback with one-time notice, ~1–2 s debounce, flush on leave or
  background. V5b (undo/redo boundaries) asked.
- **2026-12-31** — V5b answered: undo/redo lives while the deck stays open and is
  reset on external reload or deck close; Keep mine/Save as copy keep history.
  V5c (external deletion) asked.
- **2026-12-31** — V5c answered: external deletion/move always pauses autosave
  and shows Recreate file / Save a copy as… / Close; nothing written unless
  chosen. V5 complete. V6 (missing assets) asked.
- **2026-12-31** — V6 answered: missing images show a neutral 'Image unavailable'
  placeholder in Preview/Presenting/PDF; editor lists path + reason; export
  allowed; relative deck-folder paths only, no remote fetch, auto-recovery.
  V7a (RTL direction model) asked.
- **2026-12-31** — V7a answered: deck direction with per-slide override; templates
  mirror in RTL; paragraph bidi keeps Latin/numbers/math/code natural. V7b
  answered: spatial navigation mirrors for RTL decks (tap left/swipe right/
  ArrowLeft = next), Space/Page keys logical. V7c (accessibility scope) asked.
- **2026-12-31** — V7c answered: accessible app chrome and controls, TalkBack
  can read slide title/text in presenting, image alt text used, app chrome
  honors font scale while the slide canvas does not; PDF stays untagged in v1.
  V7d (UI language) asked.
- **2026-12-31** — V7d answered: English LTR app chrome; decks may be Arabic,
  English, or mixed; Arabic UI deferred. **Discovery paused at the user's request
  to start implementation.** Carried-forward open items: V7e mixed-text rules,
  V8 numbering, V9 themes/fonts, V10 presentation state, T20 interop, T21–T24.
  Implementation bootstrapped with provisional defaults recorded below.
- **2026-12-31** — User asked to start coding (tired of the interview).
  Discovery paused. Bootstrapped the project skeleton: Gradle Kotlin DSL with
  `:core` (pure Kotlin parser + 8 tests) and `:app` (minimal Compose editor and
  raw-text preview), version catalog, GitHub Actions workflow, README, local
  git repo. Build NOT yet verified (BLOCKED on first CI run / repo). Remaining
  discovery items carried forward.
- **2026-12-31** — Skeleton stabilization review (no new features). Connected
  remote `origin` to `git@github.com:Hysm25/Slide.md.git`; workflow refreshed
  (`checkout@v7`, `setup-java@v6`, `setup-android@v4` with packages,
  `setup-gradle@v6` + Gradle 8.10.2, `upload-artifact@v7`); Gradle corrected
  from 8.11.1 to 8.10.2 to stay inside Kotlin 2.1.0's supported range while
  meeting AGP 8.7.3's minimum (≥ 8.9). Added 4 parser tests (total 12).
  Documentation now separates Implemented / Verified / Implemented-but-
  unverified / Planned / Unresolved. First CI run was pending at that point.
- **2026-12-31** — Skeleton stabilization verified. Committed the skeleton as
  `7f645b3` ("Bootstrap SlideMD skeleton with core parser and Android CI") on
  `main` and pushed to `origin` (`Hysm25/Slide.md`); repo-local identity
  `Hysm25 <302650875+Hysm25@users.noreply.github.com>`. GitHub Actions run
  [#53050444737](https://github.com/Hysm25/Slide.md/actions/runs/53050444737)
  **succeeded**: `:core:test` passed (12 tests), `:app:assembleDebug` built the
  debug APK and uploaded artifact `slidemd-debug-apk`. Core tests and debug
  build are now **tested and verified**; app runtime is **implemented but not
  yet verified**; V7e, V8–V10, T20–T24 remain **unresolved**. No feature work
  (SAF, autosave, rendering, PDF) was started.
- **2026-12-31** — Material 3 Android UI redesign implemented and pushed as
  `5d5ee82` ("Redesign Android UI with Material 3 adaptive workspace").
  Replaced the ad-hoc header/buttons/text field with `Scaffold`, `TopAppBar`,
  phone `NavigationBar` (Edit/Preview), tablet `NavigationRail`
  (Edit/Split/Preview), Material 3 theme files (`Color.kt`, `Theme.kt` with
  dynamic color + blue-seed light/dark schemes), explicit editor colors, and a
  ratio-fit preview stage with accessible Previous/Next controls and progress.
  Added only `material-icons-core` (BOM-managed). CI run
  [#53052636426](https://github.com/Hysm25/Slide.md/actions/runs/53052636426)
  **succeeded**: core tests passed and the debug APK built/uploaded. No
  device/emulator runtime or screenshot verification was possible; app runtime
  remains implemented-but-unverified. Discovery topics V7e, V8–V10, T20–T24
  untouched; SAF, autosave, PDF, and real rendering were not started.
- **2026-12-31** — Follow-up `2d8b911` ("Improve disabled slide navigation
  contrast"): Previous/Next `FilledTonalButton` disabled colors set explicitly
  from theme roles (`surfaceContainerHighest` container, `onSurfaceVariant`
  content) so boundary states stay readable instead of relying on the faint
  Material default disabled alpha. CI run
  [#53053154518](https://github.com/Hysm25/Slide.md/actions/runs/53053154518)
  **succeeded** (core tests, debug APK build/upload). Runtime/visual behavior
  remains unverified; no screenshots were captured.
