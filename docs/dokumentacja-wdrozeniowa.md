# Dokumentacja wdrożeniowa {#dokumentacja_wdrozeniowa}

## Wymagania
| Element | Wymaganie |
|---|---|
| System | Linux, docelowo Ubuntu 26.04.1 LTS |
| Java | JDK/JRE **21 lub nowszy** |
| Biblioteki systemowe | te, których wymaga JavaFX 21 (GTK 3, OpenGL/Mesa, środowisko graficzne X11 lub Wayland) |
| Miejsce na dane | kilka MB na bazę oraz miejsce na obrazki użytkownika |
| Sieć | niepotrzebna w działaniu aplikacji |

## Pozyskanie aplikacji
Aplikacja to jeden plik `FishQuizFrontend-1.0-SNAPSHOT.jar` zawierający komponenty JavaFX.
Należy użyć jara **zbudowanego na Linuksie**: jar zbudowany na Windows nie uruchomi się, bo zawiera natywne
biblioteki JavaFX tylko dla systemu budującego. Gotowy jar pod Linuksa tworzy CI (GitHub Actions, zadanie *Build*)
i zapisuje jako artefakt **`fishquiz-linux-jar`**.

Samodzielne zbudowanie (JDK 21, `JAVA_HOME` ustawione na niego):
```bash
./mvnw -B verify      # kompilacja, testy, jar w target/
```

## Instalacja i uruchomienie
```bash
# 1. Java 21 (przykład dla Ubuntu)
sudo apt update && sudo apt install openjdk-21-jre

# 2. Aplikacja: skopiuj jar np. do ~/fishquiz/ i uruchom
java -jar ~/fishquiz/FishQuizFrontend-1.0-SNAPSHOT.jar
```
Pierwsze uruchomienie tworzy katalog `~/.fishquiz/` z bazą `database.db`, katalogiem `images/` i `backups/`.
Nie ma instalatora ani wpisu w menu aplikacji; skrót można dodać ręcznie plikiem `.desktop` wskazującym
na polecenie `java -jar …`.

Opcja `-Dfishquiz.home=/inna/ścieżka` przenosi dane do wskazanego katalogu, np.
`java -Dfishquiz.home=/srv/fishquiz -jar FishQuizFrontend-1.0-SNAPSHOT.jar`.

## Dane, kopie i przywracanie
| Ścieżka | Zawartość |
|---|---|
| `~/.fishquiz/database.db` | baza SQLite (fiszki, zestawy, quizy, stan powtórek) |
| `~/.fishquiz/images/` | obrazki (nazwy UUID) |
| `~/.fishquiz/backups/` | `database-RRRR-MM-DD.db`, jedna kopia dziennie przy pierwszym starcie, 7 ostatnich |

- **Kopia zapasowa:** skopiuj cały `~/.fishquiz/` przy zamkniętej aplikacji.
- **Przywrócenie:** zamknij aplikację i skopiuj wybrany plik z `backups/` jako `database.db`
  (obrazki odtwórz z kopii katalogu `images/` lub z eksportu CSV).
- **Aktualizacja:** podmień jar; dane w `~/.fishquiz/` zostają. Aplikacja nie ma mechanizmu migracji schematu
  poza przeniesieniem starych tabel zestawów fiszek, więc przed aktualizacją zrób kopię katalogu.
- **Odinstalowanie:** usuń jar; dane użytkownika zostają w `~/.fishquiz/`, dopóki ich nie skasujesz.

## Logi i diagnostyka
Logi trafiają na konsolę (poziom INFO, z datą); ORMLite pokazuje tylko ostrzeżenia. Uruchomienie z terminala
pokazuje je na bieżąco. Użytkownik widzi błędy w oknach dialogowych. Gdy nie da się otworzyć bazy,
aplikacja kończy się komunikatem przy starcie.

## Weryfikacja trybu offline
Przeszukanie kodu źródłowego nie wykazało kodu sieciowego (brak `java.net`, adresów URL, gniazd),
a aplikacja nie wysyła żadnych danych. Karta projektu wymaga dodatkowo testu manualnego w środowisku
bez sieci. Procedura: odłącz sieć (`nmcli networking off` lub tryb samolotowy), uruchom aplikację, przejdź
ścieżki: dodanie fiszki z obrazkiem, powtórka, quiz, import i eksport CSV, zamknięcie i ponowne uruchomienie.

## Stan weryfikacji na platformie docelowej
Build i testy (JUnit oraz E2E na wirtualnym ekranie) przechodzą w CI na Ubuntu (`ubuntu-latest`) i lokalnie
na Windows. **Uruchomienie z interfejsem na Ubuntu 26.04.1 LTS oraz test manualny offline należy wykonać
i odnotować przed oddaniem** (pola do uzupełnienia):

| Data | Wersja jara | System | Wynik uruchomienia | Wynik testu offline |
|---|---|---|---|---|
| | | | | |

## Znane ograniczenia
- Brak instalatora, pakietu `.deb` i ikony; uruchomienie wymaga zainstalowanej Javy 21.
- Jeden użytkownik: aplikacja nie ma kont ani synchronizacji.
- Obraz uruchomieniowy `jlink` (`./mvnw javafx:jlink`) jest skonfigurowany, ale nieprzetestowany.
