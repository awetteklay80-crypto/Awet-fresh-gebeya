const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_store_1";
const CUSTOMER_UID = "customer_2";
const OTHER_UID = "stranger_3";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastTs = (msAgo = 5000) => new Date(Date.now() - msAgo);

function validProfile(uid, ts = pastTs()) {
  return {
    userId: uid,
    storeName: "FreshMart Supermarket",
    currencyCode: "ETB",
    currencySymbol: "Br",
    taxRatePercent: 15.0,
    defaultLowStock: 10,
    managerName: "Abebe",
    pinEnabled: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validProduct(overrides = {}, ts = pastTs()) {
  return {
    name: "Whole Milk 1L",
    sku: "MILK-001",
    category: "DAIRY",
    unit: "bottle",
    costPrice: 80.0,
    sellPrice: 120.0,
    stockQty: 40,
    reorderLevel: 10,
    supplierName: "Shola Dairy",
    productType: "Fresh Beverage",
    brand: "Shola",
    origin: "Ethiopia",
    description: "Pasteurized whole milk.",
    specifications: "Volume: 1L\nFat: 3.5%",
    wholesalePrice: 105.0,
    minOrderQty: 12,
    imageUrl: "",
    published: true,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validCatalogItem(ownerId = ADMIN_UID, overrides = {}, ts = pastTs()) {
  return {
    ownerId,
    storeName: "FreshMart Supermarket",
    currencySymbol: "Br",
    name: "Teff Flour 5kg",
    sku: "TEFF-05",
    productType: "Whole Grain",
    category: "PANTRY",
    brand: "Magna",
    origin: "Ada'a, Ethiopia",
    unit: "bag",
    sellPrice: 850.0,
    wholesalePrice: 790.0,
    minOrderQty: 5,
    stockQty: 0,
    available: false, // Unavailable product still displayed with full specs!
    imageUrl: "",
    description: "Premium white magna teff flour.",
    specifications: "Weight: 5kg\nGrade: White Magna",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validCustomer(uid = CUSTOMER_UID, ts = pastTs()) {
  return {
    userId: uid,
    username: "selam_shop",
    fullName: "Selam Tesfaye",
    phone: "+251911223344",
    faydaLast4: "4821",
    city: "Addis Ababa",
    subCity: "Bole",
    woreda: "03",
    houseNo: "B-412",
    landmark: "Near Edna Mall",
    preferredLanguage: "am",
    twoFactorEnabled: true,
    welcomeDiscountUsed: false,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validOrder(customerId = CUSTOMER_UID, storeOwnerId = ADMIN_UID, overrides = {}, ts = pastTs()) {
  return {
    orderNumber: "WEB-261226-1001",
    customerId,
    customerName: "Selam Tesfaye",
    customerPhone: "+251911223344",
    storeOwnerId,
    itemsSummary: "Teff Flour 5kg x2",
    totalUnits: 2,
    subtotal: 1700.0,
    discountPercent: 35.0,
    discountAmount: 595.0,
    deliveryFee: 80.0,
    totalAmount: 1185.0,
    currencySymbol: "Br",
    paymentMethod: "TELEBIRR",
    paymentStatus: "PENDING",
    paymentReference: "BL91Z123",
    deliveryAddress: "Addis Ababa, Bole, Woreda 03, House B-412",
    deliveryLandmark: "Near Edna Mall",
    status: "PLACED",
    notes: "Call before arrival",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write catalog, customers, or orders", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("catalog").get());
  await assertFails(db.doc(`customers/${CUSTOMER_UID}`).get());
  await assertFails(db.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
});

test("Catalog: Admin publishes unavailable product with full specs; customers read only; non-owner blocked from editing", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();

  await assertSucceeds(adminDb.doc("catalog/prod_teff").set(validCatalogItem(ADMIN_UID)));
  // Customer can browse catalog including unavailable items
  await assertSucceeds(custDb.collection("catalog").get());
  await assertSucceeds(custDb.doc("catalog/prod_teff").get());

  // Customer CANNOT modify or delete admin catalog product
  await assertFails(custDb.doc("catalog/prod_teff").update({ sellPrice: 1.0, updatedAt: pastTs(100) }));
  await assertFails(custDb.doc("catalog/prod_teff").delete());
  // Customer CANNOT publish claiming to be admin
  await assertFails(custDb.doc("catalog/prod_spoof").set(validCatalogItem(ADMIN_UID)));
  // CostPrice leak rejected in public catalog
  await assertFails(adminDb.doc("catalog/prod_leak").set({ ...validCatalogItem(ADMIN_UID), costPrice: 10.0 }));

  // Admin can update and delete own catalog product
  await assertSucceeds(adminDb.doc("catalog/prod_teff").update({ stockQty: 25, available: true, updatedAt: pastTs(200) }));
  await assertSucceeds(adminDb.doc("catalog/prod_teff").delete());
});

test("Customer profile: isolated per user, language validated, welcomeDiscountUsed cannot revert from true to false", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(custDb.doc(`customers/${CUSTOMER_UID}`).set(validCustomer()));
  await assertFails(otherDb.doc(`customers/${CUSTOMER_UID}`).get());

  // Invalid language rejected
  await assertFails(custDb.doc(`customers/${CUSTOMER_UID}`).update({
    preferredLanguage: "zz",
    updatedAt: pastTs(100),
  }));

  // Mark welcome discount used -> succeeds
  await assertSucceeds(custDb.doc(`customers/${CUSTOMER_UID}`).update({
    welcomeDiscountUsed: true,
    updatedAt: pastTs(200),
  }));

  // Reverting welcomeDiscountUsed back to false -> REJECTED!
  await assertFails(custDb.doc(`customers/${CUSTOMER_UID}`).update({
    welcomeDiscountUsed: false,
    updatedAt: pastTs(50),
  }));
});

test("Orders: 35% welcome discount enforced, buyer and store admin isolated, cancel only while PLACED", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  // Create valid order with 35% welcome discount and Telebirr
  await assertSucceeds(custDb.doc("orders/ord_1").set(validOrder()));

  // Discount > 35% rejected
  await assertFails(custDb.doc("orders/ord_cheat").set(validOrder(CUSTOMER_UID, ADMIN_UID, { discountPercent: 90.0 })));

  // Buyer query & Admin query succeed
  await assertSucceeds(custDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(adminDb.collection("orders").where("storeOwnerId", "==", ADMIN_UID).get());

  // Stranger cannot read or query orders
  await assertFails(otherDb.doc("orders/ord_1").get());
  await assertFails(otherDb.collection("orders").get());

  // Admin advances order status to CONFIRMED
  await assertSucceeds(adminDb.doc("orders/ord_1").update({
    status: "CONFIRMED",
    paymentStatus: "PAID",
    notes: "Telebirr SMS verified",
    updatedAt: pastTs(500),
  }));

  // Customer CANNOT cancel after CONFIRMED
  await assertFails(custDb.doc("orders/ord_1").update({
    status: "CANCELLED",
    notes: "Too late",
    updatedAt: pastTs(100),
  }));

  // Delete forbidden
  await assertFails(adminDb.doc("orders/ord_1").delete());
});

test("Admin products accept extended Alibaba/AliExpress specs and Ethiopian categories", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(adminDb.doc(`users/${ADMIN_UID}`).set(validProfile(ADMIN_UID)));
  await assertSucceeds(adminDb.doc(`users/${ADMIN_UID}/products/p_ext`).set(validProduct({ category: "ELECTRONICS" })));
  await assertSucceeds(adminDb.doc(`users/${ADMIN_UID}/products/p_ext`).update({
    productType: "Smart Appliance",
    brand: "Samsung",
    origin: "Korea",
    stockQty: 5,
    updatedAt: pastTs(100),
  }));
});
