const {
    initializeApp,
    applicationDefault
} = require("firebase-admin/app");

const {
    getFirestore,
    GeoPoint
} = require("firebase-admin/firestore");

initializeApp({
    credential: applicationDefault()
});

const db = getFirestore();


// Helper for quests that require visiting a location.
function locationQuest(
    id, title, description, category,
    placeName, latitude, longitude,
    allowsBuddy = true
) {
    return {
        id,
        title,
        description,
        category,
        requiresLocation: true,
        location: new GeoPoint(latitude, longitude),
        placeName,
        checkInRadiusMeters: 150,
        allowsBuddy,
        featuredWeek: "week1"
    };
}

// Helper for quests that can be done anywhere.
function anywhereQuest(
    id, title, description, category,
    allowsBuddy = false
) {
    return {
        id,
        title,
        description,
        category,
        requiresLocation: false,
        location: null,
        placeName: "",
        checkInRadiusMeters: 100,
        allowsBuddy,
        featuredWeek: "week1"
    };
}

const quests = [

    // =========================================
    // LOCATION QUESTS — UVA GROUNDS
    // =========================================

    locationQuest(
        "anchor_rotunda",
        "Rediscover the Rotunda",
        "Visit the Rotunda and spend five minutes appreciating the architecture without using your phone.",
        "outdoors",
        "UVA Rotunda",
        38.03565, -78.50339
    ),

    locationQuest(
        "anchor_lawn",
        "Take a Break on the Lawn",
        "Find a spot on the Lawn and spend ten minutes enjoying your surroundings.",
        "mindful",
        "UVA Lawn",
        38.03472, -78.50417
    ),

    locationQuest(
        "anchor_newcomb",
        "Meet Someone at Newcomb",
        "Visit Newcomb Hall and have a conversation with a friend or someone new.",
        "social",
        "Newcomb Hall",
        38.03581, -78.50663
    ),

    locationQuest(
        "anchor_clark",
        "Find a New Study Spot",
        "Visit Clark Hall and find a place to read, study, or reflect without distractions.",
        "mindful",
        "Clark Hall",
        38.03306, -78.50778,
        false
    ),

    locationQuest(
        "anchor_fralin",
        "Get Inspired by Art",
        "Visit the Fralin Museum of Art area and find something that inspires you. Explore inside if the museum is open.",
        "creative",
        "Fralin Museum of Art",
        38.03828, -78.50308
    ),

    locationQuest(
        "anchor_finearts",
        "Explore the Fine Arts Library",
        "Head to the Fine Arts Library and discover a book or creative topic you haven't explored before.",
        "creative",
        "Fine Arts Library",
        38.03888, -78.50345,
        false
    ),

    locationQuest(
        "anchor_stadium",
        "Walk to Scott Stadium",
        "Take a walk toward Scott Stadium, enjoy the fresh air, and explore the surrounding public walkways.",
        "outdoors",
        "Scott Stadium",
        38.03092, -78.51349
    ),

    locationQuest(
        "anchor_corner",
        "Explore the Corner",
        "Walk along the Corner and find a business or spot you've never noticed before.",
        "outdoors",
        "The Corner",
        38.03516, -78.49974
    ),

    // =========================================
    // LOCATION QUESTS — CHARLOTTESVILLE
    // =========================================

    locationQuest(
        "anchor_downtown",
        "Explore the Downtown Mall",
        "Take a walk along Charlottesville's pedestrian mall and discover something new.",
        "outdoors",
        "Charlottesville Downtown Mall",
        38.03030, -78.48000
    ),

    locationQuest(
        "anchor_ix",
        "Discover IX Art Park",
        "Visit IX Art Park and spend time exploring its public art and outdoor spaces.",
        "creative",
        "IX Art Park",
        38.02542, -78.48268
    ),

    locationQuest(
        "anchor_mcguffey",
        "Visit McGuffey Art Center",
        "Head to McGuffey Art Center and appreciate the artwork or architecture around you.",
        "creative",
        "McGuffey Art Center",
        38.03228, -78.48215
    ),

    locationQuest(
        "anchor_marketpark",
        "Take a Downtown Park Break",
        "Visit Market Street Park and take five minutes to enjoy your surroundings without scrolling.",
        "mindful",
        "Market Street Park",
        38.03180, -78.48061,
        false
    ),

    // =========================================
    // ANYWHERE QUESTS — SOCIAL
    // =========================================

    anywhereQuest(
        "anchor_compliment",
        "Give a Genuine Compliment",
        "Give someone a thoughtful compliment and brighten their day.",
        "social"
    ),

    anywhereQuest(
        "anchor_newfriend",
        "Talk to Someone New",
        "Introduce yourself to someone new and learn one interesting thing about them.",
        "social",
        true
    ),

    anywhereQuest(
        "anchor_coffee",
        "Coffee With a Friend",
        "Invite a friend to grab coffee or another drink and have a conversation without distractions.",
        "social",
        true
    ),

    anywhereQuest(
        "anchor_reconnect",
        "Reconnect With an Old Friend",
        "Reach out to someone you haven't spoken to in a while and catch up.",
        "social"
    ),

    anywhereQuest(
        "anchor_studybuddy",
        "Find a Study Buddy",
        "Invite someone to study or work alongside you for at least twenty minutes.",
        "social",
        true
    ),

    // =========================================
    // ANYWHERE QUESTS — OUTDOORS
    // =========================================

    anywhereQuest(
        "anchor_walk",
        "Take a 10-Minute Walk",
        "Get outside and walk for ten minutes without checking your phone.",
        "outdoors",
        true
    ),

    anywhereQuest(
        "anchor_sunset",
        "Watch the Sunset",
        "Find a comfortable place to watch the sunset and enjoy the moment.",
        "outdoors",
        true
    ),

    anywhereQuest(
        "anchor_newroute",
        "Try a Different Route",
        "Walk a different route than usual and notice three new things.",
        "outdoors"
    ),

    anywhereQuest(
        "anchor_nature",
        "Notice Five Things in Nature",
        "Find five interesting things in nature, from plants to patterns in the sky.",
        "outdoors"
    ),

    anywhereQuest(
        "anchor_outside",
        "Spend 15 Minutes Outside",
        "Find an outdoor space and spend fifteen minutes enjoying fresh air.",
        "outdoors"
    ),

    // =========================================
    // ANYWHERE QUESTS — MINDFUL
    // =========================================

    anywhereQuest(
        "anchor_reset",
        "Take a Five-Minute Reset",
        "Put your phone down, breathe slowly, and take a short break.",
        "mindful"
    ),

    anywhereQuest(
        "anchor_nophone",
        "Go 10 Minutes Without Your Phone",
        "Set your phone aside and focus fully on your surroundings.",
        "mindful"
    ),

    anywhereQuest(
        "anchor_gratitude",
        "Write Three Things You're Grateful For",
        "Take a moment to write three things that made your day better.",
        "mindful"
    ),

    anywhereQuest(
        "anchor_meal",
        "Have a Phone-Free Meal",
        "Enjoy a meal without checking messages or scrolling social media.",
        "mindful",
        true
    ),

    // =========================================
    // ANYWHERE QUESTS — CREATIVE
    // =========================================

    anywhereQuest(
        "anchor_sketch",
        "Draw Something Around You",
        "Spend ten minutes sketching anything you find interesting.",
        "creative"
    ),

    anywhereQuest(
        "anchor_journal",
        "Write a Short Journal Entry",
        "Spend five minutes writing about your day or your thoughts.",
        "creative"
    ),

    anywhereQuest(
        "anchor_hobby",
        "Try a Creative Hobby",
        "Spend fifteen minutes trying drawing, music, writing, or crafting.",
        "creative",
        true
    ),

    anywhereQuest(
        "anchor_music",
        "Listen to Music Without Scrolling",
        "Choose a few songs and give the music your full attention.",
        "creative"
    )
];

// =========================================
// UPLOAD TO FIRESTORE
// =========================================

async function seedQuests() {
    let added = 0;
    let skipped = 0;

    console.log("Connecting to Firestore...");

    for (const quest of quests) {
        const ref = db.collection("quests").doc(quest.id);

        try {
            // create() will not overwrite existing documents.
            await ref.create(quest);

            console.log("ADDED: " + quest.title);
            added++;
        } catch (error) {
            if (
                error.code === 6 ||
                error.code === "already-exists"
            ) {
                console.log("SKIPPED (already exists): " + quest.title);
                skipped++;
            } else {
                throw error;
            }
        }
    }

    console.log("");
    console.log("================================");
    console.log("ANCHOR SEEDING COMPLETE");
    console.log("================================");
    console.log("Added: " + added);
    console.log("Skipped existing: " + skipped);
    console.log("Total in script: " + quests.length);
    console.log("Location quests: 12");
    console.log("Anywhere quests: 18");
}

seedQuests()
    .then(() => process.exit(0))
    .catch((error) => {
        console.error("Seeding failed:", error);
        process.exit(1);
    });
