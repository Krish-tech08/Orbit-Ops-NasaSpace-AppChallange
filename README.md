# Orbit Ops 🚀

**Massive NASA Images Explorer & Space Companion App**

---

## 1. 🎯 Overview

**Orbit Ops** is an Android app that lets users explore the universe **pixel by pixel**.  
It combines **gigapixel NASA imagery**, AI-powered assistance, and real-time space data into a futuristic, space-themed experience.

Key features include:

- Zoomable gigapixel-scale imagery of **Earth, Mars, Moon, Andromeda**, etc.
- Annotate features like craters, storms, galaxies, and save to Firebase.
- Compare datasets over time, across bands, or side-by-side overlays.
- AI-powered search and suggestions using **Stella, a space-themed chatbot** (powered by Groq + NASA APIs).
- Real-time ISS data: current location, speed, and orbit tracking.
- Heatmaps of user annotations and discoveries.

---

## 2. 📡 Data Sources

- **NASA GIBS** → Earth imagery tiles. [Docs](https://gibs.earthdata.nasa.gov)
- **NASA Mars Trek / Moon Trek** → Planetary gigapixel maps.
- **Hubble / JWST archives** → High-resolution space images.
- **USGS Astrogeology** → Lunar & Mars global maps.
- **ISS API** → Real-time ISS location and speed.

---

## 3. ⚙️ Tech Stack

### Frontend (Android)
- XML layouts & Jetpack Compose components
- Zoomable tile maps (Google Maps-like / OpenSeadragon in WebView)
- Material Design & MotionLayout animations

### Backend / Storage
- Firebase Firestore → User annotations, labels, and discoveries
- NASA APIs → Serve imagery tiles dynamically

### AI / ML
- **Stella AI Chatbot** → Groq API integration
- TensorFlow Lite → Optional pattern detection (craters, clouds, storms)
- AI search → “Find dust storm on Mars” or crater patterns

---

## 4. 🌌 User Flow

1. **Splash Screen** → NASA-inspired, tagline: *“Explore the Universe, Pixel by Pixel.”*
2. **Home Screen**
   - Dataset selection: Earth, Mars, Moon, Andromeda
   - Search bar: coordinates or AI text queries
   - Recent discoveries preview
3. **Image Explorer**
   - Zoomable & pannable map tiles
   - Toolbar:
     - 🔍 Search (coordinates or AI query)
     - 🏷️ Add Label (crater, storm, galaxy)
     - 📊 Compare datasets (overlay or side-by-side)
4. **Comparison Mode**
   - Split-screen or slider comparison
   - Toggle bands (infrared, visible, etc.)
5. **Discoveries Page**
   - Heatmaps of annotations
   - AI suggestions for patterns
6. **Stella Chatbot**
   - Space-themed assistant for questions, guidance, and discovery suggestions
7. **Live ISS Tracking**
   - Real-time location, speed, and orbit visualizations

---

## 5. 🚀 Hackathon Demo Focus

To showcase the app in a hackathon:

- Basic explorer → Tiles from NASA GIBS / Mars Trek
- Zoom & Pan → Smooth map-like UX
- Annotations → Save pins to Firebase
- Comparison → Overlay datasets
- AI → Stella chatbot powered by Groq API
- ISS live data → Real-time speed and location

---

## 6. 🎨 UI & UX Design

- **Dark mode base** → Space aesthetic
- **Neon highlights** → Blue/Purple for interactivity
- Floating action buttons → Labeling, comparing
- Minimal bottom nav → Explore | Discoveries | Profile
- Smooth animations → MotionLayout or Compose transitions

---

## 7. 🔐 API Keys

Store sensitive keys in `local.properties` (do not commit to GitHub):

```properties
groq.api.key=YOUR_GROQ_API_KEY
nasa.api.key=YOUR_NASA_API_KEY
Read them in your Android app via BuildConfig.GROQ_API_KEY and BuildConfig.NASA_API_KEY.

8. 📂 Project Structure
AiService.kt → Handles Groq API calls for Stella chatbot

ExplorerActivity.kt → Zoomable NASA tiles & annotations

ComparisonActivity.kt → Overlay datasets

ISSActivity.kt → Real-time ISS location & speed

FirebaseManager.kt → Firestore interactions for labels & annotations

9. ⚡ Future Enhancements
TFLite-based auto-detection of space phenomena

User badges for discoveries

Multi-user collaborative annotation

AI-generated insights & suggestions for unexplored areas

10. 📌 References
NASA GIBS API

Mars Trek / Moon Trek

Groq AI API

ISS API

License
This project is MIT Licensed – see LICENSE file for details.
