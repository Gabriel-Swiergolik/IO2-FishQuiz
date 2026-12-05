package pl.pcz.io2.fishquizfrontend;

import javafx.application.Application;

/**
 * Punkt wejścia aplikacji (klasa główna dla {@code ./mvnw javafx:run}, uruchomień w IDE
 * oraz wynikowego pliku JAR).
 *
 */
public class AppLauncher {

    /**
     * Uruchamia środowisko uruchomieniowe JavaFX z główną klasą {@link FishQuizApp}.
     *
     * @param args argumenty wiersza poleceń przekazywane do aplikacji JavaFX
     */
    public static void main(String[] args) {
        Application.launch(FishQuizApp.class, args);
    }
}