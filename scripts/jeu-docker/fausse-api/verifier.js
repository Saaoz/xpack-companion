// Vérifie, dans le journal de la fausse API (api-recue.jsonl), ce que le scénario complet doit avoir envoyé (#52).
// Usage : node verifier.js <api-recue.jsonl>   Écrit une ligne « OK » ou « MANQUE » par vérification ; code 1 si l'une manque.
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
process.exit(manque ? 1 : 0);
