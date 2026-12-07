# Dokumentacja użytkowa {#dokumentacja_uzytkowa}

## Spis treści
1. [Wprowadzenie](#wprowadzenie)
2. [Uruchomienie i okno główne](#uruchomienie-i-okno-glowne)
3. [Zakładka „Dodawanie fiszek”](#dodawanie-fiszek)
4. [Formatowanie tekstu (B, I, U)](#formatowanie-tekstu)
5. [Zakładka „Przeglądanie”](#przegladanie-fiszek)
6. [Zakładka „Powtórka fiszek” i zestawy fiszek](#powtorka-fiszek)
7. [Zakładka „Quizy”](#quizy)
8. [Zakładka „Rozwiązywanie quizu”](#rozwiazywanie-quizu)
9. [Import i eksport CSV (fiszki i quizy)](#import-eksport-csv)
10. [Dane aplikacji, kopie zapasowe i rozwiązywanie problemów](#dane-i-kopie)

---

## 1. Wprowadzenie {#wprowadzenie}

**FishQuiz (System Fiszek)** to desktopowa aplikacja do nauki z fiszek oraz quizów wielokrotnego wyboru z wykorzystaniem **powtórek interwałowych** (algorytm wzorowany na systemie Anki, oparty na SM-2).

Najważniejsze cechy z perspektywy użytkownika:
- **Praca w 100% offline** — aplikacja nie wymaga połączenia z Internetem ani zakładania konta; wszystkie fiszki, quizy, obrazki oraz postęp nauki są przechowywane wyłącznie na Twoim komputerze.
- **Dwa tryby nauki** — klasyczne fiszki (awers + rewers z opcjonalnym obrazkiem) oraz quizy wielokrotnego wyboru (jedna poprawna odpowiedź i 1–3 błędne).
- **Wspólny harmonogram powtórek** — zarówno fiszki, jak i pytania quizowe pamiętają termin swojej następnej powtórki, dzięki czemu wiesz, co warto powtórzyć dzisiaj.
- **Przenoszenie materiałów przez CSV** — fiszki i quizy można eksportować do plików CSV (wraz z osadzonymi obrazkami) i importować na innym komputerze.

> **Wskazówka dotycząca instalacji:** Instrukcję instalacji pakietu `.deb`, wersji przenośnej `.tar.gz`, uruchamiania pliku `.jar` oraz opcji startowych opisuje [dokumentacja wdrożeniowa](dokumentacja-wdrozeniowa.md).

---

## 2. Uruchomienie i okno główne {#uruchomienie-i-okno-glowne}

### Co dzieje się przy starcie programu
1. Po uruchomieniu aplikacji (z menu systemu *Edukacja → FishQuiz* lub poleceniem `fishquiz`) program automatycznie sprawdza katalog danych użytkownika (`~/.fishquiz/`).
2. Jeśli plik bazy już istnieje i nie wykonano jeszcze dzisiaj kopii zapasowej, tworzona jest automatyczna kopia w `~/.fishquiz/backups/` (aplikacja przechowuje do **7** ostatnich kopii dobowych).
3. Gdy aplikacja uruchamia się po raz pierwszy na tym komputerze, tworzy bazę danych `database.db` i otwiera główne okno programu.

### Układ okna głównego
Okno główne ma tytuł **„System Fiszek - Zespół IO_2”** (domyślny rozmiar przy starcie to `800×600` pikseli, minimalny `760×560` — okno można dowolnie powiększać dla wygodniejszej pracy z tabelami). Na górze znajduje się pasek pięciu zakładek:

| Zakładka | Do czego służy |
|---|---|
| **Dodawanie fiszek** | Tworzenie nowych fiszek oraz edycja istniejących (awers, rewers, formatowanie, obrazek) |
| **Przeglądanie** | Tabela wszystkich fiszek, wyszukiwanie, sortowanie, edycja, usuwanie oraz import/eksport CSV |
| **Powtórka fiszek** | Rozpoczynanie sesji nauki (wszystkich fiszek do powtórki lub wybranego zestawu), zarządzanie zestawami i ocenianie odpowiedzi |
| **Quizy** | Tworzenie, zmiana nazwy i usuwanie quizów oraz pytań wielokrotnego wyboru, import/eksport quizów do CSV |
| **Rozwiązywanie quizu** | Rozwiązywanie wybranego quizu z losową kolejnością odpowiedzi, natychmiastowym sprawdzeniem i podsumowaniem |

---

## 3. Zakładka „Dodawanie fiszek” {#dodawanie-fiszek}

Zakładka **Dodawanie fiszek** służy do wprowadzania nowego materiału oraz poprawiania wcześniej zapisanych fiszek.

![Zakładka Dodawanie fiszek – formularz nowej fiszki z formatowaniem i podglądem obrazka](screenshots/01-dodawanie-fiszki.png)

### Elementy formularza
- **Nagłówek widoku:** wyświetla **Nowa fiszka** podczas dodawania nowego wpisu albo **Edycja fiszki** podczas poprawiania istniejącego.
- **Pasek formatowania (`Formatowanie zaznaczonego tekstu:`):** przyciski **B**, **I**, **U** wstawiające znaczniki formatowania do aktywnego pola tekstowego (szczegóły w rozdziale 4).
- **Awers:** jednowierszowe pole tekstowe z podpowiedzią *„Awers (np. słówko)”* — przednia strona fiszki (pytanie / pojęcie), widoczna jako pierwsza podczas powtórki.
- **Rewers:** wielowierszowe pole tekstowe z zawijaniem wierszy i podpowiedzią *„Rewers (np. tłumaczenie i opis)”* — odpowiedź odkrywana po kliknięciu *Pokaż odpowiedź*.
- **Sekcja obrazka:** przyciski **Wybierz obrazek** oraz **Usuń obrazek**, podgląd wybranej grafiki (albo napis *„Brak obrazka”*, gdy żadna grafika nie jest przypisana).
- **Przyciski zapisu:** **Zapisz w lokalnej bazie** (przycisk domyślny) oraz **Anuluj edycję** (widoczny wyłącznie w trybie edycji).

### Krok po kroku: dodanie nowej fiszki
1. Przejdź do zakładki **Dodawanie fiszek** (otwiera się domyślnie po starcie programu).
2. Kliknij pole **Awers** i wpisz treść pytania lub pojęcia (np. `<b>Chloroplast</b>`).
3. Kliknij pole **Rewers** i wpisz odpowiedź oraz ewentualne rozwinięcie w kolejnych wierszach (klawisz `Enter` w polu *Rewers* przechodzi do nowej linii).
4. *(Opcjonalnie)* Kliknij **Wybierz obrazek**, wskaż plik graficzny z dysku i zatwierdź.
   - Obsługiwane formaty: **PNG**, **JPG/JPEG**, **GIF**, **BMP**.
   - Maksymalny rozmiar pliku: **20 MB**.
   - Aplikacja sprawdza nie tylko rozszerzenie, ale także rzeczywisty nagłówek pliku obrazu; po zapisaniu kopia pliku trafia do `~/.fishquiz/images/`, więc późniejsze przeniesienie lub skasowanie oryginału na dysku nie uszkodzi fiszki.
   - Aby zrezygnować z wybranej grafiki przed zapisaniem (lub usunąć ją z edytowanej fiszki), kliknij **Usuń obrazek**.
5. Kliknij **Zapisz w lokalnej bazie**.
6. Po poprawnym zapisie formularz zostaje wyczyszczony pod kolejną fiszkę, a obok przycisku zapisu pojawia się zielony komunikat: *„Zapisano fiszkę „…”.”*.

### Walidacja pól formularza
- Oba pola (**Awers** i **Rewers**) są wymagane.
- Same spacje lub puste znaczniki (np. `<b></b>`) są traktowane jak brak treści.
- Jeśli spróbujesz zapisać niekompletną fiszkę, brakujące pole zostanie oznaczone **czerwoną ramką**, a obok przycisku zapisu pojawi się czerwony komunikat *„Uzupełnij awers i rewers.”*. Ramka znika automatycznie, gdy zaczniesz pisać w poprawianym polu.

### Edycja istniejącej fiszki
Edycję uruchamia się z zakładki **Przeglądanie** (przyciskiem **Edytuj** lub dwuklikiem na wierszu tabeli).

![Zakładka Dodawanie fiszek w trybie edycji istniejącej fiszki](screenshots/02-edycja-fiszki.png)

1. W formularzu pojawia się nagłówek **Edycja fiszki**, wczytana treść awersu, rewersu oraz przypisany obrazek, a obok przycisku zapisu uaktywnia się **Anuluj edycję**.
2. Wprowadź poprawki w tekście lub zmień/usuń obrazek.
3. Kliknij **Zapisz w lokalnej bazie**, aby zapisać zmiany i automatycznie wrócić do zakładki **Przeglądanie**.
4. Jeśli chcesz porzucić zmiany, kliknij **Anuluj edycję** — formularz zostanie wyczyszczony, a aplikacja wróci do listy fiszek bez zapisywania zmian.

> **Ważne:** Edycja treści lub obrazka fiszki **nie zeruje** jej postępu w nauce — zapamiętane odstępy i termin kolejnej powtórki pozostają bez zmian.

---

## 4. Formatowanie tekstu (B, I, U) {#formatowanie-tekstu}

Aplikacja obsługuje trzy podstawowe style wyróżniania tekstu:
- **B** — pogrubienie (`<b>…</b>`),
- **I** — pochylenie / kursywa (`<i>…</i>`),
- **U** — podkreślenie (`<u>…</u>`).

### Jak używać przycisków formatowania
1. Wpisz tekst w polu **Awers** lub **Rewers** (w zakładce *Dodawanie fiszek*) albo w polu **Treść pytania** (w zakładce *Quizy*).
2. Zaznacz myszką lub klawiaturą fragment tekstu, który chcesz wyróżnić.
3. Kliknij odpowiedni przycisk nad polem: **B**, **I** lub **U**.
   - **Gdy fragment jest zaznaczony:** zostanie otoczony odpowiednią parą znaczników (np. `<b>Chloroplast</b>`) i pozostanie zaznaczony, dzięki czemu możesz od razu kliknąć kolejny przycisk (np. **U**), aby zagnieździć formatowanie (`<u><b>Chloroplast</b></u>`).
   - **Gdy nic nie jest zaznaczone:** w miejscu kursora pojawi się pusta para znaczników (np. `<i></i>`), a kursor ustawi się dokładnie między nimi, gotowy do wpisania tekstu.
4. Znaczniki można także wpisywać lub poprawiać ręcznie (wielkość liter w nazwach znaczników, np. `<b>` czy `<B>`, nie ma znaczenia).

### Jak formatowanie wygląda w poszczególnych miejscach aplikacji
- **Formularze edycji:** pokazują surowe znaczniki (`<b>`, `<i>`, `<u>`), dzięki czemu masz pełną kontrolę nad zakresem wyróżnienia.
- **Powtórka fiszek oraz Rozwiązywanie quizu:** znaczniki są zamieniane na rzeczywiste **pogrubienie**, *pochylenie* i podkreślenie tekstu.
- **Tabele (Przeglądanie, tabela pytań w Quizach) oraz wyszukiwarka:** znaczniki są automatycznie ukrywane, aby nie utrudniać czytania ani wyszukiwania słów.

> **Uwaga dotycząca quizów:** W zakładce **Quizy** pasek przycisków **B / I / U** formatuje wyłącznie **Treść pytania**. Pola odpowiedzi (poprawna i błędne) przechowują czysty tekst.

---

## 5. Zakładka „Przeglądanie” {#przegladanie-fiszek}

Zakładka **Przeglądanie** prezentuje wszystkie zapisane fiszki w tabeli i umożliwia ich szybkie wyszukiwanie, porządkowanie, edycję, usuwanie oraz wymianę przez pliki CSV.

![Zakładka Przeglądanie – tabela fiszek, pole wyszukiwania i przyciski akcji](screenshots/03-przegladanie-lista.png)

### Kolumny tabeli
| Kolumna | Zawartość |
|---|---|
| **Awers** | Treść przedniej strony fiszki (bez znaczników formatowania) |
| **Rewers** | Podgląd pierwszej linii odpowiedzi (bez znaczników); dłuższy tekst lub wielowierszowy rewers jest skracany po 60 znakach wielokropkiem `…` |
| **Obraz** | Symbol `✓`, jeśli fiszka ma przypisany obrazek (puste pole oznacza brak grafiki) |
| **Następna powtórka** | Data i godzina kolejnego zaplanowanego powtórzenia w formacie `dd.MM.yyyy HH:mm` (lub `—`, jeśli brak terminu) |

Na dole ekranu zawsze widoczny jest licznik **Fiszek: N** (łączna liczba fiszek w bazie) oraz komunikaty o wykonanych operacjach (np. usunięciu lub eksporcie).

### Wyszukiwanie i sortowanie
- **Wyszukiwanie na żywo:** zacznij pisać w polu **Szukaj w awersie i rewersie…** na górze zakładki. Tabela natychmiast zawęzi listę do fiszek zawierających wpisaną frazę w awersie lub pełnym rewersie (wielkość liter nie ma znaczenia, a znaczniki `<b>`/`<i>`/`<u>` są ignorowane). Jeśli nic nie pasuje, pojawi się komunikat *„Żadna fiszka nie pasuje do wyszukiwania.”*.
- **Sortowanie:** kliknij nagłówek dowolnej kolumny (**Awers**, **Rewers**, **Obraz**, **Następna powtórka**), aby posortować wiersze rosnąco, malejąco lub przywrócić domyślną kolejność.

### Edycja i usuwanie fiszki
1. **Edycja:** zaznacz wiersz w tabeli i kliknij **Edytuj** — albo po prostu **kliknij wiersz dwukrotnie**. Fiszka otworzy się w zakładce *Dodawanie fiszek*.
2. **Usuwanie:** zaznacz wiersz w tabeli i kliknij **Usuń** — albo naciśnij klawisz **`Delete`** na klawiaturze.
3. Pojawi się okno potwierdzenia **Usuwanie fiszki** z pytaniem *„Usunąć fiszkę „…”?”* oraz ostrzeżeniem *„Tej operacji nie można cofnąć.”*.
4. Kliknij **OK**, aby trwale usunąć fiszkę (wraz z jej obrazkiem oraz przypisaniem do zestawów).

### Import i eksport CSV z poziomu tabeli
- Przycisk **Importuj CSV** wczytuje nowe fiszki z pliku `.csv` i po zakończeniu otwiera okno **Import CSV** z podsumowaniem. Jeśli część wierszy zawierała błędy, można rozwinąć listę szczegółów, aby zobaczyć dokładne numery wierszy i powód pominięcia (zob. rozdział 9).
- Przycisk **Eksportuj CSV** zapisuje wszystkie fiszki z bazy do wskazanego pliku (domyślna nazwa `fiszki.csv`).

![Okno podsumowania po imporcie CSV z rozwiniętymi szczegółami pominiętych wierszy](screenshots/04-import-csv-podsumowanie.png)

---

## 6. Zakładka „Powtórka fiszek” i zestawy fiszek {#powtorka-fiszek}

Zakładka **Powtórka fiszek** służy zarówno do codziennej nauki według algorytmu powtórek interwałowych, jak i do organizowania fiszek w zestawy tematyczne.

### Ekran startowy powtórki

![Ekran startowy zakładki Powtórka fiszek](screenshots/05-powtorka-start.png)

1. Z listy rozwijanej **Zestaw:** wybierz zakres nauki:
   - **Wszystkie fiszki do powtórki** *(domyślnie)* — wszystkie fiszki w bazie, których termin powtórki już nadszedł (lub jest na bieżącą chwilę). W tym trybie pole *Tylko fiszki do powtórki* jest zawsze zaznaczone i zablokowane.
   - **Nazwa wybranego zestawu** — uczy wyłącznie fiszek przypisanych do tego zestawu (w ich ustalonej kolejności).
2. Po wybraniu konkretnego zestawu możesz kontrolować pole wyboru **Tylko fiszki do powtórki**:
   - **Zaznaczone** *(domyślnie)* — w sesji pojawią się tylko te fiszki z zestawu, których termin powtórki już nadszedł.
   - **Odznaczone** — przejrzysz i powtórzysz **wszystkie** fiszki z wybranego zestawu, nawet jeśli ich termin powtórki przypada w przyszłości (przydatne np. przed kolokwium lub egzaminem).
3. Kliknij **Rozpocznij test** (lub naciśnij `Enter`).
   - Jeśli żadna fiszka nie spełnia kryteriów, pod przyciskiem pojawi się odpowiedni komunikat (*„Brak fiszek do powtórki”*, *„Brak fiszek do powtórki w tym zestawie”* albo *„Ten zestaw jest pusty”*).

### Zarządzanie zestawami fiszek
Aby utworzyć zestaw tematyczny lub przypisać do niego fiszki, kliknij przycisk **Zarządzaj zestawami…** obok listy zestawów. Otworzy się okno modalne **Zestawy fiszek**.

![Okno modalne Zestawy fiszek – lista zestawów po lewej i przypisywanie fiszek po prawej](screenshots/06-zestawy-fiszek.png)

#### Operacje na zestawach (lewy panel „Zestawy”)
- **Nowy…** — otwiera okno dialogowe do wpisania nazwy nowego zestawu (pusta nazwa powoduje wyświetlenie ostrzeżenia *„Nazwa zestawu jest wymagana.”*).
- **Zmień nazwę…** — zmienia nazwę zestawu zaznaczonego na liście.
- **Usuń** — usuwa zaznaczony zestaw po potwierdzeniu. **Usunięcie zestawu nie usuwa samych fiszek** — wszystkie fiszki nadal pozostają w bazie aplikacji (zakładka *Przeglądanie*).

#### Przypisywanie fiszek do zestawu (prawy panel)
1. Kliknij wybrany zestaw na liście po lewej stronie — nagłówek po prawej zmieni się na *„Fiszki w zestawie „…””*, a pola wyboru pokażą bieżący skład zestawu.
2. Zaznacz lub odznacz pola wyboru przy fiszkach na liście po prawej stronie.
3. Kliknij **Zapisz przypisanie**, aby zatwierdzić zmiany w bazie. Na dole pojawi się komunikat *„Zapisano zestaw „…”: fiszek N.”*.
4. Zamknij okno **Zestawy fiszek** krzyżykiem okna — lista zestawów w zakładce *Powtórka fiszek* odświeży się automatycznie.

### Przebieg sesji powtórki krok po kroku

1. **Wyświetlenie awersu:** po rozpoczęciu testu na górze widać licznik postępu (np. *Fiszka 1 z 2*), a poniżej wyrenderowany awers (z pogrubieniem, pochyleniem i podkreśleniem) oraz przycisk **Pokaż odpowiedź**.

![Powtórka fiszek – wyświetlony awers przed odsłonięciem odpowiedzi](screenshots/07-powtorka-awers.png)

2. **Odsłonięcie odpowiedzi i ocena:** spróbuj przypomnieć sobie odpowiedź w pamięci, a następnie kliknij **Pokaż odpowiedź**. Pojawi się sformatowany rewers, przypisany obrazek (jeśli istnieje) oraz cztery przyciski oceny z podglądem dokładnego czasu, za jaki dana fiszka wróci:

![Powtórka fiszek – odsłonięty rewers z obrazkiem i czterema przyciskami oceny](screenshots/08-powtorka-odpowiedz-ocena.png)

3. **Wybierz jedną z 4 ocen:**

| Przycisk oceny | Kiedy wybrać | Jak wpływa na harmonogram |
|---|---|---|
| **Nie pamiętam** | Całkowity brak znajomości lub błąd | Zeruje postęp nauki, obniża współczynnik łatwości o `0,20` (min. `1,3`) i planuje powtórkę za **5 min** — fiszka **wraca na koniec bieżącej sesji**. |
| **Trudno** | Odpowiedź poprawna, ale z dużym wysiłkiem | Obniża współczynnik łatwości o `0,15` (min. `1,3`). W fazie nauki prowadzi przez kroki **10 min → 15 min → 20 min → 1 dzień** (dopóki interwał wynosi 0, fiszka wraca na koniec sesji); dla fiszki utrwalonej wydłuża odstęp (`round(odstęp · 1,2)`, min. +1 dzień). |
| **Dobrze** | Standardowa poprawna odpowiedź | Zachowuje współczynnik łatwości. Dla nowej fiszki pierwszy raz daje **10 min** (wraca w tej sesji), kolejny daje **1 dzień**, następnie **6 dni**, a potem `round(odstęp · EF)` (min. +1 dzień). |
| **Łatwo** | Natychmiastowa, bezproblemowa odpowiedź | Podnosi współczynnik łatwości o `0,15`. Nową fiszkę od razu przenosi na **4 dni** (bez powrotu w bieżącej sesji); przy odstępie `1 dzień` daje **8 dni**, a później `round(odstęp · EF · 1,3)` (min. +1 dzień). |

> **Wskazówka:** Jeśli podczas sesji zobaczysz, że łączna liczba fiszek w liczniku (np. *z 2* → *z 3*) rośnie, to normalne zachowanie — fiszki ocenione w fazie nauki (z podglądem w minutach, np. `5 min` lub `10 min`) wracają na koniec bieżącej kolejki, abyś utrwalił je jeszcze w tej samej sesji.

4. **Podsumowanie sesji:** po zatwierdzeniu wszystkich fiszek na co najmniej kolejny dzień wyświetla się ekran **Koniec powtórki** z liczbą ocen w sesji, odsetkiem ocen zaliczających (wszystkie poza *Nie pamiętam*) oraz rozbiciem na poszczególne przyciski. Kliknij **Wróć**, aby wrócić do wyboru zestawu.

![Ekran podsumowania po zakończeniu powtórki fiszek](screenshots/09-powtorka-podsumowanie.png)

---

## 7. Zakładka „Quizy” {#quizy}

Zakładka **Quizy** służy do tworzenia zestawów pytań testowych wielokrotnego wyboru (1 odpowiedź poprawna + od 1 do 3 odpowiedzi błędnych).

![Zakładka Quizy – lista quizów po lewej, tabela pytań oraz formularz pytania po prawej](screenshots/10-quizy-zarzadzanie.png)

### Panel lewy: zarządzanie listą quizów
Na liście **Quizy** każdy element pokazuje nazwę quizu oraz w nawiasie liczbę przypisanych pytań, np. `Biologia – budowa komórki (2)`.
- **Nowy…** — tworzy nowy, pusty quiz o wpisanej nazwie i od razu go zaznacza.
- **Zmień nazwę…** — zmienia nazwę wybranego quizu.
- **Usuń** — usuwa wybrany quiz **wraz ze wszystkimi jego pytaniami i obrazkami** (po wyświetleniu okna potwierdzenia podającego liczbę usuwanych pytań).
- **Import CSV…** — wczytuje plik CSV i tworzy **nowy quiz o nazwie tego pliku** (bez rozszerzenia `.csv`).
- **Eksport CSV…** — zapisuje pytania zaznaczonego quizu do pliku CSV (domyślna nazwa `<nazwa quizu>.csv`).

### Panel prawy (góra): tabela pytań wybranego quizu
- Wyświetla kolumny **Pytanie** (bez znaczników formatowania) oraz **Poprawna odpowiedź**.
- Zaznacz pytanie i kliknij **Edytuj** (albo kliknij wiersz **dwukrotnie**), aby wczytać je do formularza poniżej.
- Zaznacz pytanie i kliknij **Usuń pytanie**, aby usunąć je po potwierdzeniu.

### Panel prawy (dół): dodawanie i edycja pytania
Formularz jest aktywny po wybraniu dowolnego quizu z listy po lewej stronie.

1. **Formatowanie treści pytania:** nad polem tekstowym znajduje się pasek *Formatowanie zaznaczonego tekstu pytania:* z przyciskami **B**, **I**, **U** (działają tak samo jak przy fiszkach i obsługują pole **Treść pytania**).
2. **Treść pytania** *(wymagana)* — wielowierszowe pole z treścią pytania.
3. **Poprawna odpowiedź** *(wymagana)* — właściwa odpowiedź.
4. **Błędne odpowiedzi:**
   - **Błędna odpowiedź 1 (wymagana)** — co najmniej jedna błędna opcja jest obowiązkowa.
   - **Błędna odpowiedź 2 (opcjonalna)** oraz **Błędna odpowiedź 3 (opcjonalna)** — dodatkowe dystraktory (łącznie pytanie może mieć od 2 do 4 opcji odpowiedzi).
5. **Obrazek** *(opcjonalnie)* — przyciski **Wybierz obrazek** oraz **Usuń obrazek** (formaty `PNG`, `JPG/JPEG`, `GIF`, `BMP`, maks. `20 MB`).
6. Kliknij **Zapisz pytanie** (w trybie edycji dostępny jest też przycisk **Anuluj edycję**).

#### Reguły sprawdzane przy zapisie pytania
- Treść pytania, poprawna odpowiedź i co najmniej jedna błędna odpowiedź nie mogą być puste.
- **Odpowiedzi nie mogą się powtarzać** (porównywane są bez uwzględniania wielkości liter i spacji na brzegach) — w razie duplikatu aplikacja wyświetli komunikat *„Odpowiedzi nie mogą się powtarzać: …”*.
- Podobnie jak przy fiszkach, edycja istniejącego pytania zachowuje jego dotychczasowy stan powtórek.

---

## 8. Zakładka „Rozwiązywanie quizu” {#rozwiazywanie-quizu}

Zakładka **Rozwiązywanie quizu** pozwala sprawdzać wiedzę w formie testu jednokrotnego wyboru zintegrowanego z harmonogramem powtórek.

### Wybór quizu

![Ekran startowy zakładki Rozwiązywanie quizu](screenshots/11-quiz-rozwiazywanie-start.png)

1. Z listy rozwijanej **Quiz:** wybierz quiz do rozwiązania (przy każdej nazwie widać łączną liczbę pytań, np. *Biologia – budowa komórki (2 pytań)*).
2. Pole wyboru **Tylko pytania do powtórki**:
   - **Zaznaczone** *(domyślnie)* — wyświetla tylko pytania, których termin powtórki już nadszedł.
   - **Odznaczone** — pozwala rozwiązać wszystkie pytania w quizie niezależnie od ich harmonogramu.
3. Kliknij **Rozpocznij quiz**.
   - Jeśli quiz nie ma żadnych pytań albo żadne pytanie nie wymaga jeszcze powtórki, pojawi się komunikat *„Brak pytań do powtórki w tym quizie”* lub *„Ten quiz nie ma pytań”*.

### Odpowiadanie na pytania

![Rozwiązywanie quizu – pytanie z formatowaniem tekstu, obrazkiem i losową kolejnością opcji](screenshots/12-quiz-rozwiazywanie-pytanie.png)

1. Na ekranie widoczny jest licznik (np. *Pytanie 1 z 2*), sformatowana treść pytania, opcjonalny obrazek oraz przyciski z odpowiedziami ułożone w **losowej kolejności** przy każdym podejściu.
2. Kliknij wybraną odpowiedź — aplikacja natychmiast zablokuje przyciski i pokaże wynik:
   - **Odpowiedź poprawna:** wybrany przycisk podświetla się na **zielono**, pojawia się zielony komunikat *„Dobrze! Powtórka tego pytania za …”*, a w algorytmie powtórek zapisywana jest ocena **Dobrze**.

![Rozwiązywanie quizu – natychmiastowa informacja zwrotna po poprawnej odpowiedzi](screenshots/13-quiz-rozwiazywanie-odpowiedz.png)

   - **Odpowiedź błędna:** wybrany błędny przycisk podświetla się na **czerwono**, właściwa odpowiedź na **zielono**, a czerwony komunikat wskazuje poprawną odpowiedź oraz termin ponownej powtórki (*„Błąd. Poprawna odpowiedź: … Powtórka tego pytania za 5 min.”*). W algorytmie zapisywana jest ocena **Nie pamiętam**, a pytanie **wraca na koniec kolejki bieżącego quizu**, abyś mógł odpowiedzieć na nie ponownie przed zakończeniem sesji.

![Rozwiązywanie quizu – podświetlenie błędnej i poprawnej odpowiedzi oraz ponowne dodanie pytania do kolejki](screenshots/14-quiz-rozwiazywanie-blad.png)

3. Kliknij **Dalej** (lub **Zakończ** na ostatnim pytaniu w kolejce), aby przejść dalej.
4. Po zakończeniu wszystkich pytań wyświetla się ekran **Koniec quizu** z liczbą i procentem poprawnych odpowiedzi oraz przyciskiem **Wróć**.

![Ekran podsumowania po ukończeniu quizu](screenshots/15-quiz-podsumowanie.png)

---

## 9. Import i eksport CSV (fiszki i quizy) {#import-eksport-csv}

Aplikacja korzysta ze standardowego formatu CSV zgodnego z RFC 4180, w kodowaniu **UTF-8** (przy eksporcie dopisywany jest znacznik BOM, dzięki czemu polskie znaki otwierają się poprawnie w programach arkuszowych).

### Fiszki (zakładka „Przeglądanie”: `Importuj CSV` / `Eksportuj CSV`)
- **Nagłówek pliku:**
  ```csv
  front,back,imagePath,imageData
  ```
- **Przykład:**
  ```csv
  front,back,imagePath,imageData
  kot,cat,,
  "Stolica Polski, miasto",Warszawa,,
  ```
- Pola zawierające przecinek, cudzysłów lub przejście do nowej linii muszą być ujęte w cudzysłowy `"..."` (cudzysłów wewnątrz tekstu zapisujemy podwójnie `""`).
- Przy **imporcie** akceptowane są również starsze pliki bez kolumn `imagePath` i `imageData` oraz pliki bez wiersza nagłówka.

### Quizy (zakładka „Quizy”: `Import CSV…` / `Eksport CSV…`)
- **Nagłówek pliku:**
  ```csv
  question,correct,wrong1,wrong2,wrong3,imagePath,imageData
  ```
- **Przykład:**
  ```csv
  question,correct,wrong1,wrong2,wrong3,imagePath,imageData
  Stolica <b>Polski</b>?,Warszawa,Kraków,Gdańsk,,,
  ```
- Kolumny `question`, `correct` i `wrong1` są wymagane; pozostałe mogą pozostać puste.
- Import quizu zawsze tworzy **nowy quiz o nazwie importowanego pliku** (bez rozszerzenia `.csv`).

### Obrazki i ograniczenia eksportu CSV
- **Samowystarczalne przenoszenie:** podczas eksportu obrazki są kodowane w Base64 w kolumnie `imageData` (format rozpoznawany jest po rozszerzeniu z `imagePath`), więc jeden plik `.csv` wystarcza do przeniesienia fiszek lub quizu wraz z grafikami na inny komputer. Przy imporcie obrazki trafiają do `~/.fishquiz/images/` pod nowymi nazwami.
- **Czego CSV nie zawiera:** eksport nie zapisuje **postępu powtórek** (dat, interwałów) ani **przypisania fiszek do zestawów**.
- **Obsługa błędnych wierszy:** błędny wiersz (np. brak wymaganego pola, niepoprawny cudzysłów, powtórzone odpowiedzi w quizie, uszkodzone dane Base64, nieobsługiwany format obrazu) jest pomijany, a pozostałe poprawne wiersze importują się normalnie. Po imporcie aplikacja pokazuje podsumowanie z listą pominiętych wierszy i ich numerami linii.
- **Praca z Excelem i LibreOffice:**
  - Polski Excel domyślnie oczekuje średnika `;`, dlatego plik CSV otwieraj przez **Dane → Z tekstu/CSV** (kodowanie UTF-8, separator przecinek).
  - **Uwaga na duże obrazki w Excelu:** Excel ogranicza długość komórki do **32 767 znaków**, dlatego nie edytuj ani nie zapisuj w nim plików CSV zawierających większe obrazki w `imageData` (może to uciąć dane grafiki). Do podglądu lub ręcznej edycji takich plików lepiej użyć LibreOffice Calc albo zwykłego edytora tekstu obsługującego UTF-8.

---

## 10. Dane aplikacji, kopie zapasowe i rozwiązywanie problemów {#dane-i-kopie}

### Gdzie aplikacja przechowuje Twoje dane
Wszystkie pliki znajdują się w katalogu domowym użytkownika w folderze **`~/.fishquiz/`** (na Linuksie np. `/home/jan/.fishquiz/`, na Windows `C:\Users\<nazwa>\.fishquiz\`):

| Ścieżka | Zawartość |
|---|---|
| `~/.fishquiz/database.db` | Lokalna baza SQLite (fiszki, zestawy, quizy, pytania, historia i terminy powtórek) |
| `~/.fishquiz/images/` | Kopie obrazków używanych w fiszkach i pytaniach (pod unikalnymi nazwami UUID) |
| `~/.fishquiz/backups/` | Automatyczne kopie zapasowe samej bazy w formacie `database-RRRR-MM-DD.db` |

### Przywracanie kopii zapasowej i przenoszenie danych
- **Automatyczne kopie:** przy pierwszym uruchomieniu programu danego dnia tworzona jest kopia bazy `database-RRRR-MM-DD.db`; aplikacja automatycznie utrzymuje **7 najnowszych** kopii.
- **Przywrócenie wcześniejszego stanu bazy:**
  1. Zamknij aplikację FishQuiz.
  2. Skopiuj wybrany plik z `~/.fishquiz/backups/database-RRRR-MM-DD.db` w miejsce `~/.fishquiz/database.db` (zachowując wcześniej kopię aktualnego pliku na wszelki wypadek).
  3. Uruchom aplikację ponownie.
- **Ważne o obrazkach:** automatyczna kopia w `backups/` obejmuje wyłącznie plik `database.db`, **nie** obejmuje katalogu `images/`. Aby zrobić pełną kopię zapasową lub przenieść całość nauki (wraz z postępem, zestawami i obrazkami) na inny komputer, zamknij aplikację i skopiuj cały folder `~/.fishquiz/`.

### Obsługa błędów i typowe problemy
- **Okno błędu w trakcie pracy:** jeśli operacja na bazie lub plikach się nie powiedzie, pojawi się okno **Błąd** z czytelnym komunikatem po polsku i przyciskiem rozwinięcia szczegółów technicznych.
- **Błąd otwarcia bazy przy starcie:** jeśli inna instancja FishQuiz już używa bazy danych lub brakuje uprawnień zapisu do `~/.fishquiz/`, przy uruchomieniu pojawi się komunikat *„Nie udało się otworzyć lokalnej bazy danych.”* i program zakończy działanie. Zamknij drugie okno aplikacji (lub sprawdź uprawnienia do katalogu) i uruchom program ponownie.
- **Niepoprawny plik obrazu:** jeśli przy dodawaniu obrazka pojawi się błąd, upewnij się, że plik ma rozmiar poniżej **20 MB** oraz jest prawdziwym obrazem w formacie PNG, JPG/JPEG, GIF lub BMP (sama zmiana rozszerzenia np. pliku tekstowego na `.png` zostanie odrzucona).
