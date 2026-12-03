# Cahier

## Compte orphelin (non corrigé pour l'instant)

Scénario : `createUserWithEmailAndPassword` réussit, puis la transaction Firestore
(réservation du pseudo + création du profil `users/{uid}`) échoue, **et** le rollback
(`FirebaseUser.delete()`) échoue lui aussi (ex. hors ligne). Le compte Firebase Auth
reste alors créé **sans profil** :
- la connexion renvoie `AppError.ProfileMissing` (et `auth.signOut()`),
- une nouvelle inscription avec le même e-mail renvoie `AppError.UserCollision`,
- l'e-mail reste bloqué.

Ce qui est fait maintenant : l'échec du rollback n'est **plus avalé**, il est loggué
(`Log.e("FirebaseAuthRepository", "Rollback échoué : compte orphelin <uid> sans profil", …)`).

Ce qui n'est **pas** corrigé (à venir) : la vraie solution sera un écran
**« terminer l'inscription »** qui permet à un utilisateur dont le compte Auth existe
mais sans profil de recréer son profil (`users/{uid}` + `usernames/{username}`)
sans recréer le compte Auth.
