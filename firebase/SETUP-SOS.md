# SOS setup (one time)

The app code is ready. The SOS alert needs three things in Firebase before it works.
Do these **before** you publish the next APK.

## 1. Upgrade to the Blaze plan (needed for Cloud Functions)
Firebase console → bottom-left **Upgrade** → choose **Blaze** and add a card.
At this scale the cost should be about zero (push messages are free). Then set a budget alert:
Google Cloud console → Billing → Budgets & alerts → create a budget of, say, ₹500 with email alerts.

## 2. Create the admin login and publish the rules
1. Firebase console → **Authentication** → **Sign-in method** → enable **Email/Password**.
2. **Authentication → Users → Add user**: your email and a strong password. This is your admin login.
3. Open `firebase/firestore.rules` in this repository, replace `ADMIN_EMAIL` with that email
   (several admins: `['a@x.com', 'b@y.com']`), then paste the whole file into
   **Firestore Database → Rules → Publish**.

## 3. Deploy the Cloud Function
Find your Firestore location: Firebase console → Firestore Database → the location shown at the top
(for example `nam5 (United States)` means region `us-central1`; `asia-south1` is Mumbai).

**Option A – from your computer (3 commands, needs Node.js):**
```
npm install -g firebase-tools
firebase login
cd firebase/functions && npm install && cd ..
set FUNCTION_REGION=us-central1        (Windows)   or   export FUNCTION_REGION=us-central1   (Mac/Linux)
firebase deploy --only functions,firestore:rules --project jain-vihar
```

**Option B – from GitHub:** create a service-account key (Firebase console → Project settings →
Service accounts → Generate new private key), add it as the repository secret
`FIREBASE_SERVICE_ACCOUNT`, give that service account the roles *Cloud Functions Admin*,
*Service Account User* and *Cloud Datastore Owner* in Google Cloud → IAM, then run
Actions → **Deploy Firebase (SOS rules and functions)**. Option A is simpler.

## 4. Approve people
Open the admin web page → **SOS** tab → sign in with the admin email → approve people who
asked for SOS access (call them first).

## How it is protected from misuse
- Only approved people can send. Name and phone are attached to every alert.
- 3-second hold + 10-second cancel countdown; the location comes from the phone's GPS.
- Server limits: one SOS per 30 minutes, three per day.
- Three "false alarm" reports from different people pause the sender automatically.
- Admins can suspend anyone and close any alert from the SOS tab.
