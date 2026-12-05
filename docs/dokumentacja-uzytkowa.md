# Dokumentacja użytkowa {#dokumentacja_uzytkowa}

FishQuiz pomaga uczyć się z fiszek i quizów. Aplikacja sama pilnuje, kiedy wrócić do danej fiszki
lub pytania (powtórki w rosnących odstępach), działa bez Internetu, a Twoje dane zostają na Twoim komputerze.

## Okno główne
Na górze jest pięć zakładek:

| Zakładka | Do czego służy |
|---|---|
| Dodawanie fiszek | tworzenie i edycja fiszek |
| Przeglądanie | lista fiszek, wyszukiwanie, edycja, usuwanie, import i eksport CSV |
| Powtórka fiszek | nauka fiszek, które są „na dziś”, także w ramach jednego zestawu |
| Quizy | tworzenie quizów i pytań, import i eksport CSV |
| Rozwiązywanie quizu | rozwiązywanie quizu z oceną odpowiedzi |

## Dodawanie fiszki
1. Otwórz zakładkę **Dodawanie fiszek**.
2. Wpisz **Awers** (np. słówko) i **Rewers** (np. tłumaczenie). Oba pola są wymagane.
3. Opcjonalnie kliknij **Wybierz obrazek** (PNG, JPG, GIF lub BMP, najwyżej 20 MB). **Usuń obrazek** usuwa obrazek z fiszki.
4. Kliknij **Zapisz w lokalnej bazie**.

Podczas edycji istniejącej fiszki przycisk **Anuluj edycję** wraca do dodawania nowej. Edycja nie zeruje
postępu w nauce.

### Formatowanie tekstu
Zaznacz fragment tekstu i kliknij **B** (pogrubienie), **I** (pochylenie) lub **U** (podkreślenie) pod polem.
Bez zaznaczenia przycisk wstawia parę znaczników, a kursor ląduje między nimi. W treści pojawiają się znaczniki
`<b>…</b>`, `<i>…</i>`, `<u>…</u>`; można je łączyć i zagnieżdżać, a w widoku nauki są pokazane jako sformatowany tekst.
To samo dotyczy treści pytań i odpowiedzi w quizach.

## Przeglądanie fiszek
- Tabela pokazuje fiszki wraz z terminem **Następna powtórka**.
- Pole **Szukaj w awersie i rewersie…** filtruje listę; kolumny można sortować.
- **Edytuj** (albo dwukrotne kliknięcie wiersza) otwiera fiszkę w zakładce dodawania.
- **Usuń** (albo klawisz Delete) usuwa fiszkę po potwierdzeniu.
- **Import CSV…** i **Eksport CSV…** wczytują i zapisują fiszki w pliku CSV razem z obrazkami.
  Po imporcie aplikacja pokazuje, ile wierszy pominęła i dlaczego.

## Powtórka fiszek
1. W zakładce **Powtórka fiszek** wybierz **Zestaw** albo zostaw wszystkie fiszki.
2. Zaznacz **Tylko fiszki do powtórki**, żeby uczyć się tylko tych, których termin już minął (odznacz, by przejrzeć cały zestaw).
3. Kliknij **Rozpocznij test**. Pojawia się awers; **Pokaż odpowiedź** odsłania rewers.
4. Oceń odpowiedź: **Nie pamiętam**, **Trudno**, **Dobrze** albo **Łatwo**. Fiszka, której nauka dopiero się zaczyna,
   może wrócić jeszcze w tej samej sesji.
5. Na końcu zobaczysz podsumowanie; **Wróć** wraca do wyboru.

### Zestawy fiszek
Przycisk **Zarządzaj zestawami…** otwiera okno: po lewej lista zestawów (**Nowy…**, **Zmień nazwę…**, **Usuń**),
po prawej fiszki do przypisania; **Zapisz przypisanie** zatwierdza wybór. Usunięcie zestawu nie usuwa fiszek.

## Quizy
Quiz to zestaw pytań wielokrotnego wyboru.
1. W zakładce **Quizy** utwórz quiz (**Nowy…**), zmień jego nazwę lub usuń.
2. Dodaj pytanie: **Treść pytania**, **Poprawna odpowiedź** i od 1 do 3 błędnych odpowiedzi
   (pierwsza wymagana, pozostałe opcjonalne). Odpowiedzi nie mogą się powtarzać. Możesz dodać obrazek
   i sformatować tekst. **Zapisz pytanie** zatwierdza, **Usuń pytanie** usuwa zaznaczone.
3. **Importuj CSV** tworzy nowy quiz o nazwie pliku, **Eksportuj CSV** zapisuje wybrany quiz.

### Rozwiązywanie
1. W zakładce **Rozwiązywanie quizu** wybierz quiz. Opcja **Tylko pytania do powtórki** ogranicza pytania
   do tych, których termin już nadszedł.
2. Kliknij **Rozpocznij quiz**. Opcje odpowiedzi są w losowej kolejności; po wyborze aplikacja od razu pokazuje,
   czy odpowiedź była poprawna. **Dalej** przechodzi do następnego pytania.
3. Poprawna odpowiedź liczy się jak ocena „Dobrze”, błędna jak „Nie pamiętam”; błędnie odpowiedziane pytanie wraca
   na koniec sesji. Na końcu pojawia się wynik; **Wróć** wraca do wyboru quizu.

## Import i eksport CSV
- Pliki CSV są w UTF-8. Pierwszy wiersz to nagłówek (fiszki: `front,back,imagePath,imageData`;
  quizy: `question,correct,wrong1,wrong2,wrong3,imagePath,imageData`).
- Pole zawierające przecinek, cudzysłów lub nową linię musi być w cudzysłowach (cudzysłów w środku podwajamy).
- Obrazki są zapisywane w pliku (kolumna `imageData`), więc jeden plik CSV wystarcza, by przenieść fiszki na inny komputer.
- Postęp nauki i przypisanie do zestawów nie są eksportowane.
- Błędne wiersze są pomijane, a reszta pliku się importuje; podsumowanie wymienia pominięte wiersze.
- Excel z polskimi ustawieniami otwieraj przez *Dane → Z tekstu/CSV*; LibreOffice sam zapyta o separator.
  Nie zapisuj w Excelu plików z dużymi obrazkami (komórki są tam ograniczone do 32 767 znaków).

## Twoje dane i kopie zapasowe
Wszystko leży w katalogu `~/.fishquiz/`: baza `database.db`, obrazki w `images/` oraz kopie w `backups/`
(jedna dziennie, siedem ostatnich). Aby wrócić do wcześniejszego stanu, zamknij aplikację
i skopiuj wybraną kopię jako `database.db`. Kopia obejmuje tylko bazę; obrazki zachowasz kopiując cały katalog
`images/` albo eksportując dane do CSV.

## Gdy coś pójdzie nie tak
Błędy są pokazywane w oknie z opisem po polsku i szczegółami do rozwinięcia. Gdy aplikacja nie może otworzyć
bazy, informuje o tym przy starcie i zamyka się.
