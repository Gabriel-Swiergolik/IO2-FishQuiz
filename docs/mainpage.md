# FishQuiz – dokumentacja techniczna {#mainpage}

System Fiszek: desktopowa aplikacja (Java 21, JavaFX) do nauki z fiszek i quizów z powtórkami interwałowymi,
działająca w pełni offline na lokalnej bazie SQLite. Projekt zespołu IO_2, Politechnika Częstochowska,
Wydział Informatyki i Sztucznej Inteligencji, rok akademicki 2026/2027.

Dokumentacja składa się z trzech części (karta projektu, rozdział 9):
1. **Dokumentacja techniczna**: ta strona i opisy klas oraz pakietów generowane z komentarzy w kodzie.
2. \ref dokumentacja_uzytkowa "Dokumentacja użytkowa".
3. \ref dokumentacja_wdrozeniowa "Dokumentacja wdrożeniowa".

## Zespół
| Osoba | Zakres |
|---|---|
| Piotr Zawisza (kierownik) | architektura systemu i integracja komponentów |
| Jakub Blada | warstwa prezentacyjna |
| Bartosz Grabowski | baza danych i jej integracja |
| Gabriel Świergolik | logika biznesowa |

## Architektura
Jeden moduł Maven, pakiety w `pl.pcz.io2`. Zależności idą w jedną stronę: kontroler → serwis → DAO → baza.

| Warstwa | Pakiet | Rola |
|---|---|---|
| Prezentacja | `fishquizfrontend.controller`, FXML i `app.css` w zasobach | cienkie kontrolery `@FXML`, bez logiki biznesowej |
| Pomocnicze UI | `fishquizfrontend.util` | `FxTasks` (praca w tle), `ErrorDialogs`, `RichTextFormatter` |
| Logika | `fishquizfrontend.service` | CRUD, walidacja, sesje powtórek i quizów, CSV, obrazy, algorytm powtórek |
| Dane | `fishquizfrontend.dao`, `dao.impl`, `model`, `dto`, `mapper` | DAO (ORMLite), encje, DTO z właściwościami JavaFX |
| Infrastruktura | `fishquizdb` | połączenie SQLite, ścieżki danych, kopie zapasowe |
| Start | `fishquizfrontend` | `AppLauncher`, `FishQuizApp`, `AppContext` (wstrzykiwanie zależności) |

### Przepływ danych
1. Akcja użytkownika w zakładce wywołuje metodę `@FXML` kontrolera.
2. Kontroler przekazuje pracę do `FxTasks.run(busy, komunikat, praca, onSuccess)`: przyciski są blokowane,
   praca idzie na jednym wątku `fishquiz-db`, a wynik wraca na wątek JavaFX. Wyjątki (zwykle `DataAccessException`)
   trafiają do `ErrorDialogs`.
3. Serwis wykonuje logikę, mapuje encje na DTO i korzysta z DAO. Obrazy kopiuje `ImageManager` do `~/.fishquiz/images/`.
4. Akcje użytkownika są logowane przez `ActionLogger` (slf4j).

Kontrolery tworzy `AppContext.controllerFactory()` przez wstrzykiwanie konstruktorem; DAO i serwisy powstają raz.

### Obsługa błędów
`SQLException` jest opakowywany w niekontrolowany `DataAccessException` z polskim komunikatem i nigdy nie jest
połykany. Użytkownik widzi okno z opisem po polsku i szczegółami do rozwinięcia.

## Model danych (SQLite, ORMLite)
| Tabela | Najważniejsze kolumny |
|---|---|
| `flashcards` | `id`, `frontText`, `backText`, `imagePath`, stan powtórek |
| `flashcard_sets` | `id`, `title` |
| `flashcard_set_items` | `id`, `setId`, `flashcardId` (para unikalna), `orderIndex` |
| `quizzes` | `id`, `title` |
| `quiz_questions` | `id`, `quizId`, `questionText`, `imagePath`, `correctAnswer`, `wrongAnswer1..3` (1–3 błędne), stan powtórek |

Stan powtórek (klasa bazowa `Reviewable`, kolumny w `flashcards` i `quiz_questions`): `nextReviewDate`,
`interval` (dni), `repetitions`, `easinessFactor` (początkowo 2,5, minimum 1,3).
W bazie zapisana jest tylko nazwa pliku obrazka; same pliki leżą w `~/.fishquiz/images/`.
Tabele powstają przy pierwszym uruchomieniu (`createTableIfNotExists`); stare tabele „quizzes” z zestawami fiszek
są migrowane do `flashcard_sets`.

## Algorytm powtórek interwałowych
Realizuje go `SpacedRepetitionService` (schemat Anki oparty na SM-2, cztery oceny, dowolny `Reviewable`).
Fiszka nowa lub zapomniana jest najpierw w **fazie nauki** (`interval = 0`, odstępy w minutach), potem
przechodzi do **powtórek wielodniowych**.

| Ocena | Faza nauki (`interval = 0`) | Fiszka utrwalona (`interval ≥ 1`) | Współczynnik łatwości |
|---|---|---|---|
| Nie pamiętam | powtórka za 5 min, postęp zerowany | to samo: postęp zerowany, 5 min | −0,20 (min. 1,3) |
| Trudno | kroki 10 → 15 → 20 min → 1 dzień | `round(interval · 1,2)`, min. +1 dzień | −0,15 (min. 1,3) |
| Dobrze | 10 min, następnie 1 dzień | 1 → 6 dni, dalej `round(interval · EF)`, min. +1 dzień | bez zmian |
| Łatwo | od razu 4 dni | `interval = 1`: 8 dni; dalej `round(interval · EF · 1,3)`, min. +1 dzień | +0,15 |

Fiszka, która po ocenie zostaje w fazie nauki, wraca na koniec kolejki bieżącej sesji (`ReviewSession`).
W quizie poprawna odpowiedź to ocena „Dobrze”, a błędna „Nie pamiętam” (`QuizSession`).
Testy: `SpacedRepetitionServiceTest` i testy sesji.

## Formatowanie tekstu
Pogrubienie, pochylenie i podkreślenie zapisywane są w treści jako `<b>`, `<i>`, `<u>` (także zagnieżdżone).
`RichTextFormatter` owija zaznaczenie w polach edycji, zamienia znaczniki na węzły `Text` w `TextFlow`
i usuwa je do czystego tekstu na potrzeby walidacji, tabeli i wyszukiwania.

## Import i eksport CSV
Format fiszek (`front,back,imagePath,imageData`) i quizu (`question,correct,wrong1,wrong2,wrong3,imagePath,imageData`)
jest zgodny z RFC 4180 (kodowanie UTF-8, BOM przy eksporcie); obrazy są osadzane w Base64, więc sam plik CSV
wystarcza do ich odtworzenia. Wspólny parser to `CsvFormat`; błędne wiersze są pomijane i raportowane w podsumowaniu.
Pełny opis formatu: README repozytorium.

## Testy i budowanie
- JUnit 5: testy jednostkowe serwisów (z fałszywymi DAO w pamięci), DAO i mapperów (na tymczasowym pliku SQLite).
- E2E: TestFX na wirtualnym ekranie Monocle (`AppE2ETest`) przechodzi ścieżki użytkownika w prawdziwym oknie.
- Budowanie: `./mvnw -B verify` (JDK 21); CI w GitHub Actions robi to samo na Ubuntu i zapisuje jar jako artefakt.
- Paczki release na Linuksa: `./packaging/linux/build-release.sh` (oraz workflow `.github/workflows/release.yml` dla `main` i tagów `v*`)
  tworzy instalator `.deb` i archiwum `.tar.gz` z wbudowanym środowiskiem Java (`jlink`/`jpackage`) oraz fat-JAR i `SHA256SUMS`.

## Bezpieczeństwo i prywatność
Aplikacja nie zawiera kodu sieciowego: żadne dane nie opuszczają komputera. Dane są w katalogu użytkownika,
a obrazy są przyjmowane tylko po sprawdzeniu zawartości (rozpoznany format, do 20 MB); aplikacja nie czyta ani
nie usuwa plików spoza własnego katalogu `images/`. Baza ma dzienną kopię zapasową (7 ostatnich).

## Zakres względem karty projektu
Zrealizowane funkcje podstawowe (must-have): fiszki i quizy z CRUD, algorytm powtórek, lokalna baza,
obrazy, formatowanie tekstu, import/eksport CSV. Funkcje opcjonalne (konta użytkowników, transfer między kontami,
zewnętrzne powiadomienia) **nie są zaimplementowane**. Obrazy: karta wymaga PNG; aplikacja przyjmuje dodatkowo
JPG, GIF i BMP.
