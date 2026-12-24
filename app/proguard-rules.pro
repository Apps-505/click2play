# Règles R8 spécifiques à Click2Play.
# Room, Koin, Glance et Compose fournissent leurs propres règles consommateur.

# Glance dessine les widgets dans une tâche WorkManager, qui crée son InputMerger par réflexion.
# Les règles de WorkManager 2.7 gardent la classe mais pas son constructeur : sans lui, la tâche échoue
# et les widgets restent sur l'image de chargement. Vérifié par le module releasetest.
-keepclassmembers class * extends androidx.work.InputMerger {
    public <init>();
}
