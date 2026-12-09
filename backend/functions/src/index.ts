/**
 * LLM gateway SiagaSatwa (PRD Bagian 7 & 10).
 * - Aplikasi TIDAK pernah memanggil provider LLM langsung; API key hanya ada di sini (Secret Manager).
 * - Satu panggilan LLM vision per laporan: AI-1 (top-3 spesies) + AI-8 (draf deskripsi).
 * - Output divalidasi; tidak valid → dicoba ulang sekali → aplikasi kembali ke form manual.
 */
import { onCall, onRequest, HttpsError } from "firebase-functions/v2/https";
import { onDocumentCreated, onDocumentUpdated } from "firebase-functions/v2/firestore";
import { defineSecret, defineString } from "firebase-functions/params";
import { initializeApp } from "firebase-admin/app";
import { getAuth } from "firebase-admin/auth";
import { FieldValue, getFirestore } from "firebase-admin/firestore";
import { getMessaging } from "firebase-admin/messaging";

initializeApp();

const LLM_API_KEY = defineSecret("LLM_API_KEY");
// Kode akses petugas dibagikan koordinator BKSDA; disimpan di Secret Manager, bukan di aplikasi.
const OFFICER_CODE = defineSecret("OFFICER_CODE");
// Topik FCM peringatan warga per wilayah (aplikasi berlangganan topik yang sama).
const ALERT_TOPIC = "alerts-lampung-braja-selebah";
// Model vision yang dipakai; ganti tanpa mengubah aplikasi.
const LLM_MODEL = defineString("LLM_MODEL", { default: "claude-sonnet-5-5" });

type Candidate = { species: string; scientificName: string; confidence: number; isProtected: boolean };

/** Daftar kandidat per wilayah (mengurangi halusinasi). Nantinya dari koleksi Region/Species. */
const REGION_SPECIES: Record<string, Candidate[]> = {
  "lampung-braja-selebah": [
    { species: "Gajah sumatera", scientificName: "Elephas maximus sumatranus", confidence: 0, isProtected: true },
    { species: "Harimau sumatera", scientificName: "Panthera tigris sumatrae", confidence: 0, isProtected: true },
    { species: "Tapir asia", scientificName: "Tapirus indicus", confidence: 0, isProtected: true },
    { species: "Beruang madu", scientificName: "Helarctos malayanus", confidence: 0, isProtected: true },
    { species: "Babi hutan", scientificName: "Sus scrofa", confidence: 0, isProtected: false },
    { species: "Monyet ekor panjang", scientificName: "Macaca fascicularis", confidence: 0, isProtected: false },
    { species: "Siamang", scientificName: "Symphalangus syndactylus", confidence: 0, isProtected: true },
    { species: "Rangkong badak", scientificName: "Buceros rhinoceros", confidence: 0, isProtected: true },
    { species: "Ular sanca kembang", scientificName: "Malayopython reticulatus", confidence: 0, isProtected: false },
    { species: "Kobra sumatera", scientificName: "Naja sumatrana", confidence: 0, isProtected: false },
    { species: "Buaya muara", scientificName: "Crocodylus porosus", confidence: 0, isProtected: true },
  ],
};

function buildPrompt(body: any, allowed: Candidate[]): string {
  const where = body.distanceM != null && body.cardinal
    ? `Jarak dan arah DIHITUNG SENSOR (salin apa adanya, jangan diubah): sekitar ${Math.round(body.distanceM)} m arah ${String(body.cardinal).toLowerCase()} dari pelapor.`
    : "Jarak dan arah tidak tersedia; jangan menyebut jarak atau arah.";
  return [
    "Kamu membantu warga desa melaporkan satwa liar. Identifikasi satwa di foto.",
    `Pilih HANYA dari daftar spesies berikut: ${allowed.map((c) => c.species).join(", ")}.`,
    `Kelompok pilihan pelapor: ${body.animalGroup ?? "tidak diisi"}. Jumlah menurut pelapor: ${body.count ?? "tidak diisi"}.`,
    where,
    "Tulis draf deskripsi 1–2 kalimat bahasa Indonesia, HANYA tentang yang terlihat di foto. Jangan menyarankan warga mendekat, mengusir sendiri, atau memindahkan satwa.",
    'Balas HANYA JSON: {"candidates":[{"species":string,"confidence":number}],"draft":string}. Maksimal 3 kandidat, confidence 0–1.',
  ].join("\n");
}

function validate(raw: string, allowed: Candidate[]): { candidates: Candidate[]; draft: string } | null {
  try {
    const json = JSON.parse(raw.slice(raw.indexOf("{"), raw.lastIndexOf("}") + 1));
    if (!Array.isArray(json.candidates) || typeof json.draft !== "string") return null;
    const candidates: Candidate[] = json.candidates
      .map((c: any) => {
        const match = allowed.find((a) => a.species.toLowerCase() === String(c.species).toLowerCase());
        if (!match) return null;
        const conf = Number(c.confidence);
        return { ...match, confidence: Number.isFinite(conf) ? Math.min(1, Math.max(0, conf)) : 0 };
      })
      .filter((c: Candidate | null): c is Candidate => c !== null)
      .sort((a: Candidate, b: Candidate) => b.confidence - a.confidence)
      .slice(0, 3);
    if (candidates.length === 0) return null;
    return { candidates, draft: json.draft.trim().slice(0, 400) };
  } catch {
    return null;
  }
}

async function callLlm(apiKey: string, model: string, body: any, prompt: string): Promise<string> {
  // Contoh memakai Anthropic Messages API; provider lain cukup mengganti fungsi ini.
  const res = await fetch("https://api.anthropic.com/v1/messages", {
    method: "POST",
    headers: { "content-type": "application/json", "x-api-key": apiKey, "anthropic-version": "2023-06-01" },
    body: JSON.stringify({
      model,
      max_tokens: 400,
      messages: [{
        role: "user",
        content: [
          { type: "image", source: { type: "base64", media_type: body.mimeType ?? "image/jpeg", data: body.imageBase64 } },
          { type: "text", text: prompt },
        ],
      }],
    }),
  });
  if (!res.ok) throw new Error(`LLM HTTP ${res.status}`);
  const data: any = await res.json();
  return (data.content ?? []).map((c: any) => c.text ?? "").join("");
}

export const identify = onRequest(
  { region: "asia-southeast2", secrets: [LLM_API_KEY], timeoutSeconds: 30, memory: "512MiB", cors: false },
  async (req, res) => {
    if (req.method !== "POST") { res.status(405).send("POST only"); return; }
    const body = req.body ?? {};
    if (typeof body.imageBase64 !== "string" || body.imageBase64.length > 900_000) {
      res.status(400).json({ error: "imageBase64 wajib dan ≤ ~650 KB" });
      return;
    }
    // TODO: verifikasi Firebase App Check / ID token di header sebelum dipakai publik.
    const allowed = REGION_SPECIES[body.regionId] ?? REGION_SPECIES["lampung-braja-selebah"];
    const prompt = buildPrompt(body, allowed);
    for (let attempt = 0; attempt < 2; attempt++) {
      try {
        const raw = await callLlm(LLM_API_KEY.value(), LLM_MODEL.value(), body, prompt);
        const ok = validate(raw, allowed);
        if (ok) { res.json(ok); return; }
      } catch (e) {
        console.warn("identify attempt failed", attempt, e);
      }
    }
    res.status(422).json({ error: "Output AI tidak valid, gunakan form manual" });
  },
);

/** F8: push notification ke pelapor saat status laporan berubah. */
export const notifyStatusChange = onDocumentUpdated({ document: "reports/{id}", region: "asia-southeast2" }, async (event) => {
  const before = event.data?.before.data();
  const after = event.data?.after.data();
  if (!before || !after || before.status === after.status) return;
  const user = await getFirestore().collection("users").doc(after.reporterUid).get();
  const token = user.get("fcmToken");
  if (!token) return;
  const labels: Record<string, string> = {
    VERIFIED: "Diverifikasi petugas",
    HANDLED: "Tim ditugaskan",
    EN_ROUTE: "Tim menuju lokasi",
    ON_SITE: "Tim tiba di lokasi",
    CLOSED: "Selesai",
    REJECTED: "Tidak valid",
  };
  await getMessaging().send({
    token,
    data: { type: "status", title: `Laporan ${after.displayCode}`, body: labels[after.status] ?? after.status },
  });
});

/** Aktivasi peran petugas: kode dicek di server lalu custom claim role=petugas dipasang. */
export const claimOfficer = onCall({ region: "asia-southeast2", secrets: [OFFICER_CODE] }, async (req) => {
  const uid = req.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Login dulu untuk masuk sebagai petugas.");
  const code = String(req.data?.code ?? "").trim().toUpperCase();
  if (!code || code !== OFFICER_CODE.value().trim().toUpperCase()) {
    throw new HttpsError("permission-denied", "Kode petugas salah. Minta kode ke koordinator BKSDA.");
  }
  const user = await getAuth().getUser(uid);
  await getAuth().setCustomUserClaims(uid, { ...(user.customClaims ?? {}), role: "petugas" });
  await getFirestore().collection("users").doc(uid).set(
    { role: "petugas", officerSince: FieldValue.serverTimestamp() }, { merge: true },
  );
  return { role: "petugas" };
});

/** Peringatan warga sekitar: dibuat petugas saat menugaskan tim dengan opsi "Kirim peringatan". */
export const sendAlert = onDocumentCreated({ document: "alerts/{id}", region: "asia-southeast2" }, async (event) => {
  const alert = event.data?.data();
  if (!alert) return;
  await getMessaging().send({
    topic: ALERT_TOPIC,
    data: { type: "alert", title: String(alert.title ?? "SiagaSatwa · Peringatan"), body: String(alert.body ?? ""), reportId: String(alert.reportId ?? "") },
    android: { priority: "high" },
  });
  await event.data?.ref.update({ sentAt: FieldValue.serverTimestamp() });
});
