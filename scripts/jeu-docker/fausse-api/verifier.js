// Vérifie, dans le journal de la fausse API (api-recue.jsonl), ce que le scénario complet doit avoir envoyé (#52).
// Usage : node verifier.js <api-recue.jsonl> [quetes]   Avec « quetes » (mini-modpack de test, #50), contrôle aussi le modpack reconnu, le catalogue de quêtes et les quêtes terminées. Écrit une ligne « OK » ou « MANQUE » par vérification ; code 1 si l'une manque.
"use strict";
const fs = require("fs");
const fichier = process.argv[2];
let lignes = [];
try {
  lignes = fs.readFileSync(fichier, "utf8").split("\n").filter(Boolean).map((l) => JSON.parse(l));
} catch (e) {
  console.log("MANQUE: journal de la fausse API illisible ou absent (" + (e.code || e.message) + ")");
  process.exit(1);
}
const evenements = [];
for (const l of lignes) {
  if (l.methode === "POST" && /^\/v1\/sessions\/[^/]+\/events$/.test(l.chemin) && l.corps && Array.isArray(l.corps.events)) {
    for (const e of l.corps.events) evenements.push(e);
  }
}
let manque = 0;
function verif(ok, texte) {
  console.log((ok ? "OK: " : "MANQUE: ") + texte);
  if (!ok) manque++;
}
verif(lignes.some((l) => l.methode === "POST" && l.chemin === "/v1/sessions" && l.statut === 200), "session ouverte (POST /v1/sessions)");
// L'alerte de triche : événement integrity, raison « command », détail « /give » sans arguments (rien de ce que le joueur a tapé).
const integrite = evenements.filter((e) => e.type === "integrity");
verif(integrite.some((e) => e.reason === "command" && e.detail === "/give"), "événement integrity { reason: command, detail: \"/give\" } reçu (" + integrite.length + " integrity au total)");
verif(!integrite.some((e) => typeof e.detail === "string" && /\s/.test(e.detail)), "aucun détail integrity ne contient d'arguments (pas d'espace)");
const progres = evenements.filter((e) => e.type === "advancement" && !e.snapshot);
verif(progres.length > 0, "progrès reçus (advancement hors instantané : " + progres.map((e) => e.key).join(", ") + ")");
if (process.argv[3] === "quetes") {
  // Mini-modpack de test (#50) : livre de 3 quêtes (terre, pierre taillée, lingot de netherite) ; le scénario donne les deux
  // premiers objets par commande serveur, jamais le troisième.
  // Livre BetterQuesting (1.12.2, 1.7.10) : quêtes 11, 12, 13 (la 3e : étoile du Nether, absente des anciennes versions de netherite).
  const bq = (process.argv[4] || "").indexOf("betterquesting") === 0;
  const P = bq ? "betterquesting:quest/" : "ftbquests:quest/1A2B3C4D5E6F00";
  const T3 = bq ? "Nether Star" : "Netherite";
  const session = lignes.find((l) => l.methode === "POST" && l.chemin === "/v1/sessions" && l.corps);
  const mp = session && session.corps.modpack;
  verif(!!mp && mp.name === "XPack Test Pack" && mp.version === "1.0.0", "modpack reconnu par le manifeste : " + JSON.stringify(mp));
  const catalogues = lignes.filter((l) => l.methode === "POST" && /^\/v1\/sessions\/[^/]+\/catalog$/.test(l.chemin) && l.corps && Array.isArray(l.corps.advancements));
  const catalogue = [].concat(...catalogues.map((l) => l.corps.advancements));
  const titres = {};
  for (const a of catalogue) titres[a.id] = a.title;
  verif(catalogues.length > 0 && catalogues.every((l) => l.statut === 200), "catalogue de quêtes envoyé et accepté (" + catalogues.length + " envoi(s), " + catalogue.length + " entrée(s))");
  verif(titres[P + "11"] === "Dirt" && titres[P + "12"] === "Cobblestone" && titres[P + "13"] === T3, "les 3 quêtes du livre sont dans le catalogue avec leurs titres : " + [P + "11", P + "12", P + "13"].map((k) => k + "=" + titres[k]).join(", "));
  const cles = new Set(evenements.filter((e) => e.type === "advancement").map((e) => e.key));
  verif(cles.has(P + "11") && cles.has(P + "12"), "quêtes terminées reçues (terre et pierre taillée) parmi " + [...cles].filter((k) => k.indexOf(bq ? "betterquesting:" : "ftbquests:") === 0).join(", "));
  verif(!cles.has(P + "13"), "la quête jamais terminée (" + T3 + ") n'a pas été envoyée comme terminée");
  // Les quêtes doivent arriver avant l'audit des réglages, qui coupe l'envoi : sinon elles partent marquées duringPause (#50).
  const faites = evenements.filter((e) => e.type === "advancement" && (e.key === P + "11" || e.key === P + "12"));
  verif(faites.length > 0 && !faites.some((e) => e.duringPause), "quêtes terminées envoyées hors coupure du suivi (" + faites.map((e) => e.key.slice(-2) + (e.duringPause ? " duringPause" : "") + (e.snapshot ? " instantané" : " compté")).join(", ") + ")");
}
process.exit(manque ? 1 : 0);
