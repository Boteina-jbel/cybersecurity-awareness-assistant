# Blog Publication Guide — CyberGuard AI

This guide prepares the technical article for publication. The article has **not** been published, and no Medium or Dev.to URL exists yet. Publish it yourself after reviewing the draft.

## 1. Suggested titles

**Medium**
> Grounding Cybersecurity Advice in Evidence: Building a RAG Assistant with Spring Boot, ChromaDB, and React Native

**Dev.to**
> Building a Grounded Cybersecurity Assistant with Spring Boot, Spring AI, ChromaDB, and React Native

Both titles are accurate: the project uses Spring Boot 3.5, Spring AI 1.1, ChromaDB 1.0.9, Google Gemini models, and a React Native/Expo client.

## 2. Subtitle

> How a verified 31-document corpus, Gemini embeddings, and a mobile client turn a general-purpose LLM into a cited, defensive cybersecurity tutor — and what 36 RAGAS evaluation cases revealed.

## 3. SEO-friendly description (150–160 characters)

> A practical RAG case study: Spring Boot, Spring AI, ChromaDB, Gemini, and React Native, with a 31-document corpus, citations, and real RAGAS evaluation results.

Alternative, shorter:

> Build a cited cybersecurity assistant with Spring Boot, ChromaDB, Gemini, and React Native — plus an honest RAGAS evaluation.

## 4. Tags

**Medium (5 max):** RAG, Spring Boot, Cybersecurity, Artificial Intelligence, React Native

**Dev.to (4 max):** #rag, #springboot, #cybersecurity, #reactnative

Secondary suggestions if a platform allows more: `#java`, `#chromadb`, `#ai`, `#expo`, `#typescript`.

## 5. Cover image concept

A dark navy background (#071426) with a cyan shield outline on the left, a document stack flowing into a vector grid in the centre, and a mobile chat bubble with three citation chips on the right. Overlay the title in white and a small caption: "RAG · 31 documents · 1,958 chunks · cited answers". Keep text large enough to read on the Medium card. Do not put fake accuracy percentages on the cover.

## 6. Recommended platform

**Primary: Dev.to.** It supports long-form Markdown, fenced code blocks, tables, series, and canonical URLs. The article is already written in Markdown and can be pasted with minimal edits.

**Secondary: Medium.** Medium handles the narrative well but has weaker code-block and table support. Paste the Markdown through a converter, or copy the DOCX/PDF content and re-check every code block after pasting.

If you publish on both, set the Dev.to canonical URL to the Medium URL (or vice versa) to avoid duplicate-content issues.

## 7. Publishing instructions

### Dev.to
1. Create an account or sign in.
2. Click **Create Post**.
3. Paste `CYBERSECURITY_AWARENESS_ASSISTANT_TECHNICAL_POST.md`.
4. Replace every `images/figure-*.png` path with an uploaded image (Dev.to uploads images when you drag them into the editor).
5. Add the four tags listed above.
6. Add a cover image in the post settings.
7. Preview on desktop and mobile; check that tables and code blocks are readable.
8. Publish, then copy the public URL into your course submission.
9. Optional: add a canonical URL if the same article is published elsewhere.

### Medium
1. Create a story and paste the content (Medium does not import Markdown tables reliably).
2. Recreate the four tables as Medium tables or as images.
3. Re-check every code block; Medium may drop indentation when pasting.
4. Add the five tags listed above.
5. Set the subtitle and cover image.
6. Publish, then copy the public URL.

### Before publishing
- Replace `[Your Name]` in the DOCX cover.
- Replace all five image placeholders with real assets.
- Re-read the RAGAS numbers against `rag-evaluation/results/latest_baseline_report.md`.
- Confirm that no API key, JWT, admin password, or private URL appears in screenshots.
- Confirm that the article does not claim the system eliminates hallucination.
- Keep the limitations section; it is part of the technical credibility.

## 8. Screenshot and diagram checklist

| Placeholder | File to create | What to capture |
|---|---|---|
| Figure 1 | `images/figure-1-system-architecture.png` | Mobile → backend → PostgreSQL/ChromaDB → Gemini, with the RAG path highlighted |
| Figure 2 | `images/figure-2-rag-workflow.png` | Question → guard → retrieval → prompt → generation → citations |
| Figure 3 | `images/figure-3-ingestion-pipeline.png` | Manifest → loaders → chunker → embeddings → ChromaDB + PostgreSQL |
| Figure 4 | `images/figure-4-mobile-screens.png` | Home, Chat with a grounded answer, citation modal |
| Figure 5 | `images/figure-5-ragas-results.png` | Bar chart of the four RAGAS means from the archived report |

**Important:** do not invent screenshots or charts. Capture them from the running application and the archived report. Blur the admin email if you prefer not to show it.

## 9. Final checks before submission

- [ ] Author name added.
- [ ] All five placeholders replaced.
- [ ] All links open correctly.
- [ ] Tables render on the target platform.
- [ ] Code blocks keep indentation.
- [ ] No secrets or private data visible.
- [ ] RAGAS scores match the report.
- [ ] Limitations and future work are clearly labelled.
- [ ] Public URL copied for the course submission.
