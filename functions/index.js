
// Firebase Admin gives Cloud Functions access to Firestore.
const { initializeApp } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const {
    getFirestore,
    FieldValue,
    Timestamp
} = require("firebase-admin/firestore");
const { getStorage } = require("firebase-admin/storage");

// Firebase Functions v2 imports.
const { setGlobalOptions } = require("firebase-functions");
const {
    onCall,
    onRequest,
    HttpsError
} = require("firebase-functions/v2/https");
const { defineSecret } = require("firebase-functions/params");

// Stripe SDK.
const Stripe = require("stripe");

// Generates unique IDs for individual checkout sessions.
const { randomUUID } = require("crypto");

// Initialize Firebase Admin.
initializeApp({
    storageBucket: "nestmarket-4e226.firebasestorage.app"
});
// Connect to the local Firestore emulator during local development.
if (process.env.FUNCTIONS_EMULATOR === "true") {
    process.env.FIRESTORE_EMULATOR_HOST = "127.0.0.1:8080";
}

const db = getFirestore();

// Stores each buyer's checkout session and payment progress.
const checkoutSessionsRef = db.collection("checkoutSessions");

// Stripe secret stored in Firebase Secret Manager.
const stripeSecretKey = defineSecret("STRIPE_SECRET_KEY");

// Secret used to verify incoming Stripe webhook signatures.
const stripeWebhookSecret = defineSecret("STRIPE_WEBHOOK_SECRET");
// Limit the number of running function instances.
setGlobalOptions({ maxInstances: 10 });

// Configure the Firebase Cloud Functions region.
const REGION = "northamerica-northeast1";

// Keep a listing reserved for 15 minutes while the buyer checks out.
const RESERVATION_DURATION_MS = 15 * 60 * 1000;

// All payments in NestMarket are processed in Canadian dollars.
const PAYMENT_CURRENCY = "cad";

/**
 * Checks whether a listing currently has an unexpired reservation.
 *
 * Firestore stores reservationExpiresAt as a Timestamp.
 */
function hasActiveReservation(listing) {

    if (!listing || !listing.reservationBuyerId) {
        return false;
    }

    const expiration = listing.reservationExpiresAt;

    if (!expiration || typeof expiration.toMillis !== "function") {
        return false;
    }

    return expiration.toMillis() > Date.now();
}


/**
 * Reserves all requested listings for one checkout session.
 *
 * Captures listing details inside the transaction so the
 * checkout uses a consistent snapshot of each listing.
 */
async function reserveListings(buyerId, checkoutId, listingIds, checkoutRef) {

    const expiresAt = Timestamp.fromMillis(
        Date.now() + RESERVATION_DURATION_MS
    );

    let reservedListings = [];
    let reservedAmount = 0;

    await db.runTransaction(async (transaction) => {

        const listingRefs = listingIds.map((listingId) =>
            db.collection("listings").doc(listingId)
        );

        // Read all listings before writing any reservations.
        const snapshots = await Promise.all(
            listingRefs.map((ref) => transaction.get(ref))
        );

        const listingSnapshots = [];

        for (let i = 0; i < snapshots.length; i++) {

            const snapshot = snapshots[i];

            if (!snapshot.exists) {
                throw new HttpsError(
                    "not-found",
                    "A listing in your cart no longer exists."
                );
            }

            const listing = snapshot.data();

            if (listing.status !== "Active") {
                throw new HttpsError(
                    "failed-precondition",
                    "A listing is no longer available."
                );
            }

            // Any existing checkout reservation remains protected,
// even after its expiration time, until backend cleanup
// confirms that its payment is no longer processing.
            const reservedByAnotherCheckout =
                Boolean(listing.reservationCheckoutId) &&
                listing.reservationCheckoutId !== checkoutId;

            if (reservedByAnotherCheckout) {
                throw new HttpsError(
                    "failed-precondition",
                    "A listing is currently reserved by another checkout."
                );
            }

            // Capture the information used to create the eventual order.
            listingSnapshots.push({
                listingId: snapshot.id,
                sellerId: listing.sellerId,
                title: listing.title || "",
                price: listing.price,
                amountCents: convertPriceToCents(listing.price),
                pickupArea: listing.pickupArea || ""
            });
        }

        // Calculate the total using the validated listing snapshots.
        const totalAmount = listingSnapshots.reduce(
            (total, listing) => total + listing.amountCents,
            0
        );

// Reject invalid checkout amounts before writing anything.
        if (totalAmount <= 0) {
            throw new HttpsError(
                "failed-precondition",
                "The checkout amount is invalid."
            );
        }

        // Keep the validated amount for the checkout response.
        reservedAmount = totalAmount;

// Reserve all listings after every listing passes validation.
        for (const ref of listingRefs) {

            transaction.update(ref, {
                reservationBuyerId: buyerId,
                reservationCheckoutId: checkoutId,
                reservationExpiresAt: expiresAt
            });
        }

// Create the checkout session in the same transaction.
// This ensures reservations cannot exist without a checkout record.
        transaction.create(checkoutRef, {
            checkoutId: checkoutId,
            buyerId: buyerId,
            listingIds: listingIds,
            listings: listingSnapshots,
            amount: totalAmount,
            currency: PAYMENT_CURRENCY,
            status: "CreatingPayment",
            paymentIntentId: null,
            reservationExpiresAt: expiresAt,
            createdAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp()
        });

        reservedListings = listingSnapshots;
    });

    return {
        expiresAt: expiresAt,
        listings: reservedListings,
        amount: reservedAmount
    };
}




/**
 * Releases listings reserved by a specific checkout.
 *
 * The checkout ID check prevents one checkout from
 * accidentally releasing another checkout's reservations.
 */
async function releaseReservations(checkoutId, listingIds) {

    await db.runTransaction(async (transaction) => {

        const listingRefs = listingIds.map((listingId) =>
            db.collection("listings").doc(listingId)
        );

        const snapshots = await Promise.all(
            listingRefs.map((ref) => transaction.get(ref))
        );

        for (let i = 0; i < snapshots.length; i++) {

            const snapshot = snapshots[i];

            if (!snapshot.exists) {
                continue;
            }

            const listing = snapshot.data();

            // Only release reservations owned by this checkout.
            if (listing.reservationCheckoutId === checkoutId) {

                transaction.update(listingRefs[i], {
                    reservationBuyerId: FieldValue.delete(),
                    reservationCheckoutId: FieldValue.delete(),
                    reservationExpiresAt: FieldValue.delete()
                });
            }
        }
    });
}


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

/**
 * Creates a checkout session, reserves every listing,
 * and creates one Stripe PaymentIntent for the cart.
 *
 * The checkout session stores an immutable snapshot of
 * the listing information used for the eventual orders.
 */

exports.createPaymentIntent = onCall(
    {
        region: REGION,
        secrets: [stripeSecretKey],
    },
    async (request) => {

        // Require an authenticated buyer.
        if (!request.auth) {
            throw new HttpsError(
                "unauthenticated",
                "You must be logged in to checkout."
            );
        }

        const buyerId = request.auth.uid;
        const checkoutId = request.data?.checkoutId;

        // Validate the checkout ID supplied by Android.
        if (
            typeof checkoutId !== "string" ||
            !/^[0-9a-f-]{36}$/i.test(checkoutId)
        ) {
            throw new HttpsError(
                "invalid-argument",
                "A valid checkout ID is required."
            );
        }

        const checkoutRef = checkoutSessionsRef.doc(checkoutId);

        try {

            // Initialize Stripe using the protected secret.
            const stripe = new Stripe(stripeSecretKey.value());

            // Check whether this checkout already exists.
            const existingSnapshot = await checkoutRef.get();

            let listingIds = [];
            let totalAmount = 0;

            if (existingSnapshot.exists) {

                const checkout = existingSnapshot.data();

                // Prevent another user from accessing this checkout.
                if (checkout.buyerId !== buyerId) {
                    throw new HttpsError(
                        "permission-denied",
                        "This checkout does not belong to you."
                    );
                }

                // Never create another payment for a completed checkout.
                if (checkout.status === "Completed") {
                    throw new HttpsError(
                        "failed-precondition",
                        "This checkout has already been completed."
                    );
                }

                listingIds = checkout.listingIds || [];
                totalAmount = checkout.amount;

                // If Stripe's PaymentIntent ID was saved, retrieve it.
                if (checkout.paymentIntentId) {

                    const paymentIntent =
                        await stripe.paymentIntents.retrieve(
                            checkout.paymentIntentId
                        );

                    // Do not restart payments that have already succeeded
                    // or are still processing.
                    if (
                        paymentIntent.status === "succeeded" ||
                        paymentIntent.status === "processing"
                    ) {
                        throw new HttpsError(
                            "failed-precondition",
                            "This payment is already processing or completed."
                        );
                    }

                    if (
                        paymentIntent.status === "canceled" ||
                        !paymentIntent.client_secret
                    ) {
                        throw new HttpsError(
                            "failed-precondition",
                            "This payment cannot be resumed."
                        );
                    }

                    // Return the existing PaymentIntent to Android.
                    return {
                        clientSecret: paymentIntent.client_secret,
                        paymentIntentId: paymentIntent.id,
                        checkoutId: checkoutId,
                        amount: totalAmount,
                        currency: checkout.currency
                    };
                }

                // If the original Stripe response was lost, retry with
                // the same idempotency key within Stripe's retention window.
                const createdAt = checkout.createdAt;

                if (
                    !createdAt ||
                    typeof createdAt.toMillis !== "function" ||
                    Date.now() - createdAt.toMillis() >=
                    23 * 60 * 60 * 1000
                ) {
                    throw new HttpsError(
                        "failed-precondition",
                        "This checkout needs manual payment reconciliation."
                    );
                }

                // Do not reserve listings again. Use the saved snapshot.
                if (
                    !Array.isArray(listingIds) ||
                    listingIds.length === 0 ||
                    !Number.isInteger(totalAmount) ||
                    totalAmount <= 0
                ) {
                    throw new HttpsError(
                        "failed-precondition",
                        "The saved checkout information is invalid."
                    );
                }

            } else {

                // This is a new checkout.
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

                // Validate cart document IDs.
                for (const cartItem of cartSnapshot.docs) {

                    const listingId = cartItem.get("listingId");

                    if (!listingId || listingId !== cartItem.id) {
                        throw new HttpsError(
                            "invalid-argument",
                            "Your cart contains an invalid item."
                        );
                    }

                    listingIds.push(listingId);
                }

                // Reserve listings and create the checkout session atomically.
                const reservation = await reserveListings(
                    buyerId,
                    checkoutId,
                    listingIds,
                    checkoutRef
                );

                totalAmount = reservation.amount;
            }

            if (totalAmount <= 0) {
                throw new HttpsError(
                    "failed-precondition",
                    "The checkout amount is invalid."
                );
            }

            // Create or recover the PaymentIntent using the same
            // idempotency key for this checkout.
            const paymentIntent = await stripe.paymentIntents.create(
                {
                    amount: totalAmount,
                    currency: PAYMENT_CURRENCY,

                    // Keep Stripe's automatic payment methods enabled.
                    automatic_payment_methods: {
                        enabled: true
                    },

                    metadata: {
                        buyerId: buyerId,
                        checkoutId: checkoutId,
                        listingIds: listingIds.join(",")
                    }
                },
                {
                    idempotencyKey: checkoutId
                }
            );

            // Save the PaymentIntent reference without overwriting
// a checkout that a Stripe webhook has already completed.
            await db.runTransaction(async (transaction) => {

                const checkoutSnapshot = await transaction.get(checkoutRef);

                if (!checkoutSnapshot.exists) {
                    throw new Error("Checkout session not found.");
                }

                const currentStatus = checkoutSnapshot.get("status");

                // A webhook may have completed the checkout already.
                if (currentStatus === "Completed") {
                    return;
                }

                // Save the PaymentIntent ID while preserving any newer
                // payment status received from Stripe.
                const updates = {
                    paymentIntentId: paymentIntent.id,
                    updatedAt: FieldValue.serverTimestamp()
                };

                if (
                    currentStatus === "CreatingPayment" ||
                    currentStatus === "NeedsReconciliation"
                ) {
                    updates.status = "AwaitingPayment";
                }

                transaction.update(checkoutRef, updates);
            });

            // Preserve the response fields expected by Android.
            return {
                clientSecret: paymentIntent.client_secret,
                paymentIntentId: paymentIntent.id,
                checkoutId: checkoutId,
                amount: totalAmount,
                currency: PAYMENT_CURRENCY
            };

        } catch (error) {

            console.error("Checkout creation failed:", error);

            // Only mark sessions that may have an uncertain creation
            // outcome. Do not overwrite an existing payment state.
            try {
                const checkoutSnapshot = await checkoutRef.get();

                if (checkoutSnapshot.exists) {

                    const currentStatus =
                        checkoutSnapshot.get("status");

                    if (
                        currentStatus === "CreatingPayment" ||
                        currentStatus === "NeedsReconciliation"
                    ) {
                        await checkoutRef.update({
                            status: "NeedsReconciliation",
                            updatedAt: FieldValue.serverTimestamp()
                        });
                    }
                }

            } catch (sessionError) {
                console.error(
                    "Could not update checkout session:",
                    sessionError
                );
            }

            // Preserve Firebase errors.
            if (error instanceof HttpsError) {
                throw error;
            }

            throw new HttpsError(
                "internal",
                "Unable to initialize your payment. Please try again."
            );
        }
    }
);


/**
 * Finalizes a successfully paid checkout.
 * Shared by Android confirmation and Stripe webhooks.
 * All order and listing changes happen in one Firestore transaction.
 */
async function finalizeCheckout(paymentIntent) {

    // Verify that Stripe reports a successful payment.
    if (paymentIntent.status !== "succeeded") {
        throw new Error("Payment has not succeeded.");
    }

    const buyerId = paymentIntent.metadata.buyerId;
    const checkoutId = paymentIntent.metadata.checkoutId;
    const paymentIntentId = paymentIntent.id;

    if (!buyerId || !checkoutId) {
        throw new Error("Payment metadata is incomplete.");
    }

    const checkoutRef = checkoutSessionsRef.doc(checkoutId);

    return await db.runTransaction(async (transaction) => {

        // Read the checkout session first.
        const checkoutSnapshot = await transaction.get(checkoutRef);

        if (!checkoutSnapshot.exists) {
            throw new Error("Checkout session not found.");
        }

        const checkout = checkoutSnapshot.data();

        // Verify checkout ownership and payment reference.
        if (
            checkout.buyerId !== buyerId ||
            checkout.checkoutId !== checkoutId ||
            (
                checkout.paymentIntentId &&
                checkout.paymentIntentId !== paymentIntentId
            )
        ) {
            throw new Error("Checkout and payment references do not match.");
        }

        // Verify the actual amount and currency.
        if (
            paymentIntent.amount !== checkout.amount ||
            paymentIntent.amount_received !== checkout.amount ||
            paymentIntent.currency !== checkout.currency ||
            checkout.currency !== PAYMENT_CURRENCY
        ) {
            throw new Error("Payment amount or currency does not match.");
        }

        // Make webhook retries and Android retries idempotent.
        if (checkout.status === "Completed") {
            return {
                success: true,
                orderCount: checkout.listingIds.length,
                alreadyCompleted: true
            };
        }

        const listingIds = checkout.listingIds || [];
        const listingData = checkout.listings || [];

        if (
            listingIds.length === 0 ||
            listingIds.length !== listingData.length
        ) {
            throw new Error("Checkout listing information is invalid.");
        }

        const listingRefs = listingIds.map((id) =>
            db.collection("listings").doc(id)
        );

        const orderRefs = listingIds.map((id) =>
            db.collection("orders").doc(checkoutId + "_" + id)
        );

        const cartRefs = listingIds.map((id) =>
            db.collection("users")
                .doc(buyerId)
                .collection("cart")
                .doc(id)
        );

        // Read all documents before writing.
        const allRefs = [
            ...listingRefs,
            ...orderRefs,
            ...cartRefs
        ];

        const snapshots = await Promise.all(
            allRefs.map((ref) => transaction.get(ref))
        );

        const listingSnapshots = snapshots.slice(
            0,
            listingIds.length
        );

        const orderSnapshots = snapshots.slice(
            listingIds.length,
            listingIds.length * 2
        );

        // Validate every listing before creating any orders.
        for (let i = 0; i < listingIds.length; i++) {

            const listingSnapshot = listingSnapshots[i];
            const listing = listingData[i];

            if (!listingSnapshot.exists) {
                throw new Error("A purchased listing no longer exists.");
            }

            const currentListing = listingSnapshot.data();

            if (
                currentListing.status !== "Active" ||
                currentListing.reservationCheckoutId !== checkoutId ||
                currentListing.reservationBuyerId !== buyerId ||
                currentListing.sellerId !== listing.sellerId
            ) {
                throw new Error(
                    "A purchased listing is not reserved for this checkout."
                );
            }

            if (orderSnapshots[i].exists) {
                throw new Error(
                    "An unexpected order already exists for this checkout."
                );
            }
        }

        // Create orders and update listings atomically.
        for (let i = 0; i < listingIds.length; i++) {

            const listing = listingData[i];

            transaction.create(orderRefs[i], {
                buyerId: buyerId,
                sellerId: listing.sellerId,
                listingId: listing.listingId,
                listingTitle: listing.title,
                price: listing.price,
                status: "Pending",
                paymentStatus: "Paid",
                pickupArea: listing.pickupArea,
                paymentIntentId: paymentIntentId,
                checkoutId: checkoutId,
                createdAt: FieldValue.serverTimestamp()
            });

            transaction.update(listingRefs[i], {
                status: "Pending",
                reservationBuyerId: FieldValue.delete(),
                reservationCheckoutId: FieldValue.delete(),
                reservationExpiresAt: FieldValue.delete()
            });

            transaction.delete(cartRefs[i]);
        }

        // Mark the checkout completed.
        transaction.update(checkoutRef, {
            status: "Completed",
            paymentIntentId: paymentIntentId,
            paidAt: FieldValue.serverTimestamp(),
            updatedAt: FieldValue.serverTimestamp()
        });

        return {
            success: true,
            orderCount: listingIds.length,
            alreadyCompleted: false
        };
    });
}



/**
 * Confirms a completed Stripe payment and creates one Firestore order
 * for each listing purchased from the buyer's cart.
 *
 * The server verifies the PaymentIntent directly with Stripe.
 * Android cannot create paid orders simply by reporting success.
 */


async function deleteDocs(docs) {
    for (let index = 0; index < docs.length; index += 400) {
        const batch = db.batch();
        docs.slice(index, index + 400).forEach((document) => {
            batch.delete(document.ref);
        });
        await batch.commit();
    }
}

async function deleteQuery(query) {
    const snapshot = await query.get();
    await deleteDocs(snapshot.docs);
    return snapshot.docs;
}

async function deleteStoragePrefix(prefix) {
    try {
        await getStorage().bucket().deleteFiles({ prefix: prefix });
    } catch (error) {
        console.error("Storage cleanup failed for", prefix, error);
    }
}

/**
 * Permanently deletes the signed-in user's account and related records.
 * Uses the Admin SDK so orders and other protected documents can be removed.
 */
exports.deleteAccount = onCall(
    {
        region: REGION,
        timeoutSeconds: 120
    },
    async (request) => {
        if (!request.auth) {
            throw new HttpsError(
                "unauthenticated",
                "You must be logged in to delete your account."
            );
        }

        const userId = request.auth.uid;
        const userRef = db.collection("users").doc(userId);

        try {
            await deleteQuery(userRef.collection("cart"));
            await deleteQuery(userRef.collection("favorites"));

            const listingDocs = await deleteQuery(
                db.collection("listings").where("sellerId", "==", userId)
            );
            const listingIds = listingDocs.map((document) => document.id);

            if (listingIds.length > 0) {
                const listingIdSet = new Set(listingIds);
                const cartSnapshot = await db.collectionGroup("cart").get();
                await deleteDocs(
                    cartSnapshot.docs.filter((document) => listingIdSet.has(document.id))
                );
                const favoriteSnapshot = await db.collectionGroup("favorites").get();
                await deleteDocs(
                    favoriteSnapshot.docs.filter((document) => listingIdSet.has(document.id))
                );

                for (const listingId of listingIds) {
                    await deleteQuery(
                        checkoutSessionsRef.where("listingIds", "array-contains", listingId)
                    );
                }
            }

            await deleteQuery(db.collection("orders").where("buyerId", "==", userId));
            await deleteQuery(db.collection("orders").where("sellerId", "==", userId));
            await deleteQuery(checkoutSessionsRef.where("buyerId", "==", userId));

            const reservedListings = await db
                .collection("listings")
                .where("reservationBuyerId", "==", userId)
                .get();
            for (let index = 0; index < reservedListings.docs.length; index += 400) {
                const batch = db.batch();
                reservedListings.docs.slice(index, index + 400).forEach((document) => {
                    batch.update(document.ref, {
                        reservationBuyerId: FieldValue.delete(),
                        reservationExpiresAt: FieldValue.delete(),
                        reservationCheckoutId: FieldValue.delete()
                    });
                });
                await batch.commit();
            }

            await deleteStoragePrefix("listings/" + userId + "/");
            await deleteStoragePrefix("profiles/" + userId + "/");
            await userRef.delete();
            await getAuth().deleteUser(userId);

            return { deleted: true };
        } catch (error) {
            console.error("Account deletion failed:", error);
            throw new HttpsError(
                "internal",
                "Could not delete this account."
            );
        }
    }
);

exports.confirmPayment = onCall(
    {
        region: REGION,
        secrets: [stripeSecretKey],
    },
    async (request) => {

        // Require an authenticated buyer.
        if (!request.auth) {
            throw new HttpsError(
                "unauthenticated",
                "You must be logged in."
            );
        }

        const paymentIntentId = request.data?.paymentIntentId;

        if (
            typeof paymentIntentId !== "string" ||
            !paymentIntentId.startsWith("pi_")
        ) {
            throw new HttpsError(
                "invalid-argument",
                "A valid payment reference is required."
            );
        }

        try {
            const stripe = new Stripe(stripeSecretKey.value());

            // Retrieve the payment directly from Stripe.
            const paymentIntent =
                await stripe.paymentIntents.retrieve(paymentIntentId);

            // Confirm that the payment belongs to the logged-in buyer.
            if (paymentIntent.metadata.buyerId !== request.auth.uid) {
                throw new HttpsError(
                    "permission-denied",
                    "This payment does not belong to your account."
                );
            }

            const result = await finalizeCheckout(paymentIntent);

            return {
                success: true,
                message: "Payment confirmed and orders created.",
                orderCount: result.orderCount
            };

        } catch (error) {

            if (error instanceof HttpsError) {
                throw error;
            }

            console.error("Payment confirmation failed:", error);

            throw new HttpsError(
                "internal",
                "Unable to confirm your order. Please contact support."
            );
        }
    }
);


// Receives payment updates directly from Stripe.
exports.stripeWebhook = onRequest(
    {
        region: REGION,
        secrets: [stripeSecretKey, stripeWebhookSecret],
    },
    async (request, response) => {

        // Only accept Stripe webhook POST requests.
        if (request.method !== "POST") {
            response.status(405).send("Method not allowed.");
            return;
        }

        const stripe = new Stripe(stripeSecretKey.value());
        const signature = request.headers["stripe-signature"];

        let event;

        // Verify that the webhook genuinely came from Stripe.
        try {
            event = stripe.webhooks.constructEvent(
                request.rawBody,
                signature,
                stripeWebhookSecret.value()
            );
        } catch (error) {
            console.error("Invalid Stripe webhook signature:", error.message);
            response.status(400).send("Invalid webhook signature.");
            return;
        }

        try {

            const paymentIntent = event.data.object;

            switch (event.type) {

                case "payment_intent.succeeded":

                    // Use the same finalization helper as Android.
                    await finalizeCheckout(paymentIntent);
                    break;

                case "payment_intent.processing": {

                    // Record delayed payment processing without overwriting
                    // a checkout that has already reached a final state.
                    const checkoutId = paymentIntent.metadata.checkoutId;

                    if (checkoutId) {
                        const checkoutRef = checkoutSessionsRef.doc(checkoutId);

                        await db.runTransaction(async (transaction) => {

                            const checkoutSnapshot = await transaction.get(checkoutRef);

                            if (!checkoutSnapshot.exists) {
                                return;
                            }

                            const currentStatus = checkoutSnapshot.get("status");

                            // Never overwrite a completed or failed checkout.
                            if (
                                currentStatus === "Completed" ||
                                currentStatus === "PaymentFailed" ||
                                currentStatus === "Canceled"
                            ) {
                                return;
                            }

                            transaction.update(checkoutRef, {
                                status: "Processing",
                                updatedAt: FieldValue.serverTimestamp()
                            });
                        });
                    }

                    break;
                }
                case "payment_intent.payment_failed":
                case "payment_intent.canceled": {

                    // Record payment failures and cancellations safely.
                    const checkoutId = paymentIntent.metadata.checkoutId;

                    if (checkoutId) {
                        const checkoutRef = checkoutSessionsRef.doc(checkoutId);

                        await db.runTransaction(async (transaction) => {

                            const checkoutSnapshot = await transaction.get(checkoutRef);

                            if (!checkoutSnapshot.exists) {
                                return;
                            }

                            const currentStatus = checkoutSnapshot.get("status");

                            // Never overwrite a completed checkout.
                            if (currentStatus === "Completed") {
                                return;
                            }

                            transaction.update(checkoutRef, {
                                status: event.type === "payment_intent.canceled"
                                    ? "Canceled"
                                    : "PaymentFailed",
                                updatedAt: FieldValue.serverTimestamp()
                            });
                        });
                    }

                    break;
                }

                default:
                    // Ignore webhook events that this function does not use.
                    break;
            }

            // Acknowledge successful processing to Stripe.
            response.status(200).json({ received: true });

        } catch (error) {

            console.error("Stripe webhook processing failed:", error);

            // Stripe can retry events when it receives a server error.
            response.status(500).send("Webhook processing failed.");
        }
    }
);
