/**
 * Warstwa połączenia z lokalną bazą SQLite i plikami danych użytkownika.
 *
 * <p>Zawiera statyczny {@code DatabaseManager} (połączenie ORMLite, tworzenie tabel, migracja starych tabel), {@code AppPaths} (katalog {@code ~/.fishquiz}: baza, obrazy, kopie zapasowe), {@code DatabaseBackup} (dzienna kopia zapasowa bazy, zostaje 7 najnowszych) oraz persistery dat dla ORMLite.
 */
package pl.pcz.io2.fishquizdb;
