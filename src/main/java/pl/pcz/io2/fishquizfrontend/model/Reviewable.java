package pl.pcz.io2.fishquizfrontend.model;

import com.j256.ormlite.field.DatabaseField;
import pl.pcz.io2.fishquizdb.LocalDateTimePersister;

import java.time.LocalDateTime;

/**
 * Stan algorytmu powtórek interwałowych wspólny dla fiszek i pytań quizu.
 * Kolumny trafiają do tabeli każdej podklasy; nowy element ma współczynnik łatwości 2.5
 * i termin powtórki ustawiony na bieżącą chwilę.
 */
public abstract class Reviewable {
    /** Nazwa kolumny z datą i godziną następnej powtórki, używana w zapytaniach DAO. */
    public static final String NEXT_REVIEW_DATE_FIELD = "nextReviewDate";

    @DatabaseField(persisterClass = LocalDateTimePersister.class)
    private LocalDateTime nextReviewDate = LocalDateTime.now();

    @DatabaseField
    private int interval;

    @DatabaseField
    private int repetitions;

    @DatabaseField
    private double easinessFactor = 2.5;

    /** @return data i godzina następnej powtórki */
    public LocalDateTime getNextReviewDate() { return nextReviewDate; }
    /** @param nextReviewDate data i godzina następnej powtórki */
    public void setNextReviewDate(LocalDateTime nextReviewDate) { this.nextReviewDate = nextReviewDate; }

    /** @return bieżący odstęp między powtórkami w dniach */
    public int getInterval() { return interval; }
    /** @param interval odstęp między powtórkami w dniach */
    public void setInterval(int interval) { this.interval = interval; }

    /** @return liczba kolejnych poprawnych powtórek */
    public int getRepetitions() { return repetitions; }
    /** @param repetitions liczba kolejnych poprawnych powtórek */
    public void setRepetitions(int repetitions) { this.repetitions = repetitions; }

    /** @return współczynnik łatwości EF (co najmniej 1.3) */
    public double getEasinessFactor() { return easinessFactor; }
    /** @param easinessFactor współczynnik łatwości EF */
    public void setEasinessFactor(double easinessFactor) { this.easinessFactor = easinessFactor; }
}
