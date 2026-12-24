const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "k781035439@gmail.com";
const CUSTOMER_UID = "customer_uid_1";
const OTHER_CUSTOMER_UID = "customer_uid_2";
const DRIVER_UID = "driver_uid_1";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("menuItems").get());
  await assertFails(unauth.collection("restaurantConfig").doc("main").get());
  await assertFails(unauth.collection("orders").get());
  await assertFails(unauth.collection("staffRequests").doc(DRIVER_UID).get());
});

test("Email spoofing with unverified admin email is denied", async () => {
  const spoofed = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofed.collection("restaurantConfig").doc("main").set({
      restaurantName: "Fake",
      deliveryEnabled: true,
      customerAppEnabled: true,
      staffAppEnabled: true,
      updatedAt: pastDate(),
    })
  );
  await assertFails(spoofed.collection("staffRequests").get());
});

test("Staff access request enforces pending on create and prevents self-approval", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID, {
    email: "driver@example.com",
    email_verified: true,
  }).firestore();

  // Cannot self-approve on create
  await assertFails(
    driverDb.collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "driver@example.com",
      staffName: "أحمد السائق",
      phone: "777123456",
      role: "driver",
      status: "approved",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Valid pending request succeeds
  await assertSucceeds(
    driverDb.collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "driver@example.com",
      staffName: "أحمد السائق",
      phone: "777123456",
      role: "driver",
      status: "pending",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Cannot self-approve on update
  await assertFails(
    driverDb.collection("staffRequests").doc(DRIVER_UID).update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Non-admin cannot list all staff requests (PII protection)
  await assertFails(driverDb.collection("staffRequests").get());

  // Admin can list and approve
  const adminDb = adminContext().firestore();
  await assertSucceeds(adminDb.collection("staffRequests").get());
  await assertSucceeds(
    adminDb.collection("staffRequests").doc(DRIVER_UID).update({
      status: "approved",
      updatedAt: pastDate(300),
    })
  );

  // Admin can revoke; revoked employee cannot bypass back to pending or delete
  await assertSucceeds(
    adminDb.collection("staffRequests").doc(DRIVER_UID).update({
      status: "revoked",
      updatedAt: pastDate(200),
    })
  );
  await assertFails(
    driverDb.collection("staffRequests").doc(DRIVER_UID).update({
      status: "pending",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(driverDb.collection("staffRequests").doc(DRIVER_UID).delete());
});

test("Rejected employee may resubmit valid pending request", async () => {
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const adminDb = adminContext().firestore();
  await assertSucceeds(
    driverDb.collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "d@example.com",
      staffName: "سالم",
      phone: "777000111",
      role: "driver",
      status: "pending",
      createdAt: pastDate(5000),
      updatedAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    adminDb.collection("staffRequests").doc(DRIVER_UID).update({
      status: "rejected",
      updatedAt: pastDate(3000),
    })
  );
  await assertSucceeds(
    driverDb.collection("staffRequests").doc(DRIVER_UID).update({
      staffName: "سالم علي",
      phone: "777000222",
      role: "cashier",
      status: "pending",
      updatedAt: pastDate(1000),
    })
  );
});

test("Orders: customer creates & reads own; other customer denied; approved staff updates stage", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();
  const adminDb = adminContext().firestore();

  // Seed approved driver
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "d@example.com",
      staffName: "خالد",
      phone: "777999888",
      role: "driver",
      status: "approved",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  // Customer creates valid order
  await assertSucceeds(
    custDb.collection("orders").doc("ord_101").set({
      customerUid: CUSTOMER_UID,
      orderCode: "DC-101",
      type: "delivery",
      tableNumber: "",
      customerName: "محمد",
      customerPhone: "777111222",
      address: "شارع حدة",
      itemsSummary: "كبسة لحم × 1",
      subtotal: 4500,
      deliveryFee: 500,
      total: 5000,
      stage: "pending",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  // Customer filtered query succeeds; unfiltered query fails for customer
  await assertSucceeds(custDb.collection("orders").where("customerUid", "==", CUSTOMER_UID).get());
  await assertFails(otherDb.collection("orders").doc("ord_101").get());
  await assertFails(otherDb.collection("orders").get());

  // Customer cannot mutate stage directly
  await assertFails(
    custDb.collection("orders").doc("ord_101").update({
      stage: "delivered",
      updatedAt: pastDate(1000),
    })
  );

  // Shadow update with extra field rejected
  await assertFails(
    driverDb.collection("orders").doc("ord_101").update({
      stage: "on_the_way",
      hacked: true,
      updatedAt: pastDate(1000),
    })
  );

  // Approved staff updates stage & driver assignment
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_101").update({
      stage: "delivered",
      assignedDriverUid: DRIVER_UID,
      assignedDriverName: "خالد",
      updatedAt: pastDate(500),
    })
  );

  // Terminal state locked for staff; Admin can override
  await assertFails(
    driverDb.collection("orders").doc("ord_101").update({
      stage: "pending",
      updatedAt: pastDate(200),
    })
  );
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_101").update({
      stage: "preparing",
      updatedAt: pastDate(100),
    })
  );
});

test("Menu and config: signed-in read, admin-only write, future timestamp denied", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    adminDb.collection("menuItems").doc("item_1").set({
      name: "مندي دجاج",
      price: 3500,
      category: "لحوم ودجاج ومشويات",
      available: true,
      featured: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(custDb.collection("menuItems").get());
  await assertFails(
    custDb.collection("menuItems").doc("item_1").update({
      price: 100,
      updatedAt: pastDate(200),
    })
  );
  // Future timestamp rejected
  await assertFails(
    adminDb.collection("menuItems").doc("item_2").set({
      name: "مستقبلي",
      price: 1000,
      category: "أرز",
      available: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Config accepts offersJson and timeOffersJson
  await assertSucceeds(
    adminDb.collection("restaurantConfig").doc("main").set({
      restaurantName: "مطاعم دريم سيتي",
      deliveryEnabled: true,
      customerAppEnabled: true,
      staffAppEnabled: true,
      offersJson: "[]",
      timeOffersJson: "[]",
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(custDb.collection("restaurantConfig").doc("main").get());
});

test("Drivers directory: signed-in read, customer write denied, admin write allowed", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const adminDb = adminContext().firestore();

  await assertFails(unauth.collection("drivers").get());
  await assertFails(
    custDb.collection("drivers").doc("drv_1").set({
      name: "سائق مزيف",
      phone: "777000000",
      active: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    adminDb.collection("drivers").doc("drv_1").set({
      name: "علي محمد",
      phone: "777123456",
      active: true,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(custDb.collection("drivers").get());
  await assertFails(
    adminDb.collection("drivers").doc("drv_2").set({
      name: "ممنوع",
      pin: "1234",
      active: true,
      updatedAt: pastDate(),
    })
  );
});

test("Order messages: owner and approved staff chat; others and spoofed senderUid denied", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "d@example.com",
      staffName: "خالد",
      phone: "777999888",
      role: "driver",
      status: "approved",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("orders").doc("ord_chat").set({
      customerUid: CUSTOMER_UID,
      orderCode: "DC-200",
      type: "delivery",
      itemsSummary: "شاورما × 2",
      subtotal: 2000,
      deliveryFee: 500,
      total: 2500,
      stage: "assigned",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    });
  });

  // Customer sends valid message with senderName
  await assertSucceeds(
    custDb.collection("orders").doc("ord_chat").collection("messages").doc("msg_1").set({
      orderId: "ord_chat",
      channel: "cc",
      sender: "customer",
      senderUid: CUSTOMER_UID,
      senderName: "محمد",
      text: "كم باقي على الطلب؟",
      createdAt: pastDate(4000),
    })
  );

  // Approved staff reads and replies with senderName
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_chat").collection("messages").get()
  );
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_chat").collection("messages").doc("msg_2").set({
      orderId: "ord_chat",
      channel: "cd",
      sender: "driver",
      senderUid: DRIVER_UID,
      senderName: "خالد",
      text: "أنا قريب منك",
      createdAt: pastDate(2000),
    })
  );

  // Oversized senderName rejected
  await assertFails(
    driverDb.collection("orders").doc("ord_chat").collection("messages").doc("msg_long_name").set({
      orderId: "ord_chat",
      channel: "cd",
      sender: "driver",
      senderUid: DRIVER_UID,
      senderName: "أ".repeat(81),
      text: "اختبار اسم طويل",
      createdAt: pastDate(1500),
    })
  );

  // Spoofed senderUid rejected
  await assertFails(
    custDb.collection("orders").doc("ord_chat").collection("messages").doc("msg_spoof").set({
      orderId: "ord_chat",
      channel: "cc",
      sender: "cashier",
      senderUid: DRIVER_UID,
      senderName: "مزيف",
      text: "مزيف",
      createdAt: pastDate(1000),
    })
  );

  // Other customer and unauthenticated denied
  await assertFails(otherDb.collection("orders").doc("ord_chat").collection("messages").get());
  await assertFails(unauth.collection("orders").doc("ord_chat").collection("messages").get());
});

test("Table messages: customer sends & reads own; staff replies only; others denied", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_CUSTOMER_UID).firestore();
  const staffDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "cashier@example.com",
      staffName: "سالم الكاشير",
      phone: "777222333",
      role: "cashier",
      status: "approved",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
  });

  await assertSucceeds(
    custDb.collection("tableMessages").doc("tbl_1").set({
      customerUid: CUSTOMER_UID,
      tableNumber: "5",
      text: "ممكن مويه باردة؟",
      reply: "",
      repliedBy: "",
      createdAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  await assertSucceeds(
    custDb.collection("tableMessages").where("customerUid", "==", CUSTOMER_UID).get()
  );
  await assertFails(otherDb.collection("tableMessages").doc("tbl_1").get());
  await assertFails(
    custDb.collection("tableMessages").doc("tbl_1").update({
      reply: "رد مزيف",
      updatedAt: pastDate(2000),
    })
  );

  // Staff lists and replies only to allowed fields
  await assertSucceeds(staffDb.collection("tableMessages").get());
  await assertSucceeds(
    staffDb.collection("tableMessages").doc("tbl_1").update({
      reply: "حاضر فوراً!",
      repliedBy: "سالم الكاشير",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    staffDb.collection("tableMessages").doc("tbl_1").update({
      text: "تعديل نص الزبون",
      updatedAt: pastDate(1000),
    })
  );
});

test("Driver GPS updates allowed on orders and drivers directory for approved staff only", async () => {
  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const driverDb = testEnv.authenticatedContext(DRIVER_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staffRequests").doc(DRIVER_UID).set({
      uid: DRIVER_UID,
      email: "d@example.com",
      staffName: "خالد",
      phone: "777999888",
      role: "driver",
      status: "approved",
      createdAt: pastDate(10000),
      updatedAt: pastDate(10000),
    });
    await db.collection("orders").doc("ord_gps").set({
      customerUid: CUSTOMER_UID,
      orderCode: "DC-300",
      type: "delivery",
      itemsSummary: "مندي × 1",
      subtotal: 3500,
      deliveryFee: 500,
      total: 4000,
      stage: "on_the_way",
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    });
    await db.collection("drivers").doc("drv_gps").set({
      name: "خالد",
      phone: "777999888",
      active: true,
      updatedAt: pastDate(8000),
    });
  });

  // Approved staff updates live GPS on order and driver doc
  await assertSucceeds(
    driverDb.collection("orders").doc("ord_gps").update({
      driverLat: 15.3694,
      driverLng: 44.1910,
      driverLocationUpdatedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    driverDb.collection("drivers").doc("drv_gps").update({
      lat: 15.3712,
      lng: 44.1955,
      locationUpdatedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Staff cannot edit non-location driver fields (e.g., name/active)
  await assertFails(
    driverDb.collection("drivers").doc("drv_gps").update({
      name: "اسم مزيف",
      updatedAt: pastDate(500),
    })
  );

  // Customer cannot spoof driver GPS
  await assertFails(
    custDb.collection("drivers").doc("drv_gps").update({
      lat: 15.0,
      lng: 44.0,
      locationUpdatedAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

