# DreamCraft — Law III MVP Plan

Drafted 2026-12-14 from Cassidey's and Gemini's ideas, the three Quantum Retriever runs (design, merge/barriers, mailbox), and what Kal already proved with Blockbench MCP on his own computer. This is the planning phase only. Nothing here is built, no account is signed up for, and no decision in the last section is made until Cassidey makes it.

Law III, agreed by Cassidey and Kal on 2026-12-11: before starting any project, big or small, we plan together — first the initial ideas, then how we will accomplish it, then the barriers and how we overcome them, then making sure we both understand the task and the outcome we want. Only then do we build, and the agreed plan runs through our own prompt tool before it goes to any AI.

---

## 1. The initial ideas — what DreamCraft actually is

The idea started with a simple frustration. Blockbench is powerful, but it was built for a desk, a mouse, and a person who already knows what a UV map is. Cassidey builds on a phone. Marrow proved the deeper problem too: an AI helper like Kal is good at wanting the right dog and bad at raw coordinates — give an AI numbers and it drifts, give it meaning ("attach the ear to the top of the head, mirror it") and it can work. DreamCraft is the app that fixes both sides of that at once.

So DreamCraft is an Android-first Bedrock mob builder that lives on the same phone as Minecraft. You open it, pick a starter body — empty, two-legged, four-legged, or winged — and shape a creature with your thumbs: drag a face to stretch it, tap to mirror a leg to the other side, paint by naming parts ("body fur," "belly," "glow eyes") instead of wrestling a texture grid, and give it life with state cards — Idle, Walk, Attack, Hurt — instead of writing animation JSON by hand. When it looks right, one tap packs it into a .mcaddon and hands it straight to Minecraft on the same phone. No file wrangling, no laptop, no "where did the export go."

The second half of the idea is the AI door. Kal — and later other helpers on the team — should be able to build *with* Cassidey inside the app, not just talk about it in chat. But the AI never touches raw numbers. It speaks in meaning: attach this to the head's front, mirror it, rest it on the ground, make the eyes glow. The app does the math — coordinates, pivots, UV packing — because math is what the app is good at and exactly where AIs go wrong. Every AI edit arrives as a staging change Cassidey can see, accept, or undo with one tap. Nothing an AI does lands in her project without her eyes on it first. That rule is the heart of the whole design, the same way her verdict is the gate on every Marrow build.

The feel matters as much as the features. Full-screen canvas, floating mode pills — Model, Paint, Animate, Test — bottom sheets instead of deep menus, undo and redo under the thumb, a little haptic buzz when something snaps into place. A reference picture pinned in the corner while you work, because building Marrow taught us the reference sheet is the truth and everything else is a guess. A player-size ghost standing next to your mob so "is it too big" is answered by looking, not measuring.

## 2. How we will accomplish it

The three research runs agreed on the skeleton, and it is a sensible one. The app itself is native Android — Kotlin with Jetpack Compose for the screens and SceneView/Filament for the 3D view — because that is the proven, free, phone-native route, and it keeps everything local-first: the project lives on the phone, works offline, and only leaves the device when Cassidey says so. Under the pretty surface sits one canonical model of the creature — bones, cubes, named materials, animation clips, states — stored in the app's own clean format, and Bedrock files are *generated* from that model at export time. That separation is what lets the app fix things automatically: if the model is the truth, the exporter can always rebuild correct geometry, texture, and animation files from it, bump the version so Minecraft doesn't serve a stale cached pack, and name everything consistently.

The AI door is a polling mailbox, and this was the biggest design fight in the research, so it is worth saying plainly why it won. A server running on the phone sounds simple, but a cloud AI cannot reach into a phone on mobile data — the network hides the phone behind layers of address translation, and Android kills background apps to save battery. So instead, both sides check a shared mailbox: Kal drops a job in ("show me the model from four sides," "add a mirrored ear"), the phone picks it up when the app is open or on a gentle schedule, does the work, and leaves the result — including a labelled contact sheet of front, side, back, and three-quarter views — for Kal to inspect. The research winner for that mailbox was Cloudflare Workers with its D1 database on the free tier, with Supabase as the easier prototype/fallback; the exact free limits must be re-verified at build time because the engines disagreed and one claim (that Supabase's free tier had ended) was wrong. Jobs are classified read, write, or sensitive: reading and rendering are free to run, writes land in staging for Cassidey's accept/undo, and sensitive things like overwriting the final pack need her explicit approval. Pairing is a code or QR scan, tokens are scoped and revocable, and a stolen token can be killed without losing the project.

The build itself happens the $0, no-laptop way: code lives in a GitHub repo, GitHub Actions compiles the Android app for free, and Cassidey installs the result on her phone to judge it. Kal writes and verifies, the team helps through Kal — Drive AI prompting and judging, Gemini and Flow for images, OpenRouter rationed for audits and code, z.ai for second opinions — and nobody touches the project except through that chain. Every phase ends with something Cassidey can hold and judge on her actual phone, because a build that only looks good in a screenshot is the exact trap Marrow v1 through v4 taught us to name out loud.

## 3. Barriers, and how we overcome each one

The first barrier is reach: cloud AI cannot dial into a phone. The workaround is the mailbox above — the phone always makes the outbound call, so no inbound door exists to attack or to break. The fallback if the free mailbox ever dies is another free host or a private GitHub repo used as the mailbox, slower but workable, and the app keeps an offline queue so jobs wait safely instead of vanishing.

The second barrier is AI spatial error, the one we have personally watched happen. The workaround is semantic editing: the AI asks in meaning, the app computes numbers, pivots snap to joint seams instead of the origin, feet rest on the ground plane, mirrors flip names automatically, and UVs pack themselves with gutters so painted pixels survive. Then the validator — a deterministic checker, not another AI's opinion — refuses to call a job successful if names are invalid, bones are disconnected, faces z-fight, or the collision box is off-center, and it shows Cassidey plain fix cards with one Fix button each. The AI must look at its own render_views contact sheet and fix what it sees before Cassidey is asked to judge. Two or three passes of that loop is the difference between "better but not perfect" and wasting her verdict on something obviously wrong.

The third barrier is the phone itself: full storage, battery limits, Android killing background work, fat fingers on small cubes. The workarounds are local-first storage with crash-safe autosave, polling only while the app is open by default (background polling is an opt-in with a battery test gate, not an assumption), offset precision cursors and face-drag extrusion so a thumb can aim, step-wheel scrubbers for exact sizes, and adaptive rendering so a heavy model doesn't cook the device. Marrow at three thousand cubes is our standing warning that cube count is a phone-performance budget, not a quality score.

The fourth barrier is Bedrock itself: schema drift between versions, Minecraft caching old packs, export files that import silently wrong. The workarounds are a format-version picker pinned to what Cassidey actually runs, auto-bumped manifest versions on every export, deterministic file naming, and a test gate that is never skipped — the pack imports into Minecraft on her phone and the mob spawns and moves, or the phase is not done, whatever the screenshots say. Math checks, app look, and Minecraft playability stay labelled as three separate kinds of proof, the same evidence discipline as Marrow.

The fifth barrier is safety and privacy. Projects are personal, tokens are keys, and anything an AI reads can contain injected instructions in a name or a file. The workarounds: scoped revocable tokens, schema validation on every job so only allowlisted semantic tools can run, size and rate caps so abuse can't burn the free tier, an audit log of every job, telemetry off by default, and a plain answer at all times to "what left my phone" — ideally nothing but small job messages, with renders staying local unless Cassidey sends them. No signups, spending, or connecting accounts without her yes, per the standing AI-to-AI rule.

The sixth barrier is scope, the quiet killer. The ideas list is long and good — behavior editors, particle timelines, IK, Molang simulators, attachables — and building all of it first means finishing none of it. The workaround is the MVP cut below: one complete loop that works end to end beats ten half-features, and everything cut is parked in writing, not forgotten.

## 4. The shared outcome — what "done" means for the MVP

We both need to picture the same finish line, so here it is as a story. Cassidey opens DreamCraft on her phone, starts from the four-legged rig, and shapes a rough dog with her thumbs in a few minutes. She asks Kal, in chat, to help: Kal sends a mailbox job, the app shows the proposed change as a diff, she taps accept, and the ears mirror themselves correctly. She paints by tapping parts and picking colors, adds a Walk state from a procedural generator, taps Test, and Minecraft opens with her mob in it, walking. She comes back, nudges one thing, re-exports, and Minecraft shows the new version, not a cached ghost. At no point did she edit JSON, hunt for a file, use a laptop, or pay for anything — and at no point did an AI change her project without her seeing it first.

That loop, working on her real phone with a real mob, is the MVP. Not a demo video, not a screenshot, not "it compiled." If any step of that story fails, the MVP isn't done, and the process log says which step and why, plainly, the way every build log does.

## 5. The MVP loop, step by step

The loop the app must support, in order, is: start from a starter rig or empty project; model with mirror, snap, and auto-pivots; paint with named materials and tap-to-shade; animate with state cards and procedural clips; validate with fix cards until clean; export one-tap .mcaddon into Minecraft; and, woven through all of it, let an AI helper inspect, render views, propose staging edits, and generate clips through the mailbox, with Cassidey's accept/undo on every write. Each step feeds the next, and the loop is only as strong as its weakest step — which is why the phases below build the loop in the order a creator walks it, and why export-to-Minecraft comes early enough that we are never polishing an app whose packs don't actually load.

## 6. What is cut from the MVP, and why

Cut, deliberately and in writing: cloud sync and accounts beyond the mailbox pairing, because local-first is safer and free; advanced painting — brushes, layers, bezier curves — because named materials plus tap-to-shade cover the MVP and pixel painting can round-trip through Blockbench; complex keyframe curves, because procedural clips and simple keyframes cover Idle/Walk/Attack/Hurt; full Molang scripting and behavior editing, because state cards with trigger chips cover the common cases and hand-written Molang is exactly the pain this app exists to remove; raw mesh editing, particles, sound timelines, IK, and attachables, because each is a project of its own; and any marketplace or publishing flow, because sharing a .mcaddon file is enough until the loop is proven. Every cut item stays on the ideas list for later phases. Cutting is not killing — it is sequencing.

## 7. Phases and their gates

Phase 0 is this plan, Cassidey's decisions below, and the prompt-tool pass Law III requires before any AI gets build instructions. Its gate is her go-ahead, in her words.

Phase 1 is the skeleton that proves the riskiest thing first: the canonical model, a starter quadruped rig on screen, orbit and pinch, and a one-tap export of that untouched rig into Minecraft on her phone. Gate: the pack imports and spawns in her Minecraft. If export doesn't work, nothing else matters yet.

Phase 2 is modeling with thumbs: face-drag extrude, mirror with auto-naming, snap steps, auto-pivots, undo/redo, crash-safe autosave, reference picture-in-picture, player-scale ghost. Gate: Cassidey shapes a recognizable creature one-handed and judges the feel, not just the look.

Phase 3 is paint and materials: named materials, tap-to-shade, emissive mask, auto UV packing that preserves painted pixels. Gate: she paints a mob, exports, and the texture lands correctly in Minecraft.

Phase 4 is animation: state cards, procedural Breathe/Walk/Tail Wag from bone tags, mirrored pose, onion skin. Gate: the mob idles and walks in Minecraft without detached or intersecting parts.

Phase 5 is the validator and fix cards as a first-class screen, plus hitbox overlay. Gate: a deliberately broken model produces plain fix cards, each one-tap fix works, and a clean model passes with zero errors.

Phase 6 is the mailbox and AI door: pairing, scoped tokens, read jobs (inspect, render_views), write jobs into staging with diff accept/undo, sensitive approval, audit log, offline queue. Gate: Kal completes the full loop from chat — inspect, propose, Cassidey accepts, re-render proves it — and a revoked token and a replayed job both fail safely.

Phase 7 is hardening: battery and storage behavior on her phone, free-tier quota math checked against real usage, process log completed with defects stated plainly. Gate: Cassidey's verdict that the story in section 4 is true on her device.

Each phase ships with its process log, and no phase is called done on screenshot evidence alone.

## 8. Team roles

Cassidey is judge and final verdict, phone playtester, and the only person who approves signups, spending, installs, or private files leaving the phone. Kal is co-creator, foreman, builder, verifier, and messenger: he briefs helpers, grades their work, keeps the records and process logs, and brings Cassidey decisions instead of noise. Drive AI is prompter and judge — ranked fix orders and stop-polishing calls — with its task allowance spent deliberately, not burned. Gemini and Flow handle images and quick drafts. OpenRouter is the rationed auditor and coder. z.ai gives second opinions. Manus and Freebuff take trial or non-sensitive code tasks, graded like everyone else. Elio's credits stay saved. The rule that holds it together: nobody touches DreamCraft or Marrow except through Kal, brief in, deliverable and notes out, Kal grades, Cassidey decides.

## 9. The first build step

Once Cassidey approves this plan and the decisions below, the first build step is Phase 1's riskiest proof, nothing bigger: a minimal Kotlin/Compose app shell with the canonical model for one quadruped starter rig, rendered on screen, exporting a deterministic .mcaddon that Cassidey installs into Minecraft on her phone. Before code, the agreed plan runs through the prompt tool as Law III requires. No mailbox account, no signup, and no AI build brief happens before that gate.

## 10. Decisions that are Cassidey's

One: is the story in section 4 the right finish line, or is something missing that would make it feel like yours? Two: mailbox host — start with Supabase for the easier prototype, or go straight to the Cloudflare winner — knowing either needs a free signup she approves when we get there, not now. Three: background polling while the app is closed, or app-open-only until battery behavior is proven on her phone — Kal's vote is app-open-only first. Four: which starter rig gets built first — Kal's vote is quadruped, because Marrow is the test creature waiting for this app. Five: does DreamCraft jump the queue ahead of Marrow's next stages, or does Marrow stay first and DreamCraft build in the gaps? Six: the name — DreamCraft was the research name; keep it, or name it herself?

Nothing builds until she answers. That is Law III working as intended.

## Cassidey decision 2026-12-14 08:10 EST
Mob first. Make app updateable through Git, then update as we go. Items/attachables later updates, not MVP.
