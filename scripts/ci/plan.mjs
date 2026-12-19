#!/usr/bin/env node
// Plan de la CI du mod (#60) : à partir de versions.json et des fichiers modifiés, choisit les jars à construire,
// les versions à lancer en jeu (Docker) et s'il faut les tests du cœur. Aucune dépendance, aucun téléchargement.
//
// Règles (DEVELOPPEMENT.md, « CI ») :
// - dossier d'une version (fabric/1.21.5/…), une de ses couches (shared/1.21.4/…) ou un de ses dossiers « partage »
//   (fabric/commun/…, forge/legacy/…) : cette version est construite et lancée en jeu ;
// - code commun (common/, spec/, shared/commun/, fichiers Gradle de la racine, versions.json, la CI elle-même) :
//   les 19 jars sont construits, et seules les versions « representant » (une par loader) sont lancées en jeu ;
// - outillage des tests en jeu (scripts/jeu-docker/, scripts/jars-de-test.sh) : les représentants en jeu ;
// - tout le reste (docs, release-notes/, README…) : rien.
// Lancements en plus (« jeuAussi » dans versions.json) : un jar qui couvre plusieurs versions du jeu (fabric-1.21.1 en 1.21,
//   fabric-1.21.8 en 1.21.6 et 1.21.7…) est aussi lancé sur ces versions, par `lancer.sh --mc`. Ils partent quand un fichier
//   PROPRE de la version change ou qu'elle est demandée au bouton « Run workflow », pas quand elle n'est lancée que comme
//   représentant pour du code commun. Sortie « jeu » : [{version, jar, mc}] ; mc vide = lancement normal.
// Sur main (après une fusion) : rien, sauf si les dépendances changent (fichiers Gradle) : tout est alors reconstruit
// une fois, ce qui remplit le cache Gradle que les PR lisent. Bouton « Run workflow » : les versions demandées.
//
// Local : node scripts/ci/plan.mjs --base origin/main        (fichiers modifiés depuis origin/main, PR simulée)
//         node scripts/ci/plan.mjs --fichiers shared/1.21.4/java/X.java README.md
//         node scripts/ci/plan.mjs --versions "forge-1.16.5 fabric-26.3" --raison "cache corrompu"
// CI : variables XPACK_EVENEMENT (pull_request, push, workflow_dispatch), XPACK_BASE, XPACK_TETE, XPACK_VERSIONS,
//      XPACK_RAISON, XPACK_JEU ; résultat dans $GITHUB_OUTPUT et $GITHUB_STEP_SUMMARY.
import { execFileSync } from "node:child_process";
import { appendFileSync, readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const RACINE = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const VERSIONS = JSON.parse(readFileSync(join(RACINE, "versions.json"), "utf8")).versions;

/** Version du jeu d'un id (« fabric-1.21.8 » -> « 1.21.8 »). */
const mcDe = (v) => v.id.slice(v.loader.length + 1);

/** Lancements en plus d'une version : [{version, jar, mc}], version = « <loader>-<mc> » (id du test, du job et de l'artefact). */
function lancementsEnPlus(v) {
  return (v.jeuAussi ?? []).map((mc) => ({ version: `${v.loader}-${mc}`, jar: v.id, mc }));
}

// Un id de lancement en double (jeuAussi qui recouvre une autre version ou une autre jeuAussi) écraserait un job, un artefact
// et un dossier de sortie : refusé tout de suite.
{
  const vus = new Map();
  const note = (id, qui) => {
    if (vus.has(id)) throw new Error(`versions.json : l'id de lancement « ${id} » est donné deux fois (${vus.get(id)} et ${qui})`);
    vus.set(id, qui);
  };
  for (const v of VERSIONS) note(v.id, `la version ${v.id}`);
  for (const v of VERSIONS) {
    if (v.jeuAussi !== undefined && !(Array.isArray(v.jeuAussi) && v.jeuAussi.every((m) => /^\d+(\.\d+)+$/.test(m)))) {
      throw new Error(`versions.json : « jeuAussi » de ${v.id} doit être une liste de versions du jeu (ex. ["1.21"])`);
    }
    if ((v.jeuAussi ?? []).includes(mcDe(v))) throw new Error(`versions.json : « jeuAussi » de ${v.id} contient sa propre version du jeu (${mcDe(v)})`);
    for (const l of lancementsEnPlus(v)) note(l.version, `« jeuAussi » de ${v.id}`);
  }
}

const COMMUN = [
  /^common\//, /^spec\//, /^shared\/commun\//, /^build\.gradle$/, /^settings\.gradle$/, /^gradle\.properties$/,
  /^gradle\//, /^gradlew(\.bat)?$/, /^versions\.json$/, /^scripts\/ci\//, /^\.github\/workflows\/mod\.yml$/,
];
const OUTILS_JEU = [/^scripts\/jeu-docker\//, /^scripts\/jars-de-test\.sh$/];
// Tests du cœur (:common:test) : le cœur, ses fixtures, ou le build qui les lance.
const COEUR = [/^common\//, /^spec\//, /^build\.gradle$/, /^settings\.gradle$/, /^gradle\.properties$/, /^gradle\//, /^scripts\/ci\//, /^\.github\/workflows\/mod\.yml$/];
// Dépendances : ce qui change le contenu du cache Gradle. Seul motif de build sur main.
const DEPENDANCES = [/(^|\/)build\.gradle$/, /(^|\/)settings\.gradle$/, /(^|\/)gradle\.properties$/, /(^|\/)gradle\/wrapper\//, /^gradle\//, /^versions\.json$/];

const touche = (motifs, f) => motifs.some((m) => m.test(f));
const sous = (f, dossier) => f.startsWith(dossier + "/");

/** Versions dont un fichier propre (dossier, couche, partage) change, avec la raison. */
function versionsTouchees(fichiers) {
  const raisons = new Map();
  for (const v of VERSIONS) {
    for (const f of fichiers) {
      let r = null;
      if (sous(f, v.dossier)) r = v.dossier;
      else if (v.partage.some((p) => sous(f, p))) r = v.partage.find((p) => sous(f, p));
      else { const c = v.couches.find((c) => c !== "commun" && sous(f, `shared/${c}`)); if (c) r = `shared/${c}`; }
      if (r) { raisons.set(v.id, r); break; }
    }
  }
  return raisons;
}

function fichiersModifies(base, tete) {
  const sortie = execFileSync("git", ["diff", "--name-only", "--no-renames", `${base}...${tete}`], { cwd: RACINE, encoding: "utf8" });
  return sortie.split("\n").map((l) => l.trim()).filter(Boolean);
}

/** Un groupe de construction = un job : le build racine (un seul Gradle pour tous ses sous-projets), ou un projet à part. */
function groupes(ids) {
  const choisies = VERSIONS.filter((v) => ids.has(v.id));
  const racine = choisies.filter((v) => v.projet);
  const g = [];
  if (racine.length) {
    g.push({
      groupe: "racine",
      // Nom fixe : setup-gradle range son cache par job et valeurs de matrice ; il doit être le même sur main et en PR.
      nom: "Build racine",
      dossier: ".",
      commande: `./gradlew --configure-on-demand ${racine.map((v) => `:${v.projet}:build`).join(" ")} --console=plain`,
      java: [...new Set(racine.flatMap((v) => v.java))].join("\n"),
      libs: racine.map((v) => v.dossier).join(" "),
    });
  }
  for (const v of choisies.filter((v) => !v.projet)) {
    g.push({
      groupe: v.id,
      nom: v.nom,
      dossier: v.dossier,
      commande: `./gradlew build ${v.options ?? ""} --console=plain`.replace(/  +/g, " "),
      java: v.java.join("\n"),
      libs: v.dossier,
    });
  }
  return g;
}

function plan({ evenement, fichiers = [], demandees = "", raison = "", jeuDemande = true }) {
  const construire = new Set();
  const jeu = new Set();
  const jeuPlus = new Set(); // versions dont les lancements en plus (jeuAussi) partent aussi
  let variantes = false;
  let coeur = false;
  const pourquoi = [];
  const representants = VERSIONS.filter((v) => v.representant).map((v) => v.id);
  const toutes = VERSIONS.map((v) => v.id);

  if (evenement === "workflow_dispatch") {
    const ids = demandees.trim() === "" || demandees.trim() === "tous" ? toutes : demandees.split(/[\s,]+/).filter(Boolean);
    const inconnues = ids.filter((id) => !toutes.includes(id));
    if (inconnues.length) throw new Error(`versions inconnues : ${inconnues.join(", ")} (connues : ${toutes.join(", ")})`);
    if (!raison.trim()) throw new Error("raison obligatoire pour un rebuild à la demande");
    ids.forEach((id) => construire.add(id));
    if (jeuDemande) ids.forEach((id) => { jeu.add(id); jeuPlus.add(id); });
    variantes = jeuDemande && ids.some((id) => representants.includes(id));
    coeur = ids.length === toutes.length;
    pourquoi.push(`Rebuild à la demande : ${raison.trim()}`);
  } else if (evenement === "push") {
    const deps = fichiers.filter((f) => touche(DEPENDANCES, f));
    if (deps.length) {
      toutes.forEach((id) => construire.add(id));
      coeur = true;
      pourquoi.push(`Dépendances modifiées sur main (${deps.slice(0, 5).join(", ")}${deps.length > 5 ? "…" : ""}) : tout est reconstruit pour remplir le cache Gradle.`);
    } else {
      pourquoi.push("Fusion sur main sans changement de dépendances : rien à reconstruire (la PR a déjà tout vérifié).");
    }
  } else {
    const communs = fichiers.filter((f) => touche(COMMUN, f));
    const outils = fichiers.filter((f) => touche(OUTILS_JEU, f));
    const touchees = versionsTouchees(fichiers);
    coeur = fichiers.some((f) => touche(COEUR, f));
    if (communs.length) {
      toutes.forEach((id) => construire.add(id));
      representants.forEach((id) => jeu.add(id));
      variantes = true;
      pourquoi.push(`Code commun modifié (${communs.slice(0, 5).join(", ")}${communs.length > 5 ? "…" : ""}) : les ${toutes.length} jars sont construits, une version par loader est lancée en jeu.`);
    }
    if (outils.length) {
      representants.forEach((id) => { construire.add(id); jeu.add(id); });
      variantes = true;
      pourquoi.push(`Outillage des tests en jeu modifié (${outils.slice(0, 3).join(", ")}) : une version par loader est lancée en jeu.`);
    }
    for (const [id, r] of touchees) {
      construire.add(id);
      jeu.add(id);
      jeuPlus.add(id);
      pourquoi.push(`${id} : ${r}/ modifié.`);
    }
    if (!construire.size && !coeur) pourquoi.push("Aucun fichier du mod modifié (docs, notes de version…) : rien à construire.");
  }
  // Ordre de versions.json, pour des listes stables.
  const ordre = (s) => toutes.filter((id) => s.has(id));
  return {
    construire: groupes(construire),
    versionsConstruites: ordre(construire),
    jeu: [
      ...ordre(jeu).map((id) => ({ version: id, jar: id, mc: "" })),
      ...VERSIONS.filter((v) => jeuPlus.has(v.id)).flatMap(lancementsEnPlus),
    ],
    variantes: variantes ? representants.filter((id) => jeu.has(id)) : [],
    coeur,
    pourquoi,
  };
}

function lireArgs(argv) {
  const a = { fichiers: null, base: null, versions: null, raison: "", sansJeu: false };
  for (let i = 0; i < argv.length; i++) {
    if (argv[i] === "--base") a.base = argv[++i];
    else if (argv[i] === "--versions") a.versions = argv[++i];
    else if (argv[i] === "--raison") a.raison = argv[++i];
    else if (argv[i] === "--sans-jeu") a.sansJeu = true;
    else if (argv[i] === "--fichiers") { a.fichiers = argv.slice(i + 1); break; }
    else throw new Error(`argument inconnu : ${argv[i]}`);
  }
  return a;
}

function resume(p, evenement) {
  const l = [`### Plan de la CI du mod (${evenement})`, ""];
  p.pourquoi.forEach((x) => l.push(`- ${x}`));
  l.push("", `**Construits** (${p.versionsConstruites.length}) : ${p.versionsConstruites.join(", ") || "aucun"}`);
  const normaux = p.jeu.filter((j) => !j.mc), plus = p.jeu.filter((j) => j.mc);
  l.push(`**En jeu** (${normaux.length}) : ${normaux.map((j) => j.version).join(", ") || "aucun"}${p.variantes.length ? ` ; variantes du scénario : ${p.variantes.join(", ")}` : ""}`);
  if (plus.length) l.push(`**En jeu, versions en plus** (${plus.length}, \`--mc\`) : ${plus.map((j) => `${j.version} (jar ${j.jar})`).join(", ")}`);
  l.push(`**Tests du cœur** : ${p.coeur ? "oui" : "non"}`);
  return l.join("\n");
}

try {
  const env = process.env;
  const a = lireArgs(process.argv.slice(2));
  let evenement = env.XPACK_EVENEMENT || "pull_request";
  let fichiers = a.fichiers;
  if (a.versions !== null) evenement = "workflow_dispatch";
  if (!fichiers && evenement !== "workflow_dispatch") {
    const base = a.base || env.XPACK_BASE;
    const tete = env.XPACK_TETE || "HEAD";
    if (!base || /^0+$/.test(base)) throw new Error("base inconnue : --base <commit> ou XPACK_BASE");
    fichiers = fichiersModifies(base, tete);
  }
  const p = plan({
    evenement,
    fichiers: fichiers ?? [],
    demandees: a.versions ?? env.XPACK_VERSIONS ?? "",
    raison: a.raison || env.XPACK_RAISON || "",
    jeuDemande: !(a.sansJeu || env.XPACK_JEU === "false"),
  });
  const texte = resume(p, evenement);
  console.log(texte);
  if (env.GITHUB_OUTPUT) {
    appendFileSync(env.GITHUB_OUTPUT, [
      // Matrice = valeurs stables seulement (groupe, nom) ; le reste (commande, JDK, dossiers) à part, lu par groupe.
      `construire=${JSON.stringify(p.construire.map((g) => ({ groupe: g.groupe, nom: g.nom })))}`,
      `details=${JSON.stringify(Object.fromEntries(p.construire.map((g) => [g.groupe, g])))}`,
      `jeu=${JSON.stringify(p.jeu)}`,
      `variantes=${JSON.stringify(p.variantes)}`,
      `coeur=${p.coeur}`,
      "",
    ].join("\n"));
  } else {
    console.log("\nJobs de construction :");
    p.construire.forEach((g) => console.log(`  [${g.groupe}] ${g.commande}  (dans ${g.dossier}, JDK ${g.java.replace(/\n/g, "+")})`));
  }
  if (env.GITHUB_STEP_SUMMARY) appendFileSync(env.GITHUB_STEP_SUMMARY, texte + "\n");
} catch (e) {
  console.error(`::error::${e.message}`);
  process.exit(1);
}
