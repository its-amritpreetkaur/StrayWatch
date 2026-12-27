# StrayWatch 🐾🚨

**StrayWatch** is a community-driven, real-time hazard reporting Android application built for daily commuters and local neighborhoods. Inspired by the visual discovery of Snap Map and the community accountability of Reddit, StrayWatch replaces opaque "black-box" government grievance portals with a transparent, crowdsourced safety network.

---

## 🎯 The Problem & Our Solution

Traditional municipal grievance portals hide complaints behind ticket numbers—only the person who filed the report can track it, and hazards often sit unresolved for weeks. 

**StrayWatch flips the script through radical transparency:**
* **Visual Discovery:** Instead of burying hazards in text lists, active incidents (stray cattle on highways, aggressive dog packs, sudden roadblocks) appear as live glowing hotspots on an interactive dark-mode map.
* **Community Verification:** Anyone passing by can verify a report by voting **"Still there"** or marking it **"Resolved"**, keeping the map accurate without needing centralized moderators.
* **Anonymous Local Threads:** Every hazard pin includes a Reddit-style discussion feed with masked handles (e.g., `Citizen_A1B2`), allowing commuters to share real-time updates safely.

---

## ✨ Key Features

* **Dark-Mode Radar UI:** Built with Jetpack Compose and Material 3, featuring a high-contrast dark theme designed to reduce eye strain for night commuters.
* **Live Camera & Cloud Storage:** Uses Android's native camera launcher (`TakePicturePreview`) to capture real-time photo evidence, compresses it, and uploads it directly to **Firebase Storage**.
* **Interactive Hazard Heatmap:** Dynamically fetches live incident documents from **Cloud Firestore** and plots them as interactive pins.
* **Crowdsourced Status Tracking:** Users can update hazard statuses in real time (`Reported` → `Resolved`) directly from the incident detail screen.
* **Anonymous Discussion Feeds:** Real-time Firestore snapshot listeners power per-incident comment threads using auto-generated `Citizen_XXXX` handles.
* **User Profiles & History:** Secure **Firebase Authentication** with dynamic initial-based avatars and a personal "My Reports" dashboard.

---

## 🛠️ Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Kotlin |
| **UI Framework** | Jetpack Compose (Material 3) |
| **Navigation** | Jetpack Navigation Compose |
| **Authentication** | Firebase Auth (Email/Password) |
| **Database** | Cloud Firestore (Real-time listeners & sub-collections) |
| **File Storage** | Firebase Cloud Storage |
| **Image Loading** | Coil (`coil-compose`) |
