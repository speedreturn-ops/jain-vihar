# Jain Vihar – Monk & Tirth Tracker (Android)

A community app for **Vihara Seva** and **Tirth yatra** planning, built with Kotlin + Jetpack Compose,
OpenStreetMap (osmdroid) maps and the "Satvik Spiritual" theme (Saffron `#FF9933`, Cream `#FAF9F6`,
Gold & Earth accents, Manrope font).

## Features (v1.0)

| Area | What it does |
|---|---|
| **Vihar Map** | OpenStreetMap with verified monk locations (saffron pins), pending reports (grey pins) and Tirths (gold pins). Tap a monk to see its walking path, latest place, "heading towards", and **Get directions**. "My location" button. |
| **Maharaj list** | Search by name/samuday/sect, "Nearest to me" sorting, "Verified only" filter. |
| **Monk detail** | Map with verified Vihar path, current location card, Vihar timeline with photos, directions, report button. |
| **Report sighting** | Pick an existing Maharaj Ji / Mata Ji or add a new one (title, samuday, sampraday, thana), GPS pin or tap-to-pin on map, place, next stop, camera/gallery photo, notes. Goes to **Pending**. |
| **Verification** | Admin PIN unlocks the queue: approve/reject sightings and Tirth updates. Approved items become **Verified**. |
| **Tirth directory** | Search by name/city/state, filter by state and facility (Bhojanshala, Dharmshala, Upashray, Medical, Library). Detail page with facility icons, directions, call, and an accommodation request (SMS / share). Contributors can suggest contact/facility updates. |
| **Metrics** | Admin dashboard: accuracy rate, contributors, reports, directions clicks (Seva facilitation), booking requests. |

**Admin PIN (demo): `1008`**. Change `ADMIN_PIN` in `app/src/main/java/com/jainvihar/app/data/Repository.kt`.

## Getting the APK (no Android Studio needed)

1. Create a GitHub repository and upload this whole folder (including the hidden `.github` folder).
2. GitHub automatically runs **Actions → Build APK** (about 5–8 minutes).
3. When it finishes, open the repo's **Releases → latest** and download `JainVihar.apk` on your phone.
4. Tap the file, allow "Install unknown apps" for your browser/files app, and install.

Every new push to `main` builds a fresh APK that installs as an update.

## Important limitations of this first version

- **Data is stored on each phone only.** Reports are not yet shared between users. To make the app truly
  community-wide, the next step is connecting a free backend (e.g. Firebase or Supabase) with real user
  accounts and admin roles. The `Repo` object in `data/Repository.kt` is the single place to change.
- The admin PIN is a placeholder; real moderation needs server-side admin accounts.
- Monk groups shipped with the app are **demo data** (clearly labelled). Remove them from
  Profile → Admin → *Remove demo Maharaj data*.
- Tirth coordinates are approximate and facility lists are starting points for the community to correct.
- Map tiles come from the public OpenStreetMap servers, which are fine for testing. For a large public
  launch, use a tile provider that allows heavy traffic.
- The app is signed with a shared test key (`app/debug.keystore`). Create a private release key before
  publishing on Google Play.

## Project structure

```
app/src/main/java/com/jainvihar/app/
  data/        Models, Repository (storage + verification logic), SeedData
  ui/theme/    Satvik colours & Manrope typography
  ui/components/  OpenStreetMap wrapper, location, shared widgets
  ui/screens/  Map, Maharaj list/detail, Report, Tirth list/detail, Suggest update, Profile, Admin
```

Font: Manrope, SIL Open Font License (see `FONT_LICENSE_OFL.txt`). Map data © OpenStreetMap contributors.
