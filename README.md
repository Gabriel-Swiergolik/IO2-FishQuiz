# IO2-FishQuiz

[![Build](https://github.com/Gabriel-Swiergolik/IO2-FishQuiz/actions/workflows/build.yml/badge.svg)](https://github.com/Gabriel-Swiergolik/IO2-FishQuiz/actions/workflows/build.yml)

System Fiszek: desktopowa aplikacja do nauki z fiszek z powtórkami w odstępach (spaced repetition, uproszczony schemat Anki oparty na SM-2: 4 oceny, kroki w minutach, potem odstępy w dniach).
Projekt zespołu IO_2 (PCz). Stos: Java 21, JavaFX 21 (FXML), SQLite przez ORMLite, Maven (wrapper w repo).

## Funkcje
- **Dodawanie fiszek**: awers, rewers i opcjonalny obrazek (png, jpg, jpeg, gif, bmp),
  sprawdzany po zawartości (nie tylko po rozszerzeniu, najwyżej 20 MB). Edycja istniejącej fiszki
  nie zeruje jej postępu w powtórkach.
- **Przeglądanie**: tabela fiszek z wyszukiwaniem, sortowaniem, edycją (przycisk lub dwuklik) i usuwaniem
  (z potwierdzeniem, także klawiszem Delete).
- **Import i eksport CSV** (format poniżej) z podsumowaniem pominiętych wierszy.
- **Powtórka fiszek**: fiszki na dziś, ocena odpowiedzi (Nie pamiętam / Trudno / Dobrze / Łatwo), wyliczenie następnej powtórki i podsumowanie sesji.
- **Zestawy fiszek**: okno „Zarządzaj zestawami…” (przycisk w zakładce „Powtórka fiszek”) (tworzenie, zmiana nazwy, usuwanie,
  przypisywanie fiszek). Powtórkę można uruchomić dla jednego zestawu: tylko fiszki do powtórki albo wszystkie
  (pole „Tylko fiszki do powtórki”). Usunięcie zestawu nie usuwa fiszek.
- **Quizy** (zestawy pytań wielokrotnego wyboru): zakładka „Quizy” to tworzenie, zmiana nazwy i usuwanie quizów oraz pytań
  (treść z pogrubieniem, pochyleniem i podkreśleniem, opcjonalny obrazek, jedna poprawna i 1–3 błędne odpowiedzi),
  a także import i eksport CSV. Zakładka „Rozwiązywanie quizu” pokazuje pytania z opcjami w losowej kolejności
  i od razu informuje o poprawności. Wynik każdej odpowiedzi trafia do algorytmu powtórek (poprawna = „Dobrze”,
  błędna = „Nie pamiętam”; błędnie odpowiedziane pytanie wraca na koniec sesji), więc quiz można rozwiązywać
  tylko z pytań, których termin powtórki nadszedł.
- Operacje na bazie i plikach działają w tle; błędy pokazuje okno z opisem po polsku i szczegółami do rozwinięcia.

## Instalacja i release (Linux)
Pobierz gotowe paczki z zakładki [**Releases**](https://github.com/Gabriel-Swiergolik/IO2-FishQuiz/releases/latest)
repozytorium (`.deb`, `.tar.gz`, fat-JAR, `SHA256SUMS`). Pełna instrukcja wdrożenia, zależności, wariantów uruchamiania
i rozwiązywania problemów znajduje się w [dokumentacji wdrożeniowej](docs/dokumentacja-wdrozeniowa.md)
(oraz w [dokumentacji użytkowej](docs/dokumentacja-uzytkowa.md)).

- **Instalator `.deb` (Ubuntu 26.04.1 LTS, z wbudowaną Javą 21):**
  ```bash
  sudo apt update && sudo apt install ./fishquiz_1.0.0_amd64.deb
  fishquiz
  ```
- **Wersja przenośna `.tar.gz` (bez uprawnień `sudo`):** rozpakuj `FishQuiz-1.0.0-linux-x64.tar.gz` i uruchom `FishQuiz/bin/FishQuiz`.
- **Fat-JAR (wymaga JRE 21):** `java -jar FishQuizFrontend-1.0.0.jar` (użyj JAR-a zbudowanego na Linuksie).
- **Samodzielne zbudowanie paczek release na Linuksie:**
  ```bash
  ./packaging/linux/build-release.sh   # wynik w target/release/ (.deb, .tar.gz, .jar, SHA256SUMS)
  ```

## Wymagania (budowanie ze źródeł)
- **JDK 21** (lub nowszy). Maven nie jest potrzebny, używamy wrappera `mvnw`.
- `JAVA_HOME` musi wskazywać na JDK 21. Starsze JDK (np. 17) zatrzymują build komunikatem
  `FishQuiz wymaga JDK 21 lub nowszego`.

Ustawienie `JAVA_HOME` dla bieżącej sesji (podmień ścieżkę na swoją instalację):

```bash
# bash / Git Bash
export JAVA_HOME="/c/Program Files/Java/jdk-21"
```

```powershell
# PowerShell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
```

## Polecenia

| Zadanie | bash | PowerShell |
|---------|------|------------|
| Uruchomienie aplikacji | `./mvnw clean javafx:run` | `.\mvnw.cmd clean javafx:run` |
| Kompilacja | `./mvnw compile` | `.\mvnw.cmd compile` |
| Testy (wszystkie) | `./mvnw test` | `.\mvnw.cmd test` |
| Jeden test | `./mvnw test -Dtest=Klasa#metoda` | `.\mvnw.cmd test "-Dtest=Klasa#metoda"` |
| Pełny build jak w CI | `./mvnw -B verify` | `.\mvnw.cmd -B verify` |
| Paczka (jar) | `./mvnw package` | `.\mvnw.cmd package` |

Testy nie potrzebują ekranu i korzystają z tymczasowej bazy. Testy jednostkowe nie uruchamiają JavaFX, a testy E2E
(`src/test/java/.../e2e/AppE2ETest`, [TestFX](https://github.com/TestFX/TestFX)) otwierają prawdziwe okno aplikacji
na wirtualnym ekranie Monocle (konfiguracja w `pom.xml`, sekcja surefire) i klikają ścieżki użytkownika: dodanie
i powtórkę fiszki, utworzenie quizu z pytaniem sformatowanym tekstem, rozwiązanie quizu, błędną odpowiedź, walidację
formularzy i usunięcie quizu. Okna wyboru pliku nie działają na wirtualnym ekranie, więc wybór obrazka i CSV
nie jest klikany w E2E (te ścieżki pokrywają testy serwisów).

## Dane aplikacji
Wszystko leży w katalogu użytkownika `~/.fishquiz/` (Linux: `/home/ty/.fishquiz/`), poza repozytorium:
- `database.db`: plik SQLite z fiszkami, zestawami fiszek, quizami i stanem powtórek. Tabele powstają przy pierwszym uruchomieniu.
- `images/`: kopie obrazków fiszek i pytań (nazwy UUID). W bazie zapisana jest sama nazwa pliku; aplikacja nigdy
  nie czyta ani nie usuwa plików spoza tego katalogu.
- `backups/`: **kopia zapasowa bazy** `database-RRRR-MM-DD.db`, robiona przy pierwszym starcie danego dnia
  (zostaje 7 najnowszych). Aby przywrócić dane, zamknij aplikację i skopiuj wybraną kopię jako `database.db`.
  Kopia obejmuje tylko bazę, a nie katalog `images/`: żeby nie stracić obrazków, kopiuj też cały `~/.fishquiz/images/`
  albo używaj eksportu CSV, który zawiera obrazki (Base64).

Przy pierwszym uruchomieniu nowej wersji dane ze starego miejsca (`database.db` i `images/` w katalogu roboczym)
są kopiowane do `~/.fishquiz/`, a oryginały zostają. Stare "quizy" (zestawy fiszek) są przenoszone do tabel
zestawów fiszek. Inny katalog danych można ustawić opcją JVM `-Dfishquiz.home=ścieżka`.
Testy nie dotykają danych użytkownika.

## Format CSV
- Kodowanie UTF-8; eksport dopisuje na początku BOM, import go pomija.
- Pierwszy wiersz to nagłówek `front,back,imagePath,imageData`; wiersze kończą się CRLF.
- Cytowanie wg RFC 4180: pole z `,`, `"` lub nową linią jest w cudzysłowach, a `"` w środku jest podwojony.
- `imagePath` to nazwa pliku w `images/`; puste pole = brak obrazka.
- `imageData` to zawartość obrazka w Base64, więc sam plik CSV wystarcza, żeby odtworzyć obrazki
  (np. na innym komputerze albo po usunięciu fiszek). Format obrazka wynika z rozszerzenia w `imagePath`.
  Przy imporcie obrazek jest zapisywany w `images/` pod nową nazwą. Postęp powtórek i zestawy nie są eksportowane.
- Import jest pobłażliwy: przyjmuje też końce linii LF, brak nagłówka i stare pliki bez kolumn `imageData`
  i `imagePath`. Błędny wiersz (zła liczba pól, pusty awers lub rewers, źle postawiony cudzysłów, niepoprawne
  dane obrazka) jest pomijany, a reszta pliku się importuje.

```csv
front,back,imagePath,imageData
kot,cat,,
"Stolica Polski, miasto",Warszawa,,
```

Excel z polskimi ustawieniami oczekuje separatora `;`, więc plik najlepiej otworzyć przez
Dane → Z tekstu/CSV (LibreOffice sam pyta o separator). Excel obcina komórki dłuższe niż 32 767 znaków,
więc pliku z dużymi obrazkami nie należy w nim zapisywać.

## Format CSV quizu
Eksport i import quizu (zakładka „Quizy”) używa tej samej składni CSV. Nagłówek:
`question,correct,wrong1,wrong2,wrong3,imagePath,imageData`; `wrong2`, `wrong3`, `imagePath` i `imageData` mogą być puste,
`wrong1` jest wymagana. Import tworzy **nowy quiz o nazwie pliku**; błędne wiersze (np. powtórzone opcje, brak
poprawnej odpowiedzi, nazwa obrazka spoza katalogu obrazów) są pomijane i wypisane w podsumowaniu. Postęp powtórek nie jest eksportowany.

```csv
question,correct,wrong1,wrong2,wrong3,imagePath,imageData
Stolica <b>Polski</b>?,Warszawa,Kraków,Gdańsk,,,
```

## Dokumentacja techniczna
Dokumentację kodu (HTML) generuje [Doxygen](https://www.doxygen.nl/) z komentarzy `/** */` w `src/main/java`.
Konfiguracja jest w `Doxyfile` (po polsku, bez wykresów, więc Graphviz nie jest potrzebny):

```bash
doxygen Doxyfile
```

Wynik trafia do `docs/doxygen/` (w `.gitignore`); strona startowa to `docs/doxygen/index.html`.
Strona startowa (architektura, model danych, algorytm powtórek) to `docs/mainpage.md`, a dokumentacja
[użytkowa](docs/dokumentacja-uzytkowa.md) i [wdrożeniowa](docs/dokumentacja-wdrozeniowa.md) leżą obok niej w `docs/`
i trafiają do tego samego HTML. Opisy pakietów są w plikach `package-info.java`.
Zrzuty ekranu do dokumentacji nie mogą trafić do `docs/images/` (wzorzec `images/` jest w `.gitignore`), więc użyj np. `docs/screenshots/`.
Nowe klasy i publiczne metody opisujemy komentarzem `/** */` po polsku z tagami Javadoc
(`@param`, `@return`, `@throws`); komentarze wewnątrz metod zostają jako `//`.

## CI i wydania
GitHub Actions (`.github/workflows/build.yml`) uruchamia `./mvnw -B verify` (JDK 21, Temurin, Ubuntu) przy każdym pushu
i pull requeście do `develop` i `main`, a zbudowany jar (z natywnymi bibliotekami JavaFX dla Linuksa) zapisuje jako artefakt
`fishquiz-linux-jar`. Jar zbudowany na Windows nie uruchomi się na Linuksie, więc do testów na Linuksie bierz artefakt z CI.

Workflow wydań (`.github/workflows/release.yml`) przy każdym pushu/scaleniu do `main`, wypchnięciu taga `v*`
(lub ręcznym uruchomieniu) wywołuje `./packaging/linux/build-release.sh` i publikuje w GitHub Releases paczki
`.deb`, `.tar.gz`, fat-JAR oraz `SHA256SUMS`.

