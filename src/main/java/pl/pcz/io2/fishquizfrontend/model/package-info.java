/**
 * Encje ORMLite zapisywane w bazie SQLite.
 *
 * <p>Wspólną bazą stanu powtórek (odstęp, liczba powtórzeń, współczynnik łatwości, termin) jest {@code Reviewable}; dziedziczą po niej {@code Flashcard} i {@code QuizQuestion}. {@code FlashcardSet} i {@code FlashcardSetItem} opisują zestawy fiszek, {@code Quiz} grupuje pytania wielokrotnego wyboru, a {@code AnswerQuality} to czterostopniowa skala ocen.
 */
package pl.pcz.io2.fishquizfrontend.model;
