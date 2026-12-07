# Dokumentacja wdrożeniowa {#dokumentacja_wdrozeniowa}

## 1. Wprowadzenie {#wdrozenie_wprowadzenie}

Niniejszy dokument opisuje kompletny proces przygotowania środowiska, instalacji, pierwszego uruchomienia,
wariantów uruchamiania, konfiguracji, archiwizacji danych, aktualizacji, odinstalowania oraz budowania paczek
wydaniowych (release) aplikacji **FishQuiz (System Fiszek)** w wersji **1.0.0**.

### Odbiorcy dokumentu
| Odbiorca | Zakres przydatnych rozdziałów |
|---|---|
| **Użytkownik końcowy (Ubuntu / Linux)** | Rozdziały 2–3, 6–8, 10–11, 14 |
| **Administrator / prowadzący zajęcia** | Rozdziały 2–11, 13–15 |
| **Deweloper / osoba wydająca wersję** | Rozdziały 4–5, 8–9, 12–16 |

### Konwencje zapisu
- Ścieżka `~` oznacza katalog domowy bieżącego użytkownika (np. `/home/jan` na Linuksie).
- Polecenia poprzedzone `sudo` wymagają uprawnień administratora.
- Nazwy plików w przykładach odpowiadają wersji `1.0.0` z pliku `pom.xml`.

---

## 2. Przegląd wdrożenia i architektura uruchomieniowa {#wdrozenie_przeglad}

**FishQuiz** jest samodzielną aplikacją desktopową (GUI) działającą **w 100% offline**. System nie wymaga
serwera aplikacyjnego, zewnętrznej bazy danych ani połączenia z Internetem — wszystkie dane są zapisywane
lokalnie w katalogu użytkownika.

```text
+-----------------------------------------------------------------------+
| Proces systemu Linux (brak usług w tle, brak otwartych portów sieci)  |
|                                                                       |
|  [ Launcher: /opt/fishquiz/bin/FishQuiz ]  lub  [ java -jar ...jar ]  |
|             |                                                         |
|             v                                                         |
|  [ JVM 21 (wbudowany jlink lub systemowy JRE 21) ]                    |
|    +-- JavaFX 21 (GTK 3 + OpenGL/Mesa lub renderer programowy sw)     |
|    +-- Logika biznesowa + ORMLite 6.1 + sqlite-jdbc 3.46.0.0          |
|             |                                                         |
|             v  (odczyt/zapis lokalny)                                 |
|  [ ~/.fishquiz/ ] (lub katalog z -Dfishquiz.home=...)                 |
|    +-- database.db          (baza SQLite)                             |
|    +-- images/<uuid>.<ext>  (kopie obrazków fiszek i pytań)           |
|    +-- backups/database-RRRR-MM-DD.db (do 7 kopii dobowych)           |
+-----------------------------------------------------------------------+
```

### Dostępne warianty dystrybucji
Projekt dostarcza cztery sposoby wdrożenia aplikacji na docelowym systemie **Linux (`amd64` / `x86_64`)**:

| Wariant | Artefakt | Wbudowana Java | Wymaga `sudo` | Skrót w menu i `fishquiz` w PATH | Kiedy wybrać |
|---|---|---|---|---|---|
| **A. Instalator `.deb`** *(zalecany)* | `fishquiz_1.0.0_amd64.deb` (~56 MB) | Tak (`jlink`) | Tak | Tak | Docelowe wdrożenie na Ubuntu / Debianie dla użytkownika końcowego |
| **B. Archiwum przenośne `.tar.gz`** | `FishQuiz-1.0.0-linux-x64.tar.gz` (~59 MB) | Tak (`jlink`) | Nie | Opcjonalnie (ręcznie) | Brak uprawnień administratora, instalacja w katalogu domowym lub na pendrive |
| **C. Uruchamialny fat-JAR** | `FishQuizFrontend-1.0.0.jar` (~23 MB) | Nie (wymaga JRE 21) | Nie | Opcjonalnie (ręcznie) | Środowiska z zainstalowaną Javą 21 (np. pracownie komputerowe) |
| **D. Ze źródeł (Maven)** | Repozytorium Git + `mvnw` | Nie (wymaga JDK 21) | Nie | Nie | Prace deweloperskie, testy automatyczne, budowanie własnych paczek |

> **Ważne:** Aplikacja zawiera natywne biblioteki JavaFX specyficzne dla systemu operacyjnego. Fat-JAR
> zbudowany na systemie Windows zawiera natywne biblioteki `.dll` i **nie uruchomi się na Linuksie**.
> Do uruchomienia na Linuksie należy użyć paczek lub pliku JAR zbudowanych na Linuksie (z GitHub Releases / CI
> albo z `packaging/linux/build-release.sh`).

---

## 3. Wymagania systemowe i sprzętowe {#wdrozenie_wymagania}

| Zasób / Element | Wymaganie minimalne | Zalecenie |
|---|---|---|
| **System operacyjny** | Linux `x86_64` (`amd64`) z GTK 3 | **Ubuntu 26.04.1 LTS** (platforma docelowa karty projektu); działa też na Ubuntu 22.04+ / Debian 12+ |
| **Procesor** | 64-bitowy `x86_64` (2 rdzenie) | Dowolny współczesny procesor `x86_64` |
| **Pamięć RAM** | 512 MB wolnej pamięci | 1 GB+ |
| **Miejsce na dysku** | ~90 MB na zainstalowany pakiet `.deb` (lub ~25 MB na sam JAR) + ~5 MB na bazę | 200 MB+ wolnego miejsca (z zapasem na obrazy użytkownika i kopie zapasowe) |
| **Środowisko graficzne** | Serwer wyświetlania X11 (lub XWayland pod Waylandem) | Sesja graficzna Ubuntu Desktop (X11 lub Wayland) |
| **Sieć** | **Niewymagana** | Aplikacja działa całkowicie w trybie offline |
| **Uprawnienia** | Zwykłe konto użytkownika z prawem zapisu do `~` | `sudo` wymagane wyłącznie przy instalacji/aktualizacji pakietu `.deb` |

---

## 4. Zależności {#wdrozenie_zaleznosci}

### 4.1 Zależności systemowe (Linux)
Biblioteki wymagane przez warstwę graficzną JavaFX 21 (Glass / GTK 3 / Prism OpenGL):

| Pakiet Ubuntu/Debian | Rola | Jak jest dostarczany |
|---|---|---|
| `libgtk-3-0t64` *(Ubuntu 24.04+/26.04)* lub `libgtk-3-0` | Natywne okna, dialogi wyboru plików, czcionki | Deklarowane w `Depends` pakietu `.deb` |
| `libgl1`, `libgl1-mesa-dri` | Akceleracja sprzętowa / programowy OpenGL (Mesa) dla JavaFX Prism | Deklarowane w `Depends` pakietu `.deb` |
| `libxtst6`, `libxxf86vm1`, `libx11-6`, `libxext6`, `libxi6`, `libxrender1` | Rozszerzenia X11 wymagane przez okienka AWT/JavaFX | Deklarowane w `Depends` pakietu `.deb` |
| `libc6` | Standardowa biblioteka C (`glibc`) | System bazowy Ubuntu |
| `xdg-utils` | Rejestracja wpisu `.desktop` w menu aplikacji podczas instalacji `.deb` | Deklarowane w `Depends` pakietu `.deb` |
| Fonty systemowe (np. `fonts-dejavu-core`) | Czytelne renderowanie polskich znaków w interfejsie | Standardowo w Ubuntu Desktop (w środowisku minimalnym warto doinstalować) |

### 4.2 Środowisko uruchomieniowe Java
- **Warianty A (`.deb`) i B (`.tar.gz`)** nie wymagają instalacji Javy w systemie — zawierają dedykowane,
  odchudzone środowisko uruchomieniowe utworzone przez `jlink` (ok. 60 MB), obejmujące moduły:
  `java.base`, `java.datatransfer`, `java.desktop`, `java.logging`, `java.naming`, `java.prefs`,
  `java.scripting`, `java.security.sasl`, `java.sql`, `java.sql.rowset`, `java.transaction.xa`,
  `java.xml`, `jdk.crypto.ec`, `jdk.jfr`, `jdk.localedata` (z lokalizacjami `pl`, `en`), `jdk.unsupported`.
- **Wariant C (fat-JAR)** wymaga zainstalowanego **JRE lub JDK w wersji 21 lub nowszej**.
- **Wariant D (budowanie ze źródeł)** wymaga **JDK 21 lub nowszego** (`maven-enforcer-plugin` blokuje starsze wersje
  komunikatem `FishQuiz wymaga JDK 21 lub nowszego. Ustaw JAVA_HOME na katalog JDK 21.`).

### 4.3 Zależności aplikacyjne Java (Maven `pom.xml`)
Wszystkie poniższe biblioteki są dołączane do wynikowego pliku `FishQuizFrontend-1.0.0.jar` przez `maven-shade-plugin`:

| Artefakt (`groupId:artifactId`) | Wersja | Zastosowanie |
|---|---|---|
| `org.openjfx:javafx-controls` | `21.0.6` | Kontrolki GUI JavaFX (`TableView`, `TabPane`, `Alert`, itp.) + moduły `javafx-graphics` i `javafx-base` wraz z natywnymi bibliotekami `.so`/`.dll` |
| `org.openjfx:javafx-fxml` | `21.0.6` | Ładowanie deklaratywnych widoków `.fxml` |
| `org.controlsfx:controlsfx` | `11.2.1` | Rozszerzenia kontrolek JavaFX |
| `org.kordamp.ikonli:ikonli-javafx` | `12.3.1` | Obsługa ikon w interfejsie JavaFX (+ `ikonli-core:12.3.1`) |
| `org.xerial:sqlite-jdbc` | `3.46.0.0` | Sterownik JDBC i natywny silnik SQLite (osadzony w JAR) |
| `com.j256.ormlite:ormlite-jdbc` | `6.1` | Mapowanie obiektowo-relacyjne encji (`Flashcard`, `FlashcardSet`, `Quiz`, `QuizQuestion`) |
| `org.slf4j:slf4j-api` | `2.0.12` | Fasada logowania (przypięta jawnie, aby nadpisać starsze `1.7.x` ciągnięte przez `sqlite-jdbc`) |
| `org.slf4j:slf4j-simple` | `2.0.12` | Implementacja logowania na konsolę konfigurowana przez `simplelogger.properties` |

### 4.4 Zależności testowe i narzędzia budowania (poza paczką produkcyjną)
- **Testy (`scope=test`, nie trafiają do paczek):** `junit-jupiter-api` / `junit-jupiter-engine` `5.12.1`,
  `testfx-core` / `testfx-junit5` `4.0.18`, `openjfx-monocle` `21.0.2`.
- **Narzędzia budowania release'u na Linuksie:**
  - JDK 21+ (z narzędziami `javac`, `jdeps`, `jlink`, `jpackage`),
  - Maven Wrapper `./mvnw` (Maven `3.8.5`, nie wymaga osobnej instalacji Mavena),
  - pakiety systemowe: `dpkg-deb` (z pakietu `dpkg`), `fakeroot`, `binutils` (`strip`/`objcopy`), `tar`, `sha256sum`,
  - opcjonalnie: **Doxygen** (np. `1.18.0`) do wygenerowania dokumentacji technicznej HTML.

---

## 5. Przygotowanie środowiska {#wdrozenie_srodowisko}

### 5.1 Docelowy system Ubuntu 26.04.1 LTS — komputer użytkownika końcowego
- **Dla pakietu `.deb` (Wariant A):** nie trzeba nic instalować wcześniej — `apt` automatycznie pobierze
  ewentualne brakujące biblioteki graficzne z repozytoriów Ubuntu (przy pierwszym kroku instalacji). Jeśli komputer
  ma pracować od razu w środowisku bez Internetu, zainstaluj zależności systemowe z wyprzedzeniem (kiedy sieć jest
  jeszcze dostępna) lub przygotuj lokalną pamięć podręczną pakietów:
  ```bash
  sudo apt update
  sudo apt install -y libgtk-3-0t64 libgl1 libgl1-mesa-dri libxtst6 libxxf86vm1 xdg-utils
  ```
- **Dla wersji przenośnej `.tar.gz` (Wariant B):** upewnij się, że powyższe biblioteki systemowe są obecne
  (w standardowej instalacji Ubuntu Desktop są już zainstalowane).
- **Dla pliku fat-JAR (Wariant C):** oprócz bibliotek graficznych zainstaluj środowisko JRE 21:
  ```bash
  sudo apt update
  sudo apt install -y openjdk-21-jre
  java -version   # powinno pokazać wersję 21.x
  ```

### 5.2 Środowisko do budowania ze źródeł i tworzenia paczek release'owych (Linux)
```bash
# 1. Instalacja JDK 21 oraz narzędzi do budowy paczek .deb
sudo apt update
sudo apt install -y openjdk-21-jdk dpkg-dev fakeroot binutils git

# 2. Opcjonalnie: Doxygen do generowania dokumentacji HTML
sudo apt install -y doxygen

# 3. Ustawienie JAVA_HOME (jeśli w systemie jest więcej niż jedna wersja Javy)
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export PATH="$JAVA_HOME/bin:$PATH"

# 4. Weryfikacja dostępności narzędzi
java -version
jpackage --version
dpkg-deb --version
```
Jeśli w systemie zainstalowano kilka wersji Javy, możesz przełączyć domyślną poleceniem `sudo update-alternatives --config java`.

### 5.3 Środowisko deweloperskie na Windows i w WSL2
Na Windows aplikację można kompilować, testować i uruchamiać dewelopersko (wymaga JDK 21):
```powershell
# PowerShell (podmień ścieżkę na katalog swojego JDK 21)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
.\mvnw.cmd -B verify
.\mvnw.cmd clean javafx:run
```
Aby z poziomu Windows zbudować i zweryfikować natywne paczki linuksowe (`.deb`, `.tar.gz`, linuksowy fat-JAR),
można użyć **WSL2 (Ubuntu 26.04)**:
1. W WSL zainstaluj JDK 21 (np. przez `apt` lub rozpakuj tarball Eclipse Temurin 21 do `~/.local/jdk-21`) oraz `dpkg-dev`, `fakeroot`, `binutils`.
2. Skopiuj lub sklonuj repozytorium do systemu plików Linuksa (np. `~/IO2-FishQuiz`) — budowanie w natywnym systemie plików Linuksa jest wielokrotnie szybsze niż przez `/mnt/c/...`.
3. Uruchom `./packaging/linux/build-release.sh`.

---

## 6. Instalacja {#wdrozenie_instalacja}

### 6.1 Pobranie i weryfikacja integralności artefaktów
Pobierz pliki wydania z zakładki **Releases** repozytorium (lub artefakt `fishquiz-linux-release` / `fishquiz-linux-jar`
z GitHub Actions) i zweryfikuj sumy kontrolne SHA-256:

```bash
cd ~/Pobrane   # katalog z pobranymi plikami
sha256sum -c SHA256SUMS
```
Oczekiwany wynik dla wybranych plików to `OK` (brak komunikatu o niezgodności sum).

---

### 6.2 Wariant A: Instalacja z pakietu `.deb` (zalecana)

1. Zainstaluj pakiet poleceniem `apt` (ważne: użyj `./` przed nazwą pliku, aby `apt` rozwiązał ewentualne
   brakujące zależności systemowe):
   ```bash
   sudo apt update
   sudo apt install ./fishquiz_1.0.0_amd64.deb
   ```
   *(W środowisku bez dostępu do sieci można użyć `sudo dpkg -i fishquiz_1.0.0_amd64.deb`, zakładając że zależności
   z rozdziału 4.1 są już obecne w systemie).*

2. Zweryfikuj instalację:
   ```bash
   dpkg -s fishquiz
   which fishquiz
   ```
   Powinno zostać zwrócone `Status: install ok installed` oraz ścieżka `/usr/bin/fishquiz`.

#### Rozmieszczenie plików po instalacji `.deb`
| Ścieżka | Zawartość / Rola |
|---|---|
| `/opt/fishquiz/bin/FishQuiz` | Natywny program uruchomieniowy |
| `/opt/fishquiz/lib/app/FishQuizFrontend-1.0.0.jar` | Kod aplikacji i biblioteki |
| `/opt/fishquiz/lib/app/FishQuiz.cfg` | Plik konfiguracyjny launchera (parametry JVM) |
| `/opt/fishquiz/lib/runtime/` | Wbudowane środowisko uruchomieniowe Java 21 (`jlink`) |
| `/opt/fishquiz/lib/FishQuiz.png` | Ikona aplikacji |
| `/opt/fishquiz/lib/fishquiz-FishQuiz.desktop` | Wpis menu pulpitu rejestrowany przez `postinst` (`xdg-desktop-menu`) |
| `/usr/bin/fishquiz` | Dowiązanie symboliczne do `/opt/fishquiz/bin/FishQuiz` tworzone przez `postinst` |

---

### 6.3 Wariant B: Instalacja przenośna z archiwum `.tar.gz` (bez `sudo`)

1. Rozpakuj archiwum do wybranego katalogu użytkownika (np. `~/Applications`):
   ```bash
   mkdir -p ~/Applications
   tar -xzf FishQuiz-1.0.0-linux-x64.tar.gz -C ~/Applications
   ```
2. Sprawdź uruchomienie:
   ```bash
   ~/Applications/FishQuiz/bin/FishQuiz
   ```
3. *(Opcjonalnie)* Dodaj skrót do menu aplikacji użytkownika w `~/.local/share/applications/fishquiz.desktop`:
   ```ini
   [Desktop Entry]
   Type=Application
   Name=FishQuiz
   Comment=System Fiszek - nauka z fiszek i quizow (offline)
   Exec=/home/TWOJ_UZYTKOWNIK/Applications/FishQuiz/bin/FishQuiz
   Icon=/home/TWOJ_UZYTKOWNIK/Applications/FishQuiz/lib/FishQuiz.png
   Categories=Education;
   Terminal=false
   ```
   Zaktualizuj bazę wpisów menu:
   ```bash
   chmod +x ~/.local/share/applications/fishquiz.desktop
   update-desktop-database ~/.local/share/applications/
   ```

---

### 6.4 Wariant C: Wdrożenie z pliku fat-JAR (wymaga JRE 21)

1. Upewnij się, że używasz pliku `FishQuizFrontend-1.0.0.jar` zbudowanego **na Linuksie** i że `java -version` wskazuje na Javę 21+.
2. Skopiuj plik do docelowego katalogu:
   ```bash
   mkdir -p ~/fishquiz
   cp FishQuizFrontend-1.0.0.jar ~/fishquiz/
   ```
3. Uruchom:
   ```bash
   java -jar ~/fishquiz/FishQuizFrontend-1.0.0.jar
   ```
4. *(Opcjonalnie)* Możesz utworzyć plik `~/.local/share/applications/fishquiz.desktop` ze wskazaniem:
   `Exec=java -jar /home/TWOJ_UZYTKOWNIK/fishquiz/FishQuizFrontend-1.0.0.jar`.

---

### 6.5 Wariant D: Uruchomienie ze źródeł (środowisko deweloperskie)

```bash
git clone https://github.com/Gabriel-Swiergolik/IO2-FishQuiz.git
cd IO2-FishQuiz
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64   # jeśli nie jest ustawione
./mvnw -B verify                                    # kompilacja, testy (189) i budowa JAR-a
./mvnw clean javafx:run                             # uruchomienie aplikacji GUI
```

---

## 7. Pierwsze uruchomienie {#wdrozenie_pierwszy_start}

### Co dzieje się automatycznie przy pierwszym starcie
Po wywołaniu `AppLauncher.main()` → `FishQuizApp.start()` aplikacja wykonuje kolejno:
1. **Obsługa nieprzechwyconych wyjątków:** rejestruje handler `ErrorDialogs.installUncaughtExceptionHandler()`.
2. **Migracja ze starszej lokalizacji (`AppPaths.migrateLegacyData`):** jeśli w docelowym katalogu danych
   (`~/.fishquiz/`) **nie istnieje** jeszcze plik `database.db`, a w bieżącym katalogu roboczym znajduje się starszy
   plik `./database.db`, aplikacja kopiuje katalog `./images/` (jeśli istnieje) oraz `./database.db` do `~/.fishquiz/`.
   Oryginały w katalogu roboczym nie są usuwane.
3. **Dobowa kopia zapasowa (`DatabaseBackup.backupIfNeeded`):** jeśli plik bazy istnieje i nie utworzono jeszcze
   kopii z dzisiejszą datą, zapisuje ją w `~/.fishquiz/backups/database-RRRR-MM-DD.db` i utrzymuje maksymalnie
   **7 najnowszych** kopii.
4. **Inicjalizacja bazy SQLite (`DatabaseManager.init`):**
   - tworzy katalog `~/.fishquiz/` (jeśli nie istnieje),
   - otwiera plik `~/.fishquiz/database.db` (tworząc go przy pierwszym uruchomieniu),
   - jeśli wykryje dawny schemat ze starszej wersji (`quiz_flashcards` / `quizzes`), migruje tabele do
     `flashcard_set_items` i `flashcard_sets`,
   - tworzy brakujące tabele (`flashcards`, `flashcard_sets`, `flashcard_set_items`, `quizzes`, `quiz_questions`).
   Gdyby bazy nie dało się otworzyć, aplikacja wyświetla okno błędu *„Nie udało się otworzyć lokalnej bazy danych”*
   i zamyka się.
5. **Rozpakowanie natywnych bibliotek JavaFX:** przy pierwszym uruchomieniu z fat-JAR (również wewnątrz `.deb` i `.tar.gz`)
   JavaFX rozpakowuje swoje biblioteki natywne `.so` do pamięci podręcznej w `~/.openjfx/cache/21.0.6/`.
   Kolejne uruchomienia korzystają z tej pamięci podręcznej i startują szybciej.
6. **Załadowanie interfejsu:** tworzy `AppContext`, wczytuje `main-view.fxml`, ustawia ikonę i tytuł okna
   *„System Fiszek - Zespół IO_2”* (minimalny rozmiar okna: 760×560, domyślny: 800×600) i wyświetla okno z pięcioma zakładkami.

### Lista kontrolna poprawnego pierwszego startu
- [ ] Okno **System Fiszek - Zespół IO_2** otwiera się bez okien błędów, widoczne są zakładki: *Dodawanie fiszek*, *Przeglądanie*, *Powtórka fiszek*, *Quizy*, *Rozwiązywanie quizu*.
- [ ] W katalogu `~/.fishquiz/` powstał plik `database.db` (ok. 32 KB).
- [ ] Po dodaniu przykładowej fiszki z obrazkiem `.png`, zamknięciu aplikacji i ponownym uruchomieniu fiszka i obrazek są widoczne w zakładce *Przeglądanie*, a w `~/.fishquiz/images/` pojawił się plik obrazu o nazwie UUID.
- [ ] W katalogu `~/.fishquiz/backups/` (po drugim starcie lub gdy baza już istniała przed startem) pojawia się plik `database-RRRR-MM-DD.db`.

### Przykładowe logi poprawnego startu i zamknięcia (w terminalu)
```text
2026-12-07 16:30:37 INFO DatabaseManager - Połączono z bazą danych: /home/jan/.fishquiz/database.db
...
2026-12-07 16:35:10 INFO DatabaseManager - Zamknięto połączenie z bazą danych
```

---

## 8. Warianty uruchomienia {#wdrozenie_warianty_uruchomienia}

> **Uwaga dotycząca przekazywania opcji `-D` do launchera `FishQuiz` (`.deb` i `.tar.gz`):**
> Natywny program `/opt/fishquiz/bin/FishQuiz` (wygenerowany przez `jpackage`) przekazuje argumenty wiersza
> poleceń do metody `main(String[] args)` aplikacji, a **nie** do maszyny JVM. Aby przekazać opcje `-D...`
> (np. `-Dfishquiz.home=...` lub `-Dprism.order=sw`) przy użyciu launchera natywnego, użyj zmiennej środowiskowej
> `JDK_JAVA_OPTIONS` albo dopisz je do pliku `FishQuiz.cfg` (rozdział 9). Dla wariantu `java -jar` opcje `-D`
> podaje się bezpośrednio przed `-jar`.

### 8.1 Standardowe uruchomienie (menu pulpitu / terminal)
- Z menu aplikacji systemu Ubuntu: kategoria **Edukacja** → **FishQuiz**.
- Z terminala (po instalacji `.deb`):
  ```bash
  fishquiz
  ```
- Z terminala (wersja przenośna `.tar.gz`):
  ```bash
  ~/Applications/FishQuiz/bin/FishQuiz
  ```
- Z terminala (fat-JAR):
  ```bash
  java -jar ~/fishquiz/FishQuizFrontend-1.0.0.jar
  ```

### 8.2 Własny katalog danych (`-Dfishquiz.home`)
Pozwala trzymać dane w innym miejscu (np. na nośniku USB, w katalogu wspólnym albo jako osobny profil testowy bez ruszania głównej bazy w `~/.fishquiz/`):

```bash
# Launcher natywny (.deb / .tar.gz)
JDK_JAVA_OPTIONS="-Dfishquiz.home=/media/jan/USB/fishquiz-dane" fishquiz

# Fat-JAR
java -Dfishquiz.home=/tmp/fishquiz-test -jar ~/fishquiz/FishQuizFrontend-1.0.0.jar

# Ze źródeł (Maven)
./mvnw javafx:run -Djavafx.args="" -Dfishquiz.home=/tmp/fishquiz-test
```
*(Alternatywnie dla `./mvnw`, parametr można przekazać przez `MAVEN_OPTS="-Dfishquiz.home=..."` lub `JDK_JAVA_OPTIONS`).*

### 8.3 Renderowanie programowe (maszyny wirtualne, brak sterowników GPU)
Gdy w maszynie wirtualnej (VirtualBox, VMware, QEMU) okno jest czarne, migocze lub występują błędy OpenGL/Prism,
wymuś programowy potok graficzny JavaFX (`-Dprism.order=sw`):

```bash
# Launcher natywny
JDK_JAVA_OPTIONS="-Dprism.order=sw" fishquiz

# Fat-JAR
java -Dprism.order=sw -jar ~/fishquiz/FishQuizFrontend-1.0.0.jar
```

### 8.4 Wymuszenie X11/XWayland pod sesją Wayland
Domyślnie w Ubuntu Desktop aktywny może być Wayland, pod którym JavaFX korzysta z warstwy XWayland. Jeśli pojawią się problemy z fokusowaniem okien lub dialogami wyboru plików, wymuś backend X11 dla GTK:

```bash
GDK_BACKEND=x11 fishquiz
```

### 8.5 Skalowanie na ekranach o wysokiej rozdzielczości (HiDPI)
```bash
# Ręczne ustawienie skali interfejsu (np. 150% lub 200%)
JDK_JAVA_OPTIONS="-Dglass.gtk.uiScale=1.5" fishquiz
```
lub dla fat-JAR:
```bash
java -Dglass.gtk.uiScale=2.0 -jar ~/fishquiz/FishQuizFrontend-1.0.0.jar
```

### 8.6 Uruchomienie z pełnym logowaniem i zapisem logów do pliku
Logi aplikacji (`slf4j-simple`) domyślnie trafiają na standardowe wyjście błędów (`stderr`) z poziomem `INFO`.
Aby zapisać je do pliku (np. do analizy błędu) lub włączyć poziom `DEBUG`:

```bash
# Zapis standardowych logów do pliku (i jednoczesny podgląd na ekranie)
fishquiz 2>&1 | tee ~/fishquiz-debug.log

# Podniesienie poziomu szczegółowości logów do DEBUG
JDK_JAVA_OPTIONS="-Dorg.slf4j.simpleLogger.defaultLogLevel=debug" fishquiz 2>&1 | tee ~/fishquiz-debug.log
```

### 8.7 Uruchomienie w izolacji od sieci (weryfikacja offline)
- **Z całkowitym wyłączeniem sieci w systemie:**
  ```bash
  nmcli networking off
  fishquiz
  # po testach: nmcli networking on
  ```
- **W odizolowanej przestrzeni nazw sieciowych Linuksa (bez wyłączania sieci w całym systemie):**
  ```bash
  unshare -rn fishquiz
  ```
  *(W niektórych konfiguracjach kernela Ubuntu unprivileged user namespaces wymagają `unshare -Urn`; z perspektywy aplikacji proces nie ma wówczas żadnych interfejsów sieciowych poza loopbackiem).*

### 8.8 Sama inicjalizacja lub migracja bazy danych z CLI (bez GUI)
Klasa `DatabaseManager` posiada metodę `main`, która tworzy katalog danych, otwiera bazę (tworząc tabele lub
migrując starsze tabele zestawów) i zamyka połączenie bez otwierania okna:

```bash
# Z użyciem wbudowanego środowiska z pakietu .deb
JDK_JAVA_OPTIONS="-Dfishquiz.home=/tmp/baza-test" \
  /opt/fishquiz/lib/runtime/bin/java \
  -cp /opt/fishquiz/lib/app/FishQuizFrontend-1.0.0.jar \
  pl.pcz.io2.fishquizdb.DatabaseManager

# Z fat-JAR i systemową Javą 21
java -Dfishquiz.home=/tmp/baza-test -cp ~/fishquiz/FishQuizFrontend-1.0.0.jar pl.pcz.io2.fishquizdb.DatabaseManager
```

### 8.9 Uruchomienie w WSL2 (WSLg) i dewelopersko na Windows
- **WSL2 (Ubuntu 26.04 z aktywnym WSLg):**
  Wersja `.tar.gz` lub zainstalowana z `.deb` uruchomi okno przez wbudowany serwer graficzny WSLg (`DISPLAY=:0`).
  Jeśli `DISPLAY` nie jest ustawiony w powłoce nieinteraktywnej, wyeksportuj go:
  ```bash
  export DISPLAY=:0
  JDK_JAVA_OPTIONS="-Dprism.order=sw" ~/Applications/FishQuiz/bin/FishQuiz
  ```
- **Windows (tryb deweloperski):**
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
  .\mvnw.cmd clean javafx:run
  # lub bezpośrednio zbudowany na Windows fat-JAR:
  & "$env:JAVA_HOME\bin\java.exe" -jar .\target\FishQuizFrontend-1.0.0.jar
  ```

---

## 9. Konfiguracja {#wdrozenie_konfiguracja}

### 9.1 Właściwości systemowe JVM i zmienne środowiskowe

| Klucz | Typ | Domyślna wartość | Opis i zastosowanie |
|---|---|---|---|
| `fishquiz.home` | Właściwość JVM (`-D`) | `~/.fishquiz` | Katalog główny bazy `database.db`, obrazów `images/` i kopii `backups/` |
| `file.encoding` | Właściwość JVM (`-D`) | `UTF-8` *(ustawione w `FishQuiz.cfg`)* | Kodowanie znaków dla operacji I/O |
| `prism.order` | Właściwość JVM (`-D`) | `es2,sw` (domyślne JavaFX) | Kolejność rendererów JavaFX; ustaw `sw` przy błędach GPU/VM |
| `glass.gtk.uiScale` | Właściwość JVM (`-D`) | Auto (systemowe DPI) | Ręczne skalowanie UI na ekranach HiDPI (np. `1.5`, `2.0`) |
| `org.slf4j.simpleLogger.defaultLogLevel` | Właściwość JVM (`-D`) | `info` *(z `simplelogger.properties`)* | Poziom logowania (`error`, `warn`, `info`, `debug`, `trace`) |
| `org.slf4j.simpleLogger.logFile` | Właściwość JVM (`-D`) | `System.err` | Ścieżka pliku logów, np. `/tmp/fishquiz.log` |
| `JDK_JAVA_OPTIONS` | Zmienna środowiskowa | *(brak)* | Opcje JVM odczytywane przez launcher `.deb`/`.tar.gz` i `java` |
| `GDK_BACKEND` | Zmienna środowiskowa | *(auto)* | Ustaw `x11`, aby wymusić XWayland pod Waylandem |
| `JAVA_HOME` | Zmienna środowiskowa | *(brak)* | Wymagane przy budowaniu (`mvnw` / `build-release.sh`) na JDK 21+ |

### 9.2 Stała konfiguracja launchera (`FishQuiz.cfg`)
Dla instalacji `.deb` plik leży w `/opt/fishquiz/lib/app/FishQuiz.cfg` (w `.tar.gz` w `FishQuiz/lib/app/FishQuiz.cfg`).
Domyślna zawartość generowana podczas budowania:
```ini
[Application]
app.classpath=$APPDIR/FishQuizFrontend-1.0.0.jar
app.mainclass=pl.pcz.io2.fishquizfrontend.AppLauncher

[JavaOptions]
java-options=-Djpackage.app-version=1.0.0
java-options=-Dfile.encoding=UTF-8
```
Aby na stałe wymusić np. niestandardową ścieżkę danych lub renderer programowy dla wszystkich użytkowników maszyny,
można dopisać pod `[JavaOptions]` kolejną linię `java-options=-Dprism.order=sw` (wymaga `sudo` w przypadku `/opt/fishquiz/`).

### 9.3 Wbudowana konfiguracja logowania (`simplelogger.properties`)
Wewnątrz JAR-a znajduje się plik `simplelogger.properties`:
- poziom domyślny: `info`,
- znacznik czasu: `yyyy-MM-dd HH:mm:ss`,
- skrócone nazwy loggerów (`showShortLogName=true`, bez nazwy wątku),
- logi `com.j256.ormlite` ograniczone do `warn` (wyciszają komunikaty `CREATE TABLE` przy każdym starcie).

---

## 10. Dane użytkownika, kopie zapasowe i przenoszenie {#wdrozenie_dane_kopie}

| Ścieżka | Zawartość | Uwagi |
|---|---|---|
| `~/.fishquiz/database.db` | Baza SQLite (fiszki, zestawy fiszek, quizy, pytania, stan powtórek) | Tworzona automatycznie przy starcie |
| `~/.fishquiz/images/` | Kopie obrazków (`png`, `jpg`, `jpeg`, `gif`, `bmp`, do 20 MB) pod nazwami UUID | W bazie zapisana jest tylko nazwa pliku |
| `~/.fishquiz/backups/` | Automatyczne kopie samej bazy: `database-RRRR-MM-DD.db` | Jedna kopia dziennie przy pierwszym starcie; zachowywanych jest 7 ostatnich |

### Ręczna pełna kopia zapasowa
Automatyczna kopia w `backups/` obejmuje wyłącznie plik `database.db`, **nie** kopiuje katalogu `images/`.
Aby wykonać pełną kopię przed aktualizacją lub zmianą systemu:
1. **Zamknij aplikację** (unikniesz niespójności pliku SQLite).
2. Zarchiwizuj cały katalog danych:
   ```bash
   tar -czf ~/fishquiz-backup-$(date +%F).tar.gz -C ~ .fishquiz
   ```

### Przywracanie bazy z kopii dobowej
1. Zamknij aplikację FishQuiz.
2. Zabezpiecz bieżący plik bazy i podmień go wybraną kopią z `backups/`:
   ```bash
   cp ~/.fishquiz/database.db ~/.fishquiz/database.db.przed-przywroceniem
   cp ~/.fishquiz/backups/database-2026-12-07.db ~/.fishquiz/database.db
   ```
3. Jeśli utracono również obrazy, odtwórz katalog `~/.fishquiz/images/` z pełnej kopii zapasowej lub zaimportuj
   wyeksportowane wcześniej pliki CSV.

### Przenoszenie materiału na inny komputer
- **Metoda 1 (pełny stan wraz z postępem powtórek i zestawami):** skopiuj cały katalog `~/.fishquiz/` (przy zamkniętej aplikacji) do `~/` na docelowym komputerze.
- **Metoda 2 (wymiana samych fiszek/quizów z obrazkami):** użyj wbudowanego eksportu CSV w zakładkach *Przeglądanie* oraz *Quizy* — kolumna `imageData` zawiera obrazki zakodowane w Base64, więc pojedynczy plik `.csv` wystarcza do odtworzenia treści wraz z grafikami (bez postępu powtórek i przypisań do zestawów).

---

## 11. Aktualizacja i odinstalowanie {#wdrozenie_aktualizacja}

### 11.1 Aktualizacja
1. Zamknij działającą aplikację i wykonaj kopię katalogu `~/.fishquiz/` (rozdział 10).
   *(Aplikacja nie posiada silnika migracji schematu poza jednorazowym przeniesieniem starszych tabel zestawów fiszek).*
2. Zależnie od wariantu instalacji:
   - **Pakiet `.deb`:** uruchom instalację nowej wersji — `apt` nadpisze pliki w `/opt/fishquiz/`, zachowując dane użytkownika w `~/.fishquiz/`:
     ```bash
     sudo apt install ./fishquiz_<nowa-wersja>_amd64.deb
     ```
   - **Wersja przenośna `.tar.gz`:** usuń stary katalog `~/Applications/FishQuiz` i rozpakuj nowe archiwum.
   - **Fat-JAR:** podmień plik `FishQuizFrontend-*.jar`.

### 11.2 Odinstalowanie
- **Pakiet `.deb`:**
  ```bash
  sudo apt remove fishquiz
  ```
  Skrypt `prerm` pakietu automatycznie usunie wpis z menu pulpitu (`xdg-desktop-menu uninstall`) oraz dowiązanie
  `/usr/bin/fishquiz`. Katalog `/opt/fishquiz` zostanie usunięty.
- **Wersja przenośna `.tar.gz` lub fat-JAR:** usuń katalog `~/Applications/FishQuiz` (lub plik JAR) oraz ewentualny
  ręcznie utworzony skrót `~/.local/share/applications/fishquiz.desktop`.

**Usunięcie danych użytkownika (nieodwracalne — tylko jeśli nie chcesz zachować bazy i fiszek):**
```bash
rm -rf ~/.fishquiz ~/.openjfx
```

---

## 12. Budowanie paczek release'owych i dokumentacji {#wdrozenie_budowanie}

### 12.1 Lokalne zbudowanie wydania na Linuksie
Skrypt `packaging/linux/build-release.sh` automatyzuje pełny proces wydania:
1. Odczytuje numer wersji z `pom.xml` (weryfikuje brak przyrostka `-SNAPSHOT`, wymaganego przez `jpackage`).
2. Uruchamia `./mvnw -B clean verify` (kompilacja, 189 testów jednostkowych i E2E, budowa fat-JAR).
   *(Opcja `--skip-tests` pomija testy na potrzeby szybkiej iteracji pakowania).*
3. Analizuje wymagane moduły JDK poleceniem `jdeps` i dołącza `jdk.unsupported`, `jdk.localedata` (`pl,en`) oraz `jdk.crypto.ec`.
4. Tworzy odchudzone środowisko Java poleceniem `jlink` (`--strip-debug --no-man-pages --no-header-files --compress zip-6`).
5. Tworzy obraz aplikacji `jpackage --type app-image` z ikoną `packaging/linux/fishquiz.png` i klasą startową `AppLauncher`.
6. Pakuje obraz do `FishQuiz-<wersja>-linux-x64.tar.gz`.
7. Na podstawie tego samego obrazu tworzy instalator `fishquiz_<wersja>_amd64.deb` z nadpisanymi szablonami
   `packaging/linux/resources/postinst` i `prerm` (tworzącymi/usuwającymi dowiązanie `/usr/bin/fishquiz`).
8. Kopiuje `FishQuizFrontend-<wersja>.jar` i generuje `SHA256SUMS` w `target/release/`.

Uruchomienie:
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./packaging/linux/build-release.sh
```
Wynik trafia do `target/release/`:
- `fishquiz_1.0.0_amd64.deb`
- `FishQuiz-1.0.0-linux-x64.tar.gz`
- `FishQuizFrontend-1.0.0.jar`
- `SHA256SUMS`

### 12.2 Automatyzacja w GitHub Actions (CI/CD)
- **`.github/workflows/build.yml`:** uruchamia `./mvnw -B verify` na `ubuntu-latest` (Temurin 21) przy każdym
  `push` i `pull_request` do gałęzi `develop` i `main`, publikując artefakt `fishquiz-linux-jar`.
- **`.github/workflows/release.yml`:** uruchamia `./packaging/linux/build-release.sh` na `ubuntu-latest` przy
  każdym pushu/scaleniu do gałęzi `main`, wypchnięciu taga `v*` (np. `git tag v1.0.0 && git push origin v1.0.0`)
  lub ręcznie przez `workflow_dispatch`. Zapisuje artefakt `fishquiz-linux-release`, a przy zdarzeniach z `main`
  lub taga `v*` automatycznie tworzy/aktualizuje **GitHub Release** z dołączonymi plikami `.deb`, `.tar.gz`,
  `.jar` i `SHA256SUMS`.

### 12.3 Generowanie dokumentacji technicznej (Doxygen)
```bash
doxygen Doxyfile
```
Wygenerowana dokumentacja HTML (zawierająca opis kodu, tę dokumentację wdrożeniową oraz dokumentację użytkową)
trafia do katalogu `docs/doxygen/` (strona główna: `docs/doxygen/index.html`, katalog ignorowany przez Git).
Oczekiwane są 4 niegroźne ostrzeżenia Doxygena 1.18 dla rekordów Javy (`ImportResult` ×2, `ImportOutcome`,
`QuizSession.Result`), które Doxygen interpretuje jako funkcje.

---

## 13. Weryfikacja wdrożenia i trybu offline {#wdrozenie_weryfikacja}

### 13.1 Kontrola automatyczna i weryfikacja paczki przed wydaniem
```bash
# Testy jednostkowe + E2E (TestFX/Monocle) + fat-JAR
./mvnw -B verify

# Inspekcja wygenerowanego pakietu .deb
dpkg-deb -I target/release/fishquiz_1.0.0_amd64.deb
dpkg-deb -c target/release/fishquiz_1.0.0_amd64.deb | head -n 40
sha256sum -c target/release/SHA256SUMS
```

### 13.2 Procedura testu manualnego na Ubuntu 26.04.1 LTS (w tym tryb offline)
1. **Instalacja:** zainstaluj `fishquiz_1.0.0_amd64.deb` poleceniem `sudo apt install ./fishquiz_1.0.0_amd64.deb`.
2. **Odłączenie sieci:** wyłącz Wi-Fi/Ethernet w ustawieniach systemu lub wykonaj `nmcli networking off`.
3. **Uruchomienie:** uruchom *FishQuiz* z menu aplikacji (kategoria *Edukacja*), a w drugiej próbie z terminala (`fishquiz`).
4. **Ścieżka funkcjonalna offline:**
   - dodaj fiszkę z formatowaniem (`<b>`, `<i>`, `<u>`) i obrazkiem `.png`,
   - zweryfikuj ją na liście w zakładce *Przeglądanie*,
   - przeprowadź sesję powtórki fiszki i oceń odpowiedź,
   - utwórz zestaw fiszek i uruchom powtórkę zestawu,
   - utwórz quiz z pytaniem wielokrotnego wyboru i rozwiąż quiz,
   - wykonaj eksport CSV fiszek oraz quizu, usuń testowy wpis i zaimportuj z CSV (sprawdź odtworzenie obrazka),
   - zamknij aplikację, uruchom ponownie i potwierdź trwałość danych oraz obecność kopii w `~/.fishquiz/backups/`.
5. **Odinstalowanie:** sprawdź `sudo apt remove fishquiz` (aplikacja znika z menu i `/usr/bin/fishquiz`, dane w `~/.fishquiz/` pozostają nienaruszone).
6. **Weryfikacja kodu pod kątem sieci:** w kodzie `src/main/java` brak wywołań `java.net`, `HttpClient`, gniazd sieciowych ani adresów URL.

### 13.3 Protokół weryfikacji na platformie docelowej
Poniższą tabelę należy uzupełnić po wykonaniu testu na docelowej maszynie Ubuntu 26.04.1 LTS przed oddaniem projektu:

| Data | Wersja / Artefakt | System | Wynik instalacji i uruchomienia GUI | Wynik testu offline | Osoba weryfikująca |
|---|---|---|---|---|---|
| 2026-12-07 | `1.0.0` (`app-image` / `.deb` / `DatabaseManager`) | WSL2 Ubuntu 26.04 LTS (`x86_64`) | Build + 189 testów (w tym E2E Monocle) OK; kontrola `.deb` (`dpkg-deb -I/-c`) i `SHA256SUMS` OK; pełne okno GUI w WSL bez aktywnego wyświetlacza wymaga testu na maszynie z pulpitem | `DatabaseManager` w odizolowanym `unshare -rn` OK (baza utworzona bez sieci) | Zespół IO_2 (automat) |
| | `fishquiz_1.0.0_amd64.deb` | Ubuntu 26.04.1 LTS (Desktop) | *(do uzupełnienia po teście ręcznym)* | *(do uzupełnienia po teście ręcznym)* | |

---

## 14. Rozwiązywanie problemów (Troubleshooting) {#wdrozenie_troubleshooting}

| Objaw / Komunikat błędu | Prawdopodobna przyczyna | Rozwiązanie |
|---|---|---|
| `FishQuiz wymaga JDK 21 lub nowszego. Ustaw JAVA_HOME na katalog JDK 21.` | `JAVA_HOME` wskazuje na JDK 17 lub starsze (albo brak JDK 21) podczas budowania `mvnw` | Ustaw `JAVA_HOME` na katalog JDK 21+ (rozdział 5.2 / 5.3) |
| `UnsupportedClassVersionError: ... compiled by a more recent version of the Java Runtime (class file version 65.0)` | Próba uruchomienia fat-JAR na Javie 17 lub starszej | Zainstaluj `openjdk-21-jre` lub użyj pakietu `.deb` / `.tar.gz` z wbudowaną Javą |
| `Error: JavaFX runtime components are missing` lub błąd ładowania natywnych `.so`/`.dll` przy uruchomieniu fat-JAR | Użyto pliku JAR zbudowanego na Windows na systemie Linux (lub odwrotnie) albo uruchomiono plik `original-*.jar` zamiast fat-JAR | Pobierz linuksowy `FishQuizFrontend-1.0.0.jar` (lub `.deb`/`.tar.gz`) zbudowany na Linuksie |
| `UnsupportedOperationException: Unable to open DISPLAY` | Brak zmiennej `DISPLAY` (sesja czysto tekstowa/SSH bez X11) | Uruchom z sesji graficznej pulpitu, użyj `ssh -X` lub skonfiguruj `DISPLAY=:0` (w WSLg) |
| Błąd ładowania biblioteki `libglass.so` / brak `libgtk-3.so.0` | Brak pakietów systemowych GTK 3 lub OpenGL w minimalnej instalacji Linuksa | `sudo apt install libgtk-3-0t64 libgl1 libgl1-mesa-dri libxtst6 libxxf86vm1` (lub `sudo apt -f install` po `dpkg -i`) |
| Czarne/puste okno lub migotanie w maszynie wirtualnej (VirtualBox/VMware) | Problem ze sterownikiem OpenGL w środowisku wirtualnym | Uruchom z programowym renderowaniem: `JDK_JAVA_OPTIONS="-Dprism.order=sw" fishquiz` |
| Okno błędu przy starcie: *„Nie udało się otworzyć lokalnej bazy danych”* lub `SQLITE_BUSY (database is locked)` | Dwa procesy aplikacji jednocześnie korzystają z tej samej bazy, brak uprawnień zapisu do `~/.fishquiz/` lub uszkodzony plik | Zamknij drugą instancję FishQuiz, sprawdź uprawnienia (`ls -ld ~/.fishquiz`) lub przywróć kopię z `~/.fishquiz/backups/` |
| Błąd `jpackage` podczas budowania własnej paczki: brak `dpkg-deb` lub `fakeroot` | Nie zainstalowano narzędzi pakujących Debiana | `sudo apt install dpkg-dev fakeroot binutils` |
| Brak polskich znaków lub ucięte kolumny po otwarciu wyeksportowanego CSV w Excelu | Excel z polskimi ustawieniami oczekuje separatora `;` i ogranicza komórki do 32 767 znaków (obrazy Base64 mogą być dłuższe) | Otwieraj przez *Dane → Z tekstu/CSV* (UTF-8, separator `,`) lub użyj LibreOffice Calc; nie zapisuj dużych obrazków z Excela |

---

## 15. Bezpieczeństwo i prywatność wdrożenia {#wdrozenie_bezpieczenstwo}

- **Zero telemetrii i komunikacji sieciowej:** aplikacja nie otwiera połączeń wychodzących ani gniazd nasłuchujących; nie posiada mechanizmu automatycznych aktualizacji ani kont w chmurze.
- **Uprawnienia i izolacja danych:** po instalacji pakietu `.deb` pliki binarne w `/opt/fishquiz/` należą do `root` (tylko do odczytu/wykonania), natomiast wszystkie dane użytkownika zapisywane są wyłącznie w `~/.fishquiz/` z uprawnieniami bieżącego konta.
- **Walidacja plików graficznych:** `ImageManager` weryfikuje rzeczywistą zawartość (nagłówek obrazu przez `ImageIO`), rozmiar (maksymalnie 20 MB) i obsługiwany format, zapisuje kopie w `~/.fishquiz/images/` pod losowymi nazwami UUID i nigdy nie odczytuje ani nie usuwa plików spoza tego katalogu.
- **Integralność dystrybucji:** weryfikuj pobrane paczki za pomocą dostarczonego pliku `SHA256SUMS` (`sha256sum -c SHA256SUMS`).

---

## 16. Znane ograniczenia {#wdrozenie_ograniczenia}

- **Architektura wydań natywnych:** skrypt `packaging/linux/build-release.sh` oraz workflow wydania budują paczki wyłącznie dla systemu **Linux `amd64` (`x86_64`)**. Na Windows aplikację uruchamia się ze źródeł (Maven / JDK 21).
- **Brak kont użytkowników (single-user):** zgodnie z zakresem zrealizowanym wobec karty projektu aplikacja obsługuje jednego użytkownika na lokalnym profilu (`~/.fishquiz/`); w celu rozdzielenia baz kilku osób można użyć parametru `-Dfishquiz.home=/sciezka/profilu`.
- **Brak automatycznych migracji schematu dla przyszłych wersji:** aplikacja automatycznie migruje jedynie dawne tabele zestawów fiszek oraz przenosi dane z katalogu roboczego do `~/.fishquiz/`; przed każdą aktualizacją należy zachować kopię `~/.fishquiz/`.
- **Brak repozytorium APT i podpisu GPG pakietu `.deb`:** instalator instaluje się bezpośrednio z pobranego pliku `.deb` po wcześniejszym sprawdzeniu sumy `SHA256SUMS`.
