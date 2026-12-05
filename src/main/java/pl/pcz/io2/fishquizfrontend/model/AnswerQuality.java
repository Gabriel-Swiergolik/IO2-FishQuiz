package pl.pcz.io2.fishquizfrontend.model;

/**
 * Czterostopniowa ocena odpowiedzi wzorowana na podstawowym algorytmie systemu Anki.
 *
 * <p>Ocena {@link #AGAIN} oznacza brak znajomości odpowiedzi i cofa fiszkę do powtórki
 * za 5 minut. Oceny {@link #HARD} i {@link #GOOD} dla nowych fiszek prowadzą najpierw
 * przez kroki nauki w minutach (dla {@link #HARD}: 10 min → 15 min → 20 min → 1 dzień;
 * dla {@link #GOOD}: 10 min → 1 dzień), a po ich zaliczeniu wyznaczają rosnące odstępy
 * w dniach. Ocena {@link #EASY} natychmiast zatwierdza fiszkę z początkowym odstępem 4 dni.
 */
public enum AnswerQuality {
    /** 0 – „Nie pamiętam”: reset postępu i ponowna powtórka za 5 minut w bieżącej sesji. */
    AGAIN(0, "Nie pamiętam"),
    /** 1 – „Trudno”: w fazie nauki skaluje odstęp 10 min → 15 min → 20 min → 1 dzień, a po zatwierdzeniu mnoży przez 1.2 i obniża EF o 0.15. */
    HARD(1, "Trudno"),
    /** 2 – „Dobrze”: pierwsze użycie nadaje 10 min, drugie zatwierdza na 1 dzień, kolejne na 6 dni i dalej {@code round(interval * EF)}. */
    GOOD(2, "Dobrze"),
    /** 3 – „Łatwo”: natychmiastowe zatwierdzenie na 4 dni (lub bonus ×1.3 dla utrwalonych) oraz wzrost EF o 0.15. */
    EASY(3, "Łatwo");

    private final int value;
    private final String label;

    /**
     * Tworzy ocenę odpowiedzi o podanej wartości liczbowej i etykiecie interfejsu.
     *
     * @param value kod liczbowy oceny (0–3)
     * @param label czytelna etykieta po polsku wyświetlana na przycisku
     */
    AnswerQuality(int value, String label) {
        this.value = value;
        this.label = label;
    }

    /**
     * Zwraca kod liczbowy oceny.
     *
     * @return wartość liczbowa 0–3
     */
    public int getValue() {
        return value;
    }

    /**
     * Zwraca polską nazwę oceny do wyświetlenia w interfejsie użytkownika.
     *
     * @return etykieta przycisku oceny
     */
    public String getLabel() {
        return label;
    }

    /**
     * Określa, czy ocena oznacza zaliczenie fiszki w bieżącej próbie.
     *
     * @return {@code true} dla ocen {@link #HARD}, {@link #GOOD} i {@link #EASY};
     *         {@code false} dla {@link #AGAIN}
     */
    public boolean isPassing() {
        return this != AGAIN;
    }
}