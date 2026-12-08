# Plex Studio 1.1 — Director Mode

Prompt-driven local Android editor, package com.plexstudio.app, studio branch only. Import one video or up to six images plus optional logo, apply instructions repeatedly, review a structured edit plan and silent preview, export H.264 MP4 (AAC if music selected). Offline rule-based English/Hinglish commands and optional Groq text planner with user-provided session-only key, no embedded credentials. AI receives only prompt, settings and counts/duration, not visual media. AI is not a video-generation or visual-analysis model. No object removal, transcription, reference-style recognition or generative edits. Original video audio is AAC passthrough at 1x only; unsupported codecs require mute or beat. Video decode samples at 12 fps in the 24 fps output; export can be slow on phones. Duration 1–60 seconds, aspect 9:16/16:9/1:1, 720p/1080p. Device and AI API runtime not yet tested.

Examples:
- 2 se 10 sec trim, cinematic, 9:16, zoom, beat, text "Feel the vibe"
- 15 seconds, MusicPlex promo, neon, fade, text "Feel every beat"
- slow motion, mute, black and white, no text

Build uses unchanged unsigned release configuration; use own existing key in MT Manager to update v1.0.0. No cloud renderer or 101 theme port in this version.
