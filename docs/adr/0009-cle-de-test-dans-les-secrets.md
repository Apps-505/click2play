# 0009. Clé de signature de test rangée dans les Secrets GitHub

- Statut : Acceptée
- Date : 2026-12-22

## Contexte

L'ADR 0006 prévoyait de remplacer la clé de test si le dépôt devenait public. La clé de test était enregistrée dans le dépôt (`app/debug.keystore`). Le dépôt est désormais public : n'importe qui peut récupérer cette clé et signer un APK qu'Android accepterait comme mise à jour des versions de test installées.

## Décision

- Nouvelle clé de test, commune aux applis d'Apps-505, rangée dans les **secrets de l'organisation** : `DEBUG_KEYSTORE_BASE64` (fichier encodé en base64) et `DEBUG_KEYSTORE_PASSWORD`. Alias : `androiddebugkey`.
- Elle est générée par le workflow « Générer la clé de signature de test » du repo `Apps-505/standards`, qui l'enregistre directement dans les secrets sans jamais l'afficher.
- La CI décode la clé dans un dossier temporaire et la passe à Gradle par la variable `DEBUG_KEYSTORE_PATH`.
- Sur `main` et pour une release, l'absence de la clé fait échouer la CI. Sur une pull request (Dependabot n'a pas accès aux secrets), la clé de debug générée par la machine est utilisée.
- L'ancienne clé est retirée du dépôt. Elle reste visible dans l'historique Git mais ne sert plus.

## Conséquences

- Changement de clé : les versions de test déjà installées doivent être **désinstallées une fois** avant d'installer la nouvelle version, ce qui efface leurs données (sons importés, widgets à reconfigurer). Décision validée par le propriétaire.
- Les APK des pull requests ne s'installent pas par-dessus une version de `main` : seuls les APK de `main` et des releases le font.
- La clé n'existe que dans les secrets GitHub, sans copie. Si elle est supprimée, il faut en générer une nouvelle (même workflow, option « Remplacer ») et désinstaller encore une fois. Acceptable pour une clé de test ; la clé de publication, elle, devra être sauvegardée hors de GitHub.
- Alternative écartée : la rotation de clé d'Android (APK Signature Scheme v3), plus complexe, alors que l'ancienne clé est publique.
