<div align="center">
  <img src="assets/baby_laptop.png" alt="Wikipediar Baby Globe" width="130" />
  <h1>Wikipediar</h1>
  <p><strong>An animated Baby Globe companion for Windows & Android that pops up every 15 minutes with bite-sized Wikipedia facts.</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Windows-PySide6-0f172a?style=for-the-badge&logo=windows" alt="Windows" />
    <img src="https://img.shields.io/badge/Android-Kotlin%20%7C%20API%2026+-3ddc84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
    <img src="https://img.shields.io/badge/License-MIT-3b82f6?style=for-the-badge" alt="MIT License" />
  </p>

  <p>
    <a href="#-download">Download</a> •
    <a href="#-features">Features</a> •
    <a href="#-run-from-source">Run from Source</a>
  </p>
</div>

---

## ✨ Features

| Feature | Windows | Android |
| :--- | :---: | :---: |
| **Animated Baby Globe** (floating, breathing, click bounce) | ✅ | ✅ |
| **Topic Filters** (`All`, `History`, `Science`, `Space`, `Tech`, `Culture`) | ✅ | ✅ |
| **15-Min Smart Pop-Up** with **Know More**, **Next**, **Snooze 1h** | ✅ | ✅ |
| **Draggable Anywhere** on screen | ✅ | ✅ |
| **Fullscreen / Game Guard** (auto-defers pop-ups) | ✅ | — |
| **Zero API Keys** (Wikimedia REST & Category APIs + seen cache) | ✅ | ✅ |

---

## 📥 Download

Grab the latest ready-to-run builds from **[Releases](https://github.com/Belal-ElKhayat/wikipediar/releases)**:

- **Windows:** `Wikipediar.exe` — double-click and run (no Python needed)
- **Android:** `Wikipediar-debug.apk` — install on Android 8.0+ and grant *Display over other apps*

---

## 🛠️ Run from Source

### Windows (`Python 3.10+`)
```bash
cd Windows
pip install PySide6 requests
python wikipediar.py
