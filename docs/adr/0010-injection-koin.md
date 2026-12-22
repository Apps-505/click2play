# 0010. Injection de dépendances avec Koin

- Statut : Acceptée
- Date : 2026-12-22
- Remplace en partie : [0001](0001-architecture-en-couches-et-hilt.md) (injection de dépendances avec Hilt) et [0008](0008-mises-a-jour-groupees.md) (version de Kotlin limitée par Hilt)

## Contexte

Les règles communes des projets Apps-505 retiennent **Koin** pour l'injection de dépendances, comme papayo-reloaded : il fonctionne en Kotlin Multiplatform et aligne les deux projets. Hilt imposait en plus de garder Kotlin à la version dont il sait lire les métadonnées (2.4.x, ADR 0008), alors que papayo-reloaded est en 2.5.

L'architecture en couches de l'ADR 0001 reste valable ; seule la partie « Hilt » est remplacée.

## Décision

- Injection avec **Koin 4.2.2** (BOM `io.insert-koin:koin-bom`), versions alignées avec papayo-reloaded : `koin-android`, `koin-compose-viewmodel`, et `koin-test` pour les tests.
- Déclaration par le **DSL Koin** (`single`, `factory`, `viewModel`, `singleOf`, `viewModelOf`), sans génération de code.
- Modules rangés là où étaient les modules Hilt : `coroutinesModule` (`core/di`), `databaseModule` et `repositoryModule` (`data/di`), `mediaModule` (`media/di`), `widgetModule` (`widget`), `viewModelModule` (`feature/di`). La liste complète est `appModules` (`di/AppModules.kt`), chargée par `Click2PlayApplication`.
- Les qualificateurs `@IoDispatcher`, `@DefaultDispatcher` et `@ApplicationScope` deviennent des qualificateurs typés : `named<IoDispatcher>()`, etc.
- Mêmes durées de vie qu'avec Hilt : `single` pour les anciens `@Singleton`, `factory` pour le reste (`PreviewPlayer`, DAO, dispatchers).
- ViewModels obtenus par `koinViewModel()` dans les écrans et `by viewModel()` dans `WidgetConfigActivity` ; le `SavedStateHandle` (arguments de navigation, extras de l'activité) est fourni par Koin.
- Le widget Glance et son récepteur, qui ne sont pas injectables, implémentent `KoinComponent` (à la place des `@EntryPoint`) ; `PlaybackService` utilise `by inject()`.
- Le câblage est vérifié par un test unitaire (`KoinModulesTest`, `verify()`), pour compenser l'absence de vérification à la compilation.

## Conséquences

- Plus de génération de code pour l'injection : compilation plus simple, KSP ne sert plus qu'à Room. Kotlin n'est plus limité par Hilt et peut suivre papayo-reloaded (montée en 2.5 dans une PR suivante).
- Une définition manquante n'est plus détectée à la compilation mais par `KoinModulesTest` (ou, à défaut, au lancement).
- Les ViewModels se testent toujours avec des doublures en mémoire, sans Koin.
- Écarté : Koin Annotations (vérification à la compilation, mais KSP en plus et écart avec papayo-reloaded) ; rester sur Hilt (contraire aux règles communes, bloque Kotlin).
