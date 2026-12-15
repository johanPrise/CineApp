# 🎬 CineApp — Application Android de Découverte & Réseau Social Cinématographique

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)](https://developer.android.com/jetpack/compose)
[![Firebase](https://img.shields.io/badge/Backend-Firebase-orange.svg)](https://firebase.google.com/)
[![Room](https://img.shields.io/badge/Database-Room-lightgrey.svg)](https://developer.android.com/training/data-storage/room)
[![TMDB API](https://img.shields.io/badge/API-TMDB-01d277.svg)](https://www.themoviedb.org/)

**CineApp** est une application mobile Android moderne développée en **Kotlin** avec **Jetpack Compose**. Elle permet aux passionnés de cinéma d'explorer des milliers de films via l'API **TMDB**, de gérer leurs listes personnelles (favoris, films à voir, films vus), et de partager leurs avis et activités avec leurs amis grâce à une intégration **Firebase Auth & Firestore**.

---

## 📋 Table des Matières

- [✨ Fonctionnalités Principales](#-fonctionnalités-principales)
- [🏗️ Architecture & Choix Techniques](#️-architecture--choix-techniques)
- [🛠️ Stack Technique](#️-stack-technique)
- [🗄️ Modèle de Données & Stockage](#️-modèle-de-données--stockage)
- [📁 Structure du Projet](#-structure-du-projet)
- [⚙️ Installation & Configuration](#️-installation--configuration)
  - [1. Prérequis](#1-prérequis)
  - [2. Configuration TMDB API](#2-configuration-tmdb-api)
  - [3. Configuration Firebase](#3-configuration-firebase)
  - [4. Compilation & Lancement](#4-compilation--lancement)
- [🧪 Tests](#-tests)
- [🤝 Contribution & Auteurs](#-contribution--auteurs)

---

## ✨ Fonctionnalités Principales

### 🍿 Découverte & Exploration (TMDB)
- **Écran d'Accueil :** Consultation des films du moment, tendances de la semaine et sélections populaires.
- **Recherche Avancée :** Recherche rapide par titre de film avec suggestions et pagination.
- **Exploration par Genre :** Filtrage par catégories (Action, Drame, Comédie, Sci-Fi, etc.).
- **Fiche Détaillée du Film :**
  - Synopsis complet, note moyenne, année de sortie.
  - Bande-annonce (intégration YouTube / Lecteur vidéo).
  - Casting principal et galerie d'affiches HD.

### 👤 Compte & Authentification (Firebase Auth)
- Inscription et Connexion sécurisées par Email / Mot de passe.
- Réservation atomique du pseudo dans Firestore pour garantir son unicité (`usernames/{username}`).
- Gestion du profil utilisateur (changement de photo d'avatar, bio, statistiques de visionnage).

### 📚 Gestion Personnelle (Room Database Local)
- **Watchlist (À voir) :** Ajoutez les films que vous souhaitez découvrir plus tard.
- **Favoris :** Enregistrez vos films coup de cœur.
- **Films Vus (Watched) :** Marquez les films visionnés et conservez un historique précis.
- **Mode Hors-ligne :** Vos listes restent accessibles sans connexion Internet grâce au stockage Room local.

### 👥 Réseau Social Cinéma (Cloud Firestore)
- **Fil d'Actualité (Feed) :** Suivez les activités en temps réel de vos amis (films vus, notes et critiques attribuées).
- **Système d'Amis & Abonnements :** Recherchez d'autres passionnés et abonnez-vous à leur profil (Follow / Unfollow).
- **Consultation de Profils d'Amis :** Explorez la watchlist, les favoris et les avis publiés par vos amis.
- **Publication d'Avis :** Rédigez des critiques personnalisées et attribuez une note aux films.

---

## 🏗️ Architecture & Choix Techniques

Le projet suit les principes de la **Clean Architecture** et du patron **MVVM (Model-View-ViewModel)** recommandé par Google pour Android :

```
┌─────────────────────────────────────────────────────────┐
│                      UI Layer                           │
│  (Jetpack Compose Screens, ViewModels, SessionViewModel) │
└────────────────────────────┬────────────────────────────┘
                             │ StateFlow / Events
┌────────────────────────────▼────────────────────────────┐
│                    Domain & Model                       │
│    (User, Movie, Review, FeedItem, AppError Models)    │
└────────────────────────────▲────────────────────────────┘
                             │ Data Interfaces
┌────────────────────────────┴────────────────────────────┐
│                      Data Layer                         │
│  (Repositories, Room Database, Retrofit TMDB, Firestore)│
└─────────────────────────────────────────────────────────┘
```

### Concepts Clés :
- **Unidirectional Data Flow (UDF) :** Les composants UI observent des états immuables `StateFlow` exposés par les `ViewModel` et émettent des événements d'action.
- **Thread Safety & Mutex :** Synchronisation fine des opérations de profil et réservation de pseudos via des coroutines Kotlin et `Mutex`.
- **Injection de Dépendances Manuelle (DI) :** Architecture légère et performante utilisant `AppContainer` et `AppViewModelFactory` sans surcoût d'un framework externe.
- **Gestion Unifiée des Erreurs :** Typage strict des erreurs réseau et métier (`AppError.InvalidCredentials`, `AppError.NetworkError`, etc.).

---

## 🛠️ Stack Technique

| Catégorie | Technologie / Bibliothèque | Description |
|---|---|---|
| **Langage** | [Kotlin](https://kotlinlang.org/) | 100% Kotlin avec Coroutines & Flow |
| **Interface UI** | [Jetpack Compose](https://developer.android.com/jetpack/compose) | UI Déclarative avec Material 3 |
| **Navigation** | [Navigation Compose](https://developer.android.com/jetpack/compose/navigation) | Graph de navigation réactif |
| **Réseau** | [Retrofit](https://square.github.io/retrofit/) + [OkHttp](https://square.github.io/okhttp/) | Consommation de l'API TMDB REST |
| **Base de Données Locale** | [Room Database](https://developer.android.com/training/data-storage/room) | Stockage local SQLite des favoris & watchlist |
| **Back-end & Auth** | [Firebase Auth](https://firebase.google.com/docs/auth) | Authentification des utilisateurs |
| **Database Cloud** | [Cloud Firestore](https://firebase.google.com/docs/firestore) | Base de données NoSQL temps réel (profils, avis, feed social) |
| **Image Loading** | [Coil](https://coil-kt.github.io/coil/) | Chargement & mise en cache asynchrone des affiches |
| **Asynchronisme** | [Kotlin Coroutines & Flow](https://kotlinlang.org/docs/coroutines-overview.html) | Programmation réactive et multithreading |
| **Tests** | JUnit 4, Kotlinx Coroutines Test | Unit Testing des ViewModels et Repositories |

---

## 🗄️ Modèle de Données & Stockage

### Base de Données Locale (Room)
- **`MovieEntity` :** Stocke l'ID du film, le titre, l'affiche, le synopsis, la note et le type de liste (`FAVORITE`, `WATCHLIST`, `WATCHED`).

### Cloud Firestore (Firebase)
- **`users/{uid}` :** Profil de l'utilisateur (`username`, `username_lower`, `avatarUrl`, `bio`).
- **`usernames/{username}` :** Table de réservation d'unicité des pseudos (`uid`).
- **`users/{uid}/following/{targetUid}` & `followers/{targetUid}` :** Relations d'abonnement.
- **`reviews/{reviewId}` :** Critiques et notes publiées par les utilisateurs.
- **`users/{uid}/watched_movies/{movieId}` :** Historique de visionnage partagé.

---

## 📁 Structure du Projet

```text
fr.esgi.cineapp/
├── CineAppApplication.kt       # Application Android & Initialisation
├── MainActivity.kt             # Point d'entrée & hôte de Navigation
├── data/
│   ├── database/               # Room DB (AppDatabase, MovieDao, MovieEntity)
│   ├── mapper/                 # Mappers DTO -> Model
│   ├── remote/                 # Retrofit, TMDB API Service & Interceptors
│   └── repository/             # Implémentations Repositories (Auth, Movies, Social)
├── di/                         # Container d'Injection de Dépendances (AppContainer)
├── model/                      # Modèles du domaine (User, Movie, Review, AppError)
├── ui/
│   ├── auth/                   # Écrans Connexion & Inscription
│   ├── components/             # Composants Reutilisables Compose (Logo, Buttons, Cards)
│   ├── feed/                   # Écran du Fil d'actualité Social
│   ├── friends/                # Écran de Recherche & Gestion d'Amis
│   ├── navigation/             # AppNavigation & SessionViewModel
│   ├── profile/                # Profil Utilisateur & Profil Amis
│   ├── screens/                # Écrans Accueil, Recherche, Détails, Favoris, Watchlist
│   └── theme/                  # Thème Material 3 (Color, Type, Theme)
├── util/                       # Utilitaires (TMDB Image URLs)
└── viewmodel/                  # ViewModels dédiés aux fonctionnalités
```

---

## ⚙️ Installation & Configuration

### 1. Prérequis
- **Android Studio** (Version 2024.2 / Ladybug ou supérieure recommandée)
- **JDK 17** ou supérieur
- **Android SDK** API 26+ (Android 8.0+)

### 2. Configuration TMDB API
Pour afficher les films, vous avez besoin d'une clé d'API gratuite The Movie Database (TMDB) :
1. Créez un compte sur [TMDB](https://www.themoviedb.org/).
2. Obtenez votre **API Read Access Token** (v4) ou **API Key** (v3) dans les paramètres du compte.
3. Configurez votre clé d'API dans votre fichier `local.properties` ou dans vos variables de configuration :
   ```properties
   TMDB_API_KEY=votre_cle_api_tmdb_ici
   ```

### 3. Configuration Firebase
1. Créez un projet sur la [Console Firebase](https://console.firebase.google.com/).
2. Activez **Firebase Authentication** (fournisseur Adresse e-mail / Mot de passe).
3. Activez **Cloud Firestore**.
4. Téléchargez le fichier `google-services.json` généré par Firebase.
5. Placez le fichier `google-services.json` dans le dossier `/app` du projet Android.

### 4. Compilation & Lancement

Vous pouvez compiler et générer l'APK en ligne de commande :

```bash
# Compiler et lancer la vérification
./gradlew build

# Générer l'APK de Debug
./gradlew :app:assembleDebug
```

L'APK généré se trouvera dans : `app/build/outputs/apk/debug/app-debug.apk`.

---

## 🧪 Tests

Les tests automatisés actuels sont des tests JVM : ils couvrent la logique des ViewModels, repositories, pagination et intercepteurs réseau. Ils ne testent pas directement l’interface Compose, Room sur Android ni les échanges avec Firebase.

```bash
# Exécuter les tests unitaires
./gradlew :app:testDebugUnitTest

# Exécuter les tests unitaires et générer leur rapport de couverture
./gradlew :app:createDebugUnitTestCoverageReport
```

Le rapport couvre uniquement le code exécuté par les tests JVM; il ne mesure pas directement les écrans Android ni les intégrations Room/Firebase. Ces éléments doivent être vérifiés manuellement s’ils sont importants pour la démonstration.
La couverture mesure l’exécution du code, pas la qualité des assertions.

---

## 🤝 Contribution & Auteurs

Développé dans le cadre du projet **ESGI** (École Supérieure Génie Informatique).

- **Auteur :** Équipe CineApp ESGI
- **Licence :** Projet éducatif — Tous droits réservés.
