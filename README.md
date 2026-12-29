<p align="center">
  <img src="docs/logo/chat2doc-banniere.png" alt="Chat2Doc" width="640">
</p>

# Chat2Doc

**Chat2Doc** transforme une discussion WhatsApp exportée en **document Word** mis en page,
accompagné de tous ses médias rangés dans des sous-dossiers : de quoi conserver, imprimer ou
transmettre l'histoire d'un groupe familial, d'une association ou d'un chantier.

Application Android, libre et gratuite, sans publicité : tout le traitement se fait sur le
téléphone, et rien de vos discussions n'est envoyé sur Internet.

<p align="center">
  <img src="docs/apercu-document.png" alt="Aperçu d'un document produit par Chat2Doc" width="900">
</p>

## Ce que produit Chat2Doc

Dans le **dossier de sauvegarde** choisi sur le téléphone (par exemple `Documents/Chat2Doc`), un
dossier par discussion, que l'on parcourt et ouvre directement :

```
Famille/
├── 2023-2024 - Famille.docx   ← la discussion mise en page (découpée selon la taille choisie)
├── 2025 - Famille.docx
├── Photos/                    ← photos et autocollants, en taille d'origine
├── Videos/
├── Audio/                     ← messages vocaux et fichiers audio
├── Documents/                 ← PDF, Word, Excel…
├── Contacts/                  ← cartes de visite (.vcf)
└── Texte original/            ← les fichiers texte bruts fournis par WhatsApp
```

Le document Word comporte :

- une **page de garde** : nom de la discussion, période couverte, nombre de messages, de photos,
  de vidéos…, et la liste des participants avec leur nombre de messages ;
- un **titre par mois et par jour**, qui alimente le volet de navigation de Word
  (*Affichage → Volet de navigation*) : on retrouve une date en un clic, même sur des années
  d'échanges ;
- une **couleur par participant** et l'heure de chaque message, comme dans WhatsApp ;
- les **photos insérées dans le fil**, à leur place ; un clic sur une photo ouvre l'original ;
- une **image de chaque vidéo** (ou GIF), avec un bouton de lecture : un clic ouvre la vidéo ;
- des **liens** vers les vidéos, messages vocaux et documents, qui s'ouvrent depuis le document ;
- les adresses web rendues cliquables et, si vous le souhaitez, **l'aperçu des liens** comme dans
  WhatsApp : vignette, titre et nom du site (ou titre et chaîne pour une vidéo YouTube) ;
- les messages supprimés ou modifiés signalés, et les médias manquants indiqués.

> Gardez le document Word **dans son dossier**, à côté des sous-dossiers : les liens sont relatifs.
> On peut déplacer ou copier le dossier entier (clé USB, disque, Drive…) sans rien casser.

## Utilisation

1. Dans WhatsApp, ouvrez la discussion à conserver.
2. Menu **⋮ → Plus → Exporter la discussion → Joindre les médias**.
3. Dans la liste des applications, choisissez **Chat2Doc**.
4. La première fois, Chat2Doc demande le **dossier de sauvegarde** (par exemple
   `Documents/Chat2Doc`, à créer dans le sélecteur).
5. Une fois la conversion terminée (« Archive enregistrée ») : **Ouvrir le document Word** ou le
   **Partager**.

Pendant la création des documents Word, l'écran affiche le **nom du fichier en cours** et **combien il
en reste** (« Document 2 sur 5 — encore 3 à créer ensuite ») ; les documents inchangés ne sont pas comptés.

L'écran d'accueil propose aussi **Convertir un export WhatsApp (.zip)…** pour un export enregistré
au lieu d'être partagé, et liste les **discussions enregistrées**. Le bouton **Réglages** donne
accès au dossier de sauvegarde, à la taille des photos, au découpage du document et à la licence.

### Discussions protégées : à lire avant de retirer la protection

Quand une discussion est protégée (« Confidentialité avancée de la discussion » ou « Discussion
restreinte »), WhatsApp **bloque son export** : Chat2Doc ne peut pas l'enregistrer.

Dans les versions récentes de WhatsApp, l'ancienne « Confidentialité avancée » est
[remplacée par la « Discussion restreinte »](https://faq.whatsapp.com/715385484388016/?lang=fr).
Une fois l'ancienne protection retirée, seule la nouvelle est proposée, et elle peut rendre la
discussion **inaccessible depuis un PC** (WhatsApp Web ou Windows), pour tous les participants.

- Si le PC vous est utile et que vous tenez à l'ancienne protection : **ne la retirez pas**.
- Sinon : prévenez le groupe, retirez la protection, exportez avec les médias, puis décidez s'il
  faut activer la « Discussion restreinte ».

Les discussions déjà enregistrées dans Chat2Doc ne sont pas touchées. Un rappel figure sur l'écran
d'accueil de l'appli.

### Un historique qui se complète

Chaque discussion a son propre dossier, **complété à chaque nouvel export** :

- les messages déjà connus ne sont pas dupliqués, les nouveaux s'ajoutent, les nouveaux médias
  rejoignent les sous-dossiers ;
- chaque nouvel export fait foi sur la période qu'il couvre : un message supprimé ou modifié dans
  WhatsApp l'est aussi dans l'archive, tandis que les messages plus anciens que l'export (sortis de la
  fenêtre de WhatsApp) restent conservés ;
- les aperçus de liens déjà obtenus sont réutilisés, et seuls les documents Word dont le contenu a
  changé sont réécrits : une mise à jour est beaucoup plus rapide qu'une première conversion ;
- en exportant régulièrement, on conserve **l'historique complet, photos comprises**, même si WhatsApp
  n'exporte un jour plus que les messages récents ou si des photos sont effacées du téléphone.

L'écran d'accueil liste les **discussions enregistrées**, avec la période couverte, le nombre de
messages et la date de la dernière mise à jour ; toucher une discussion ouvre son document Word
(ou propose de choisir parmi ses documents).

Toucher une discussion ouvre sa **fiche** : ses documents Word, et la liste de ses **pièces jointes**
(PDF, vidéos, messages vocaux, contacts…), classées par type **dans l'ordre de la discussion**, avec le
mois en intertitre ; elles s'ouvrent d'un toucher dans l'application adaptée du téléphone. Toucher un
document Word l'ouvre et réduit la liste aux pièces jointes de ce document. C'est utile car Word sur Android ne sait pas suivre les liens vers ces fichiers (sur PC,
les liens du document fonctionnent normalement).

Chaque dossier de discussion contient aussi un petit sous-dossier caché `.chat2doc` (index des
médias, aperçus des liens, découpage des documents) : quelques dizaines de Ko, indispensables aux mises
à jour suivantes, à conserver avec le reste.

### Fusion d'exports (discussions très longues)

Pour une très longue discussion, WhatsApp n'exporte parfois que les messages récents. La limite n'est pas
publiée et varie selon les téléphones : on lit souvent 10 000 messages avec les médias et 40 000 sans,
mais des exports avec médias bien plus longs ont été constatés.

Le bon réflexe : **vérifier que le premier message du document est bien le début de la discussion**
(l'appli le rappelle à la première conversion d'une très longue discussion). S'il en manque, exportez-la
aussi **sans les médias** et partagez-la avec Chat2Doc : les messages anciens (sans photos) et récents
(avec photos) sont réunis.

### Découpage du document Word

Dans **Réglages → Découpage du document Word** :

- **Un seul document** ;
- **Un document par année** ;
- **Automatique** (par défaut) : les années consécutives sont regroupées tant que le document
  reste sous la taille choisie (20 Mo par défaut). Les fichiers portent le nom des années couvertes,
  en tête pour rester lisibles même tronqués : `2023-2024 - Famille.docx`, `2025 - Famille.docx`…
  Une année qui dépasse à elle seule la taille a son propre document, simplement plus gros.

Chaque document a sa page de garde et cite les autres. Lors d'une mise à jour, seuls les documents
dont le contenu a changé sont réécrits.

### Réactions (émojis sous les messages)

WhatsApp n'inclut pas les réactions (👍, ❤️… ajoutés sous un message) dans ses exports : elles ne
peuvent donc pas apparaître dans le document. Les émojis écrits dans le texte des messages sont,
eux, bien conservés.

### Médias « omis » mais présents

Un export « sans les médias » remplace les photos par « Médias omis » et perd aussi leur légende. Si un
export précédent les contenait, Chat2Doc garde la photo **et** son texte.

Par sécurité, un fichier qu'aucun export ne rattache à un message n'est pas perdu : s'il y en a autant
que de « Médias omis » le jour inscrit dans leur nom, ils sont replacés dans l'ordre, avec la mention
« média replacé d'après sa date » ; sinon ils sont montrés à la fin de la journée.

### Photos HD en double

WhatsApp exporte une photo HD en deux fichiers, dans deux messages. Chat2Doc compare les images envoyées
par la même personne dans la même minute : quand c'est la même photo en deux définitions, le document
montre la version légère, avec un lien **« Voir en haute définition »**. Les deux fichiers restent dans
`Photos`, et deux photos différentes sont toujours montrées toutes les deux.

### Réponses à un message

WhatsApp n'indique pas dans ses exports à quel message on répond : seul le texte de la réponse
apparaît dans le document, sans le rappel du message d'origine.

### Aperçus des liens

WhatsApp n'inclut pas les aperçus des liens dans l'export : le fichier texte ne contient que les
adresses. Si la discussion contient des liens, Chat2Doc indique leur nombre et une **estimation de
la durée** nécessaire, puis propose d'aller chercher les aperçus sur Internet (titre, image, nom du
site). On peut refuser, ou en cours de route toucher **« Ignorer les aperçus restants »** : la
conversion se poursuit avec les aperçus déjà obtenus. Les liens restent cliquables dans tous les cas.

Le réglage *Photos dans le document Word* fixe la taille des photos insérées dans le document
(800 px, 1280 px ou taille d'origine) ; les originaux sont de toute façon conservés dans le
dossier `Photos`.

### Formats reconnus

- exports Android et iPhone ;
- WhatsApp réglé en français, anglais, espagnol, allemand, italien, portugais ou néerlandais ;
- dates jour/mois ou mois/jour : l'ordre est déduit de l'ensemble du fichier.

### Limites

- WhatsApp peut limiter l'export aux messages récents, surtout avec les médias. Pour les groupes très
  anciens, le début de la discussion peut manquer : voir *Fusion d'exports*.
- Seuls les médias encore présents sur le téléphone qui exporte sont inclus. Les fichiers cités mais
  absents sont signalés dans le document.
- Chat2Doc ne peut pas lire directement les conversations de WhatsApp : Android l'interdit, et
  c'est très bien ainsi. Il part toujours de l'export officiel.

## Installation

Chat2Doc n'est pas (encore) sur le Play Store. Pour l'installer :

1. Téléchargez le fichier `Chat2Doc-x.y-….apk` depuis la page
   [**Releases**](../../releases) du dépôt (ou, pour la toute dernière version de travail, depuis
   l'onglet [**Actions**](../../actions) → dernière exécution réussie → *Artifacts*).
2. Ouvrez-le sur le téléphone ; Android demande d'autoriser l'installation d'applications depuis
   cette source (navigateur ou gestionnaire de fichiers) : acceptez pour cette fois.

Android 8.0 ou plus récent.

> **Passage à la version 1.9.5 ou suivante depuis une version plus ancienne** : la signature de l'appli a
> changé (clé privée au lieu de la clé de test). Android demande de désinstaller l'ancienne version une
> seule fois. Les discussions enregistrées restent dans leur dossier : il suffit de choisir à nouveau le
> même dossier de sauvegarde, puis de refaire les réglages.

## Compilation

Le projet s'ouvre tel quel dans **Android Studio** (*File → Open*, dossier du dépôt).

En ligne de commande (JDK 17 et SDK Android installés) :

```bash
./gradlew testDebugUnitTest   # tests du moteur de conversion
./gradlew assembleDebug       # APK dans app/build/outputs/apk/debug/
```

Sur GitHub, chaque envoi déclenche la construction automatique (fichier
`.github/workflows/build.yml`) ; chaque nouveau numéro de version (`versionName`) arrivé sur `main`
publie automatiquement une *Release* avec l'APK.

### Version signée pour le Play Store

Les APK « debug » sont signés avec une clé de test commune, versionnée dans le dépôt, pour que
chaque nouvelle version s'installe par-dessus la précédente. Pour une publication, créez votre
propre clé **et ne la versionnez jamais** :

```bash
keytool -genkeypair -v -keystore chat2doc-release.jks -alias chat2doc \
        -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 chat2doc-release.jks > cle.txt
```

puis, dans *Settings → Secrets and variables → Actions* du dépôt, créez les secrets
`CHAT2DOC_KEYSTORE_BASE64` (contenu de `cle.txt`), `CHAT2DOC_KEYSTORE_PASSWORD`,
`CHAT2DOC_KEY_ALIAS` et `CHAT2DOC_KEY_PASSWORD`. Les *Releases* contiendront alors l'APK
« release » signé avec cette clé, à la place de l'APK « debug ».

### Organisation du code

| Dossier | Rôle |
|---|---|
| `app/src/main/java/fr/cgexcel/chat2doc/core/` | Moteur de conversion en Java pur, sans dépendance à Android : analyse de l'export (`ChatParser`), rangement des médias et archive (`Converter`, `Zips`), écriture du document Word au format Office Open XML (`DocxWriter`). |
| `app/src/main/java/fr/cgexcel/chat2doc/` | Application Android : réception du partage, interface, dossier de sauvegarde (`Library`), préparation des photos (`AndroidImageProcessor`). |
| `app/src/test/` | Tests unitaires du moteur. |
| `docs/logo/` | Logo (SVG et PNG) et bannière. |

Le document Word est écrit directement, sans bibliothèque externe : l'application reste légère.

## Confidentialité

Chat2Doc n'accède ni aux contacts ni au reste du stockage : les fichiers lui sont confiés par le
menu de partage, et il n'écrit que dans le dossier de sauvegarde que vous lui avez désigné. Sa seule
permission est l'accès à
Internet, utilisé **uniquement** pour les aperçus des liens, et seulement si vous l'acceptez : il
consulte alors les pages concernées, comme le ferait un navigateur, sans rien envoyer de vos
discussions. Rien ne quitte le téléphone sans votre action.

Chat2Doc n'est ni affilié à WhatsApp ni approuvé par WhatsApp ou Meta. WhatsApp est une marque de
WhatsApp LLC.

## Licence

Ce logiciel est publié sous [licence MIT](LICENSE) : utilisation, copie, modification et
redistribution libres, y compris en usage professionnel.

Il est accompagné de la **BAL 1.0 — [Bonne Action License](BAL.md)** : en échange, une seule chose
vous est demandée, sur l'honneur : **faire une bonne action chaque jour**. Aider un voisin, sourire à
un inconnu, ramasser un papier… c'est vous qui voyez. Ce vœu n'est pas une condition juridique : ne
pas le tenir ne vous retire aucun droit.

© 2026 Cyrille — CGExcel
