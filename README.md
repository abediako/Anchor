# Anchor

Anchor is a native Android application designed to help college students spend less time mindlessly scrolling and more time engaging with the world around them. The app encourages users to complete real-world activities through daily quests, personalized goals, location-based exploration, and social connections. Instead of simply telling users to reduce their screen time, Anchor provides meaningful alternatives and approaches this problem by encouraging users to replace passive screen time with intentional activities.

Users can explore challenges across four categories:

- **Social:** Connect with friends, meet new people, and build relationships.
- **Outdoors:** Explore new places, go on walks, and spend time outside.
- **Mindful:** Take breaks, reflect, and practice being present.
- **Creative:** Try new hobbies, explore art, and express creativity.

Anchor combines a shared quest catalog with location-based discovery, individual goal tracking, and buddy features to make these activities more accessible and engaging.

## Features

### 1. Firebase Authentication - Google Sign-In

Users can create accounts and sign in using email and password or Google Sign-In. Each account has its own profile, goals, quest progress, and settings.

### 2. Daily and Featured Quests

The Home screen presents a daily quest that users can swap for another activity. Anchor also features four highlighted quests that rotate automatically each week, encouraging users to discover new experiences. Quests can be completed anywhere or require the user to visit a specific location.

### 3. Goals and Progress Tracking

Users can create personalized goals, choose categories, and set completion targets. Quests can be linked to goals, allowing users to connect individual activities with broader personal objectives. Goal data and progress are stored in Cloud Firestore.

### 4. Location-Based Quests - Meaningful GPS integration

Anchor integrates Google Maps and Android location services to support location-based activities.

Users can:

- View quests on an interactive map.
- Select quest markers to view details.
- Open location quests directly from the Home screen.
- Check in using their device's GPS.
- Complete location-based challenges after a successful check-in.

Location verification uses a specified radius around the quest's coordinates.

### 5. Geoapify Nearby Quest Discovery - Meaningful GPS integration, External API integration (Geoapify)

Anchor uses the **Geoapify Places API** to discover real nearby locations that are transformed into activity-based quests. This allows the app to generate location-specific experiences beyond its predefined Firestore quest catalog.

### 6. Buddy Invitations and Messaging - In-app user messaging

Users can find other students interested in completing the same quest. Buddy functionality includes:

- Public mini-profiles
- Discovering interested users
- Sending buddy invitations
- Accepting or declining invitations
- One-on-one messaging after an invitation is accepted

### 7. Screen-Time Awareness

Anchor includes screen-time-related functionality designed to help users reflect on their mobile app usage. Users can select applications they want to monitor and access usage information through the app.

### 8. Settings and Personalization - Persistent settings using DataStore

Anchor supports personalized settings persisted locally using Android DataStore. The app includes settings related to location-based functionality and the user's experience. The interface supports light and dark themes.


## Firestore Data Model

Anchor uses Cloud Firestore to persist both personal and shared data.

Important collections include:

- `users/{uid}` — User-specific profile information
- `users/{uid}/goals` — Personal goals
- `users/{uid}/questProgress` — Quest completion and check-in progress
- `users/{uid}/questGoalLinks` — Relationships between quests and goals
- `quests` — Shared quest catalog
- `quests/{questId}/buddyInterest` — Users interested in completing a quest with a buddy
- `buddySessions` — Buddy invitations and accepted sessions
- `publicProfiles` — Information users choose to share for buddy discovery
- `usernames` — Username lookup records

Chat data is stored in Firestore and associated with buddy conversations.

Firebase Authentication provides user identities, while Firestore security rules control access to stored data.
