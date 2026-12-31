// Fausse API XPack pour les tests en jeu dans Docker (#52). Aucune dépendance npm, rien de secret.
// Écoute sur 127.0.0.1:8787 (l'adresse « API locale » du mod, Config.LOCAL_API) DANS le conteneur : rien ne sort.
// Elle répond juste ce qu'il faut aux routes appelées par le mod (voir ApiClient.java) pour qu'un monde solo soit
// suivi (statut COUNTED), et enregistre chaque requête dans /out/api-recue.jsonl (une ligne JSON par requête).
//
// Cas forcés, variable d'environnement XPACK_FAUSSE_API_CAS (noms séparés par des virgules) :
//   support_429_retry        POST /v1/support/reports -> 429 { error: "too_many_reports", retryAfter: 3600 }
//   support_429_sans_retry   POST /v1/support/reports -> 429 { error: "too_many_reports" }
//   (sans cas forcé, POST /v1/support/reports suit la limite du serveur, #54 : 1re demande 200, 2e 429 avec retryAfter 3600,
//    3e et suivantes 429 sans retryAfter ; POST .../events répond « unlocked » pour chaque progrès compté d'un monde non signalé)
//   link_start_vide          POST /v1/link/start      -> 200 {} (réponse mal formée : la liaison doit échouer proprement)
// Autres variables : XPACK_FAUSSE_API_PORT (8787), XPACK_FAUSSE_API_SORTIE (/out/api-recue.jsonl).
"use strict";
const http = require("http");
const fs = require("fs");

const PORT = Number(process.env.XPACK_FAUSSE_API_PORT || 8787);
const SORTIE = process.env.XPACK_FAUSSE_API_SORTIE || "/out/api-recue.jsonl";
const CAS = new Set((process.env.XPACK_FAUSSE_API_CAS || "").split(",").map((s) => s.trim()).filter(Boolean));

// État en mémoire : mondes signalés (par identifiant de monde) et sessions ouvertes.
const sessions = new Map(); // sessionId -> { worldId }
const mondesSignales = new Map(); // worldId -> date ISO du signalement
let compteurSessions = 0;
let demandesSupport = 0;
// Icônes demandées au jeu : un objet inconnu (ne doit bloquer personne), un objet simple, et des variantes (« @n »), que
// seuls Minecraft 1.12.2 et 1.7.10 connaissent.
const icones = new Set(["inconnu:objet", "minecraft:diamond", "minecraft:dye@1", "minecraft:dye@4", "minecraft:wool@14"]);

function enregistrer(entree) {
  try {
    fs.appendFileSync(SORTIE, JSON.stringify(entree) + "\n");
  } catch (e) {
    console.error("[fausse-api] écriture impossible :", e.message);
  }
}

function integriteDe(worldId) {
  const flaggedAt = mondesSignales.get(worldId);
  return flaggedAt ? { status: "signale", flaggedAt } : { status: "propre" };
}

// Retourne [statut, corps] ; `jeton` : en-tête Authorization (Bearer) ou null.
function repondre(methode, chemin, corps, jeton) {
  const nonAuth = (r) => (jeton ? r : [401, { error: "unauthorized" }]);
  let m;
  if (methode === "GET" && chemin === "/v1/health") return [200, { ok: true, service: "xpack" }];
  if (methode === "POST" && chemin === "/v1/link/start") {
    if (CAS.has("link_start_vide")) return [200, {}];
    return [200, { deviceCode: "code-appareil-factice", userCode: "TEST-0000", interval: 5 }];
  }
  if (methode === "POST" && chemin === "/v1/link/poll") return [202, {}]; // jamais validé : le compte lié est pré-rempli
  if (methode === "DELETE" && chemin === "/v1/link") return nonAuth([200, {}]);
  if (methode === "POST" && chemin === "/v1/sessions") {
    return nonAuth(((b) => {
      const worldId = (b && b.world && b.world.id) || "monde-inconnu";
      const sessionId = "session-factice-" + ++compteurSessions;
      sessions.set(sessionId, { worldId });
      return [200, { sessionId, modpack: { recognized: true }, integrity: integriteDe(worldId) }];
    })(corps));
  }
  if ((m = /^\/v1\/sessions\/([^/]+)\/events$/.exec(chemin)) && methode === "POST") {
    return nonAuth(((s) => {
      if (!s) return [404, { error: "session_inconnue" }];
      const evenements = (corps && Array.isArray(corps.events) && corps.events) || [];
      for (const e of evenements) {
        if (e && e.type === "integrity" && !mondesSignales.has(s.worldId)) mondesSignales.set(s.worldId, new Date().toISOString());
      }
      // Succès débloqués (#54) : chaque progrès compté (ni instantané, ni pendant une coupure) d'un monde non signalé, comme le
      // serveur. Le mod en tire un toast.
      const unlocked = mondesSignales.has(s.worldId) ? [] : evenements
        .filter((e) => e && e.type === "advancement" && !e.snapshot && !e.duringPause && typeof e.key === "string")
        .map((e) => ({ achievementId: e.key, name: "Test " + e.key.replace(/^.*[/:]/, ""), points: 10, rarity: "commun" }));
      return [200, { accepted: evenements.length, integrity: integriteDe(s.worldId), unlocked }];
    })(sessions.get(m[1])));
  }
  if ((m = /^\/v1\/sessions\/([^/]+)\/catalog$/.exec(chemin)) && methode === "POST") return nonAuth([200, {}]);
  if ((m = /^\/v1\/sessions\/([^/]+)\/icon-gaps$/.exec(chemin)) && methode === "GET") return nonAuth([200, { items: [...icones] }]);
  if ((m = /^\/v1\/sessions\/([^/]+)\/icons$/.exec(chemin)) && methode === "POST") return nonAuth(corps && icones.delete(corps.item) ? [200, { accepted: true }] : [403, { error: "icon_not_wanted" }]);
  if (methode === "POST" && chemin === "/v1/support/reports") {
    if (CAS.has("support_429_retry")) return [429, { error: "too_many_reports", retryAfter: 3600 }];
    if (CAS.has("support_429_sans_retry")) return [429, { error: "too_many_reports" }];
    if (!jeton) return [401, { error: "unauthorized" }];
    demandesSupport++;
    if (demandesSupport === 2) return [429, { error: "too_many_reports", retryAfter: 3600 }];
    if (demandesSupport >= 3) return [429, { error: "too_many_reports" }];
    return [200, { ok: true }];
  }
  if (methode === "POST" && chemin === "/v1/presence") return [200, { players: [] }];
  if (methode === "GET" && chemin === "/v1/speedrun/categories") return [200, []];
  if (methode === "POST" && /^\/v1\/teams\//.test(chemin)) return nonAuth([200, {}]);
  return [404, { error: "not_found" }];
}

function traiter(req, res) {
  const morceaux = [];
  let taille = 0;
  req.on("data", (c) => {
    taille += c.length;
    if (taille <= 2_000_000) morceaux.push(c);
  });
  req.on("end", () => {
    const chemin = (req.url || "/").split("?")[0];
    const brut = Buffer.concat(morceaux).toString("utf8");
    let corps = null;
    if (brut) {
      try { corps = JSON.parse(brut); } catch (e) { corps = { _illisible: brut.slice(0, 200) }; }
    }
    const auth = req.headers["authorization"];
    const jeton = auth && /^Bearer .+/.test(auth) ? auth.slice(7) : null;
    const [statut, reponse] = repondre(req.method, chemin, corps, jeton);
    // Le jeton lui-même n'est pas enregistré : seulement sa présence.
    enregistrer({ at: new Date().toISOString(), methode: req.method, hote: req.headers.host || "", chemin, jeton: !!jeton, corps, statut });
    const texte = JSON.stringify(reponse);
    res.writeHead(statut, { "Content-Type": "application/json", "Content-Length": Buffer.byteLength(texte) });
    res.end(texte);
  });
}

function ecouter(hote, obligatoire) {
  const serveur = http.createServer(traiter);
  serveur.on("error", (e) => {
    if (obligatoire) { console.error("[fausse-api] écoute impossible :", e.message); process.exit(1); }
  });
  serveur.listen(PORT, hote, () => console.log("[fausse-api] écoute sur " + hote + ":" + PORT + (CAS.size ? " cas forcés : " + [...CAS].join(",") : "")));
}

ecouter("127.0.0.1", true);
ecouter("::1", false); // « localhost » peut se résoudre en IPv6 ; sans effet si le conteneur n'a pas d'IPv6
