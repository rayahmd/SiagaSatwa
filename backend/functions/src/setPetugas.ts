/**
 * Memberi peran Petugas ke akun Firebase Auth (custom claim role = "petugas").
 * Pakai: GOOGLE_APPLICATION_CREDENTIALS=service-account.json npm run set-petugas -- <email>
 */
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";

initializeApp();
const email = process.argv[2];
if (!email) { console.error("Pakai: npm run set-petugas -- email@contoh.id"); process.exit(1); }
getAuth().getUserByEmail(email)
  .then((u) => getAuth().setCustomUserClaims(u.uid, { role: "petugas" }))
  .then(() => console.log(`Peran petugas diberikan ke ${email}`))
  .catch((e) => { console.error(e); process.exit(1); });
