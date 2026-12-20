# Fiche de culte – VH SIPIM 4

Application Android pour remplir la fiche de gestion de culte, sans internet :

- **Fiche du dimanche** : thème, prédication, présidence, 1er culte, 2e culte, Bloom, observations. Les totaux se calculent tout seuls (Bloom filles et Bloom garçons ne comptent pas dans le total enfants).
- **Envoi WhatsApp** du compte rendu, **PDF** de la fiche, **copie** du message.
- **Fiches enregistrées** : revoir, corriger ou supprimer une ancienne fiche.
- **Bilans** par trimestre et par année, **export Excel**.
- **Sauvegarde / restauration** : les fiches restent dans le téléphone ; la sauvegarde (fichier .json) permet de les récupérer sur un autre téléphone.

## Obtenir l'APK

Chaque envoi de code sur la branche `main` construit l'APK automatiquement (onglet **Actions**).
Quand c'est fini (coche verte, 3 à 5 minutes), l'APK est sur la page **Releases** du dépôt :
télécharge `FicheCulte-VH-SIPIM4.apk` depuis ton téléphone Android et ouvre-le pour l'installer
(Android demande d'autoriser l'installation depuis le navigateur ou l'application Fichiers).

Pour relancer une construction sans rien changer : onglet **Actions › Construire l'APK › Run workflow**.

## Mises à jour

Toutes les versions sont signées avec la même clé (`app/vhsipim4.keystore`) : une nouvelle version
s'installe par-dessus l'ancienne **sans perdre les fiches**. Ne supprime pas ce fichier.
Le mot de passe de la clé est écrit dans `app/build.gradle` : garde ce dépôt **privé**.

## Organisation

- `app/src/main/assets/www/` : l'application (page HTML, polices, bibliothèques PDF et Excel, tout hors ligne).
- `app/src/main/java/.../MainActivity.java` : l'écran Android qui affiche la page, enregistre les fichiers
  dans « Téléchargements / Fiche culte VH SIPIM 4 » et ouvre WhatsApp.
- `.github/workflows/build.yml` : construction automatique de l'APK.
