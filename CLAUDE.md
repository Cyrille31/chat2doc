# Chat2Doc — consignes pour Claude Code

Application Android (CGExcel, auteur Cyrille Gindre) qui reçoit un export WhatsApp
(partage « Exporter la discussion ») et produit un dossier navigable : documents Word
(.docx écrits à la main en OOXML), sous-dossiers Photos / Vidéos / Audio / Documents /
Contacts, et un état caché `.chat2doc/` pour les mises à jour cumulatives.

## Langue et style
- Répondre et commenter en **français**. Textes de l'interface en français (`res/values/strings.xml`).
- L'utilisateur n'est pas développeur Android : expliquer simplement ce qui a changé et comment tester sur le téléphone (Galaxy S23).

## Licence et cartouche (obligatoire)
- Licence MIT + « BAL 1.0 — Bonne Action License » (`LICENSE`, `BAL.md`, ne pas modifier).
- Partout où la licence est mentionnée hors LICENSE (README, écran « À propos », cartouche en tête de chaque fichier source), ajouter :
  « En échange, une seule chose vous est demandée, sur l'honneur : faire une bonne action chaque jour. Aider un voisin, sourire à un inconnu, ramasser un papier… c'est vous qui voyez. »
- Cartouche en tête de chaque fichier source : CGExcel, Cyrille Gindre, © 2026, version, licence.

## Technique
- Java (pas Kotlin), minSdk 26, compile/targetSdk 35, AGP 8.7.3, Gradle 8.14.3, JDK 17.
- Dépendances : `androidx.core:core` (FileProvider) et `junit` pour les tests. Ne pas en ajouter sans raison.
- `app/src/main/java/fr/cgexcel/chat2doc/core/` : moteur **sans dépendance Android** (ChatParser, ChatMerge, Converter, DocxWriter, Archive, LinkPreviewFetcher…), testable en JVM pur.
- `MainActivity`, `Library` (accès au dossier via DocumentsContract / SAF), `AndroidImageProcessor` : partie Android.
- Le .docx doit rester conforme au schéma OOXML (ordre des éléments : `spacing` avant `ind` avant `jc`, etc.) : sinon Word sur Android affiche « contenu illisible ».
- Fusion des exports (`ChatMerge.mergeChronological`) : chaque export plus récent fait foi sur la période qu'il couvre ; les messages plus anciens sont conservés ; les médias déjà connus sont gardés si le nouvel export est « sans les médias ».
- `Converter.FORMAT_VERSION` : l'augmenter quand le rendu Word change, pour forcer la réécriture des documents existants.
- Découpage du Word : aucun / par année / automatique (regroupement d'années ≤ X Mo, 20 par défaut). Noms de fichiers commençant par l'année : `2025 - Titre.docx`, `2023-2024 - Titre.docx`.

## À chaque modification
1. Lancer les tests : `./gradlew testDebugUnitTest` puis `./gradlew assembleDebug`.
2. Augmenter `versionCode` et `versionName` dans `app/build.gradle`.
3. Mettre à jour le README si le comportement visible change.
4. GitHub Actions (`.github/workflows/build.yml`) construit l'APK (artefact « Chat2Doc-apk ») et publie une Release publique `vX.Y.Z` dès qu'un nouveau `versionName` arrive sur `main`.
5. Une fois les tests et la construction réussis, pousser directement sur `main` (sauf contre-ordre de l'utilisateur).
6. Vérifier ensuite que la Release de la nouvelle version existe et contient bien l'APK (ne pas pousser d'étiquette à la main).

## Limites connues (ne pas promettre l'inverse)
- WhatsApp n'exporte pas les réactions (émojis sous les messages), ni les aperçus de liens (reconstruits en option via Internet), ni le message auquel on répond (citation).
- WhatsApp peut limiter l'export aux messages récents ; limite non publiée et variable (10 000 avec médias / 40 000 sans souvent cités, mais nettement dépassés sur le téléphone de l'utilisateur) : ne pas la présenter comme certaine. Pas de choix de période.
- Word sur Android ne suit pas les liens vers les fichiers voisins : les pièces jointes s'ouvrent depuis la fiche de la discussion dans l'appli.
