# ENGEMENLER — Android Network Toolkit

Application Android native en Kotlin + Jetpack Compose, thème sombre Liquid Glass / violet.

## Compilation sur GitHub

1. Crée un dépôt GitHub nommé `ENGEMENLER`.
2. Décompresse ce projet et envoie **tout le contenu** du dossier à la racine du dépôt.
3. Ouvre l'onglet **Actions**.
4. Lance `Build ENGEMENLER APK` (ou pousse un commit sur `main`).
5. À la fin du workflow, ouvre l'exécution réussie et télécharge l'artifact `ENGEMENLER-debug-apk`.
6. Décompresse l'artifact : `app-debug.apk` est l'APK de test.

Le workflow compile avec JDK 17 et Gradle 8.11.1. Pour une publication, crée ensuite une signature release privée (ne jamais publier le keystore ou ses mots de passe dans GitHub).

## Autorisations à accorder sur le téléphone

- Notifications : pour afficher la notification permanente de vitesse.
- Accès aux données d'utilisation : bouton dans Réglages Android ouvert par ENGEMENLER.
- Internet / état réseau : pour les mesures et la surveillance.

## Limites Android à connaître

- `NetworkStatsManager` peut retourner zéro tant que l'accès spécial aux statistiques n'a pas été autorisé. Les opérateurs, versions Android et fabricants peuvent différer dans les données accessibles.
- Les données quotidiennes historiques fines et le classement par application ne sont pas encore implémentés dans cette première base. L'écran expose les totaux par période.
- Android ne permet pas à une application normale d'écrire directement une vitesse personnalisée dans la barre d'état système. ENGEMENLER affiche donc le débit dans une notification persistante.
- Le test de vitesse actuel mesure le téléchargement et la latence de façon indicative. Il ne mesure pas encore l'upload.
- Le proxy est un prototype HTTP local sans authentification. Utilisation sur réseau de confiance uniquement. L'appareil client doit configurer manuellement le proxy. Certains téléphones ne permettent pas le proxy sur le partage mobile selon leur version / fabricant.
- Le proxy est arrêté si le processus Android est tué ; une version suivante devra l'héberger dans un service de premier plan dédié et gérer proprement son cycle de vie.

## Arborescence

- `app/src/main/java/.../MainActivity.kt` : interface, statistiques, test de débit.
- `SpeedMonitorService.kt` : notification de vitesse.
- `ProxyController.kt` : serveur proxy HTTP expérimental.
- `.github/workflows/android.yml` : compilation automatique.

## Sécurité

Le proxy n'a pas de mot de passe ni de chiffrement d'administration. Ne le démarre pas sur un Wi-Fi public et arrête-le après utilisation. Ce projet ne contourne pas les limites d'un forfait mobile et ne fournit pas d'accès Internet gratuit.
