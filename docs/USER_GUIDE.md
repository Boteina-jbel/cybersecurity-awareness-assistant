# CyberGuard AI — User Guide

Welcome to **CyberGuard AI**, your AI-Powered Cybersecurity Knowledge & Awareness Assistant.

---

## 1. Getting Started (Splash, Onboarding & Account)
1. **Onboarding:** Swipe or tap **Continue** through the three introduction slides explaining how CyberGuard AI grounds answers in official security standards (CISA, NIST, OWASP, ENISA, CERT/CC, Cybermalveillance.gouv.fr).
2. **Create Account / Sign In:** Register with your full name, email, a strong password (minimum 8 characters), and choose your preferred language (**English `EN`** or **Français `FR`**). Your JWT session tokens are stored encrypted in your device's Keychain / Keystore via Expo SecureStore.

---

## 2. Home Dashboard
- **Ask CyberGuard AI Card:** Tap the hero card to open a fresh grounded RAG chat.
- **Daily Security Tip:** Displays an actionable daily cybersecurity recommendation with its official source organization.
- **Suggested Questions:** Tap any starter chip to immediately launch a pre-filled cybersecurity question.
- **Cybersecurity Topics & Recent Conversations:** Jump directly into any of the 6 core security domains or resume your recent chats.

---

## 3. AI Assistant (RAG Chat Screen)
1. **Optional Topic Filter:** Select a category pill (*Phishing*, *Auth & MFA*, *Ransomware*, *Web Sec*, *Network & PII*, *Frameworks*) or leave on **All Topics** for full cross-corpus search.
2. **Ask Questions (EN or FR):** Type your question (e.g., *"How does phishing-resistant MFA protect against credential theft?"* or *"Que faire en cas de rançongiciel ?"*). Follow-up questions like *"How can I protect myself against it?"* automatically preserve conversation context.
3. **Trust Badges:**
   - **VERIFIED RAG SOURCES (Green):** Answer is grounded in authoritative passages retrieved from ChromaDB.
   - **INSUFFICIENT CONTEXT (Amber):** Your question was outside the cybersecurity knowledge base; the assistant transparently declines to guess.
   - **DEFENSIVE GUARDRAIL (Coral):** Offensive/malicious requests are refused and redirected to defensive education.
4. **Consult Cited Sources:** Tap any citation chip below an answer (e.g., `AUTH-001 · NIST`) to open the **Source Details** sheet showing the document title, organization, page/section, semantic similarity %, and a button to **Open Official Source** in your browser.
5. **Copy, Retry & Feedback:** Copy the response to your clipboard, retry the last answer, or rate helpfulness with Thumbs Up / Thumbs Down.

---

## 4. Knowledge Explorer, History & Profile
- **Topics Tab (`Knowledge`):** Browse all 6 cybersecurity categories with indexed document counts and curated starter prompts.
- **History Tab (`History`):** Search past conversations by title, tap any entry to continue the thread, or tap the trash icon to delete it permanently.
- **Profile Tab (`Profile`):** Update your display name, switch between **English (EN)** and **Français (FR)**, inspect your connected backend URL, or sign out securely (revoking your refresh token).

---

## 5. Administrator Console (`ROLE_ADMIN` Only)
Users with the `ROLE_ADMIN` role see a **Knowledge Base Admin Console** card inside the Profile tab:
- View real-time statistics (Indexed Documents, Vector Chunks, Users, Conversations).
- Tap **Run Idempotent Corpus Ingestion** to index new/updated files from `sources-manifest.json` without duplicating unchanged vectors.
- Tap **Upload New Security Document** to upload a validated `.pdf`, `.html`, `.md`, `.txt`, `.json`, or `.csv` file (≤ 15 MB) for immediate vector indexing.
- Tap **Force Full ChromaDB Reindex** when upgrading the embedding model, or delete individual documents (synchronously removing both PostgreSQL records and ChromaDB vectors).
