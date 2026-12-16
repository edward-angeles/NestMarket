
// Firebase Admin gives Cloud Functions access to Firestore.
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");

// Firebase Functions v2 imports.
const { setGlobalOptions } = require("firebase-functions");
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

// Stripe SDK.
const Stripe = require("stripe");

// Initialize Firebase Admin.
initializeApp();
// Connect to the local Firestore emulator during local development.
if (process.env.FUNCTIONS_EMULATOR === "true") {
    process.env.FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080";
}

const db = getFirestore();

// Stripe secret stored in Firebase Secret Manager.
const stripeSecretKey = defineSecret("STRIPE_SECRET_KEY");

// Limit the number of running function instances.
setGlobalOptions({ maxInstances: 10 });

// Configure the Firebase Cloud Functions region.
const REGION = "northamerica-northeast1";

/**
 * Converts a listing price into cents.
 * Accepts values such as "25", "25.50", "$25.50".
 */
function convertPriceToCents(price) {
    if (typeof price !== "string") {
        throw new HttpsError(
            "invalid-argument",
            "A listing has an invalid price."
        );
    }

    const normalizedPrice = price.trim().replace(/^\$/, "");

    if (!/^\d+(\.\d{1,2})?$/.test(normalizedPrice)) {
        throw new HttpsError(
            "invalid-argument",
            "A listing has an invalid price format."
        );
    }

    const amount = Number(normalizedPrice);

    if (!Number.isFinite(amount) || amount <= 0) {
        throw new HttpsError(
            "invalid-argument",
            "A listing price must be greater than zero."
        );
    }

    return Math.round(amount * 100);
}

/**
 * Creates a Stripe PaymentIntent for the buyer's entire cart.
 */
exports.createPaymentIntent = onCall(
    {
        region: REGION,
        secrets: [stripeSecretKey],
    },
    async (request) => {

        // Make sure the buyer is authenticated.
        if (!request.auth) {
            throw new HttpsError(
                "unauthenticated",
                "You must be logged in to checkout."
            );
        }

        const buyerId = request.auth.uid;

        try {
            // Initialize Stripe using the protected secret.
            const stripe = new Stripe(stripeSecretKey.value());

            // Retrieve the buyer's cart.
            const cartSnapshot = await db
                .collection("users")
                .doc(buyerId)
                .collection("cart")
                .get();

            if (cartSnapshot.empty) {
                throw new HttpsError(
                    "failed-precondition",
                    "Your cart is empty."
                );
            }

            let totalAmount = 0;
            const listingIds = [];

            // Retrieve and validate every listing.
            for (const cartItem of cartSnapshot.docs) {

                const listingId = cartItem.get("listingId");

                if (!listingId || listingId !== cartItem.id) {
                    throw new HttpsError(
                        "invalid-argument",
                        "Your cart contains an invalid item."
                    );
                }

                const listingSnapshot = await db
                    .collection("listings")
                    .doc(listingId)
                    .get();

                if (!listingSnapshot.exists) {
                    throw new HttpsError(
                        "not-found",
                        "A listing in your cart no longer exists."
                    );
                }

                const listing = listingSnapshot.data();

                if (listing.status !== "Active") {
                    throw new HttpsError(
                        "failed-precondition",
                        "A listing in your cart is no longer available."
                    );
                }

                totalAmount += convertPriceToCents(listing.price);
                listingIds.push(listingId);
            }

            // Create one PaymentIntent for the entire cart.
            const paymentIntent = await stripe.paymentIntents.create({
                amount: totalAmount,
                currency: "cad",
                automatic_payment_methods: {
                    enabled: true,
                },
                metadata: {
                    buyerId: buyerId,
                    listingIds: listingIds.join(","),
                },
            });

            // Return only the client secret needed by Android.
            return {
                clientSecret: paymentIntent.client_secret,
                paymentIntentId: paymentIntent.id,
                amount: totalAmount,
                currency: "cad",
            };

        } catch (error) {

            // Preserve Firebase errors with their original codes.
            if (error instanceof HttpsError) {
                throw error;
            }

            console.error("PaymentIntent creation failed:", error);

            throw new HttpsError(
                "internal",
                "Unable to initialize your payment. Please try again."
            );
        }
    }
);
