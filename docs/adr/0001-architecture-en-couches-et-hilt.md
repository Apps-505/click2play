# 0001. Architecture en couches et injection de dépendances avec Hilt

- Statut : Remplacée en partie par [0010](0010-injection-koin.md) (injection de dépendances)
- Date : 2026-12-20

## Contexte

L'application doit rester facile à tester et à faire évoluer (nouvelles sources de données, nouveaux écrans), tout en restant un seul module Gradle pour l'instant.

## Décision

- Trois couches, conformes au guide d'architecture Android : `feature`/`ui` (Compose + ViewModel), `domain` (modèles, interfaces de dépôts, règles pures), `data` (Room, fichiers). Le code audio bas niveau est isolé dans `media`.
- Les ViewModels ne dépendent que des interfaces du domaine.
- Injection de dépendances avec **Hilt** (recommandation officielle de Google, vérification à la compilation).
- Glance et le récepteur du widget, qui ne sont pas injectables, passent par des `@EntryPoint`.

## Conséquences

- Les ViewModels se testent avec des doublures en mémoire (ex. `FakeAudioLibraryRepository`).
- Les paquets peuvent devenir des modules Gradle sans réécriture.
- Coût : génération de code (KSP) et un peu de configuration Hilt.
- Écarté : injection manuelle (plus simple au début, mais plus de code à maintenir) ; Koin (résolution à l'exécution, erreurs découvertes plus tard).
