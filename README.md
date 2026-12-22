# ScamX 

An Android application that helps users identify scam messages, suspicious URLs, and suspicious phone numbers using a combination of on device machine learning and third party security APIs.

Built as a university project for a master's course.

---

## Features

### Scan Message
- Upload a screenshot and the app will extract the text using **ML Kit OCR**
- Paste or type any suspicious text message to analyse it
- Uses an on device **Naive Bayes classifier** trained on over 11,000 messages
- Highlights the specific words that contributed to a scam verdict
- Automatically checks any URLs found in the message against VirusTotal

### Check URL
- Enter any URL to check it against the **VirusTotal API**
- Shows how many security scanners flagged it and whether it is considered malicious

### Check Phone Number
- Enter a phone number to verify it against the **NumVerify API**
- Detects VoIP numbers, invalid numbers, suspicious toll free numbers and unregistered special service numbers

### Scan History
- All scans are saved locally using **Room** database
- View previous scan results, delete individual scans, or wipe all history
- Recent scans are also shown on the home screen

### Settings
- Toggle **Dark Mode**
- Toggle **Accessible Mode** — increases font sizes and contrast for easier reading

---

## Tech Stack

| Area | Technology |
|---|---|
| Language | Kotlin |
| UI | XML Layouts, ViewBinding, Material Design |
| Local Database | Room (SQLite) |
| Machine Learning | Naive Bayes (scikit-learn, exported to `.npz`) |
| OCR | ML Kit Text Recognition |
| URL Scanning | VirusTotal API v3 |
| Phone Checking | NumVerify / APILayer API |
| Logging | Timber |

---

## Machine Learning Model

The scam classifier is a **Naive Bayes** model trained using Python scikit learn on two datasets:

- **Mendeley SMS Phishing Dataset** — 5,971 labelled smishing/ham/spam messages
- **UCI SMS Spam Collection** — 5,574 labelled spam/ham messages

The trained model is exported as `nb_model.npz` and `vocab.json`, bundled into the Android app assets and loaded at runtime without any internet connection required.

---

## API Keys

The app uses two external APIs. Keys are stored in `local.properties` and injected at build time via `BuildConfig` — they are **not committed to source**.


- VirusTotal free tier: 4 requests/min & 500 requests/day
- NumVerify free tier: 100 requests/month

---

## Project Structure

```
app/src/main/java/org/setu/scamdetector/
├── activities/
│   ├── HomeActivity.kt           # Home screen with recent scans
│   ├── ScanMessageActivity.kt    # Message scanner + OCR
│   ├── CheckUrlActivity.kt       # URL checker
│   ├── CheckPhoneActivity.kt     # Phone number checker
│   ├── ScanHistoryActivity.kt    # Saved scan history
│   └── SettingsActivity.kt       # Dark mode / accessible mode
├── adapters/
│   └── ScanHistoryAdapter.kt     # RecyclerView adapter for scan cards
├── models/
│   ├── NaiveBayesScamModel.kt    # On device classifier
│   ├── VirusTotalChecker.kt      # VirusTotal API integration
│   ├── PhoneChecker.kt           # NumVerify API integration
│   ├── ScanResultModel.kt        # Room entity
│   ├── ScanResultDao.kt          # Room DAO
│   ├── ScanResultDatabase.kt     # Room database singleton
│   ├── ScanResultStore.kt        # Store interface
│   ├── ScanResultRoomStore.kt    # Room implementation
│   ├── ScamAnalysisResult.kt     # Classifier output data class
│   ├── NpzReader.kt              # Reads .npz model file from assets
│   └── NpyParser.kt              # Parses numpy float arrays
└── main/
    └── ScamDetectorApp.kt        # Application class
```

---

## Demo
this demo is recorded in the android studio emulator

https://github.com/user-attachments/assets/4e3f060d-f5eb-46fb-8fa2-41c25ca62db4


## Screenshots
### HomeScreen
<img width="420" height="885" alt="image" src="https://github.com/user-attachments/assets/fcdb9499-62e7-408f-89a6-56a8ae0f408f" />

### Scan Message Screen 
<img width="420" height="885" alt="image" src="https://github.com/user-attachments/assets/6ef5efda-5e0c-4132-9581-7c5e09d523c5" />

### Check URL Screen
<img width="428" height="885" alt="image" src="https://github.com/user-attachments/assets/f5116427-06f2-44ab-9f9c-99b919c16d09" />

### Check Phone number Screen
<img width="428" height="885" alt="image" src="https://github.com/user-attachments/assets/6888821f-e9d8-4fb5-a54d-b13d8e78adf7" />

### Saved Scans Screen
<img width="428" height="885" alt="image" src="https://github.com/user-attachments/assets/2f8d6a8a-a854-46c7-a019-17664a989d5a" />

### Settings screen
<img width="420" height="885" alt="image" src="https://github.com/user-attachments/assets/5590eb16-50da-4f6a-ad60-e734a96b89fb" />

### Light Mode Enabled
<img width="420" height="885" alt="image" src="https://github.com/user-attachments/assets/7a999021-4783-4246-985e-30610a07327b" />

### Accessbilty disabled 
<img width="422" height="885" alt="image" src="https://github.com/user-attachments/assets/2119da16-6ceb-4767-8581-20d35b5842bb" />





---

## How to Build

1. Clone the repository
2. Add your API keys to `local.properties`:
   ```
   VT_API_KEY=your_key
   NUMVERIFY_API_KEY=your_key
   ```
3. Open in Android Studio
4. Run on an emulator for Android 8.0+

---

## Author

Calum — BSc in Computer Science, SETU  
Final Year Project, 2025–2026
