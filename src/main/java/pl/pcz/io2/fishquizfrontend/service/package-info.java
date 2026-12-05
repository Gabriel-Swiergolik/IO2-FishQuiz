/**
 * Logika biznesowa niezależna od interfejsu JavaFX.
 *
 * <p>Serwisy zarządzają fiszkami, zestawami i quizami, walidują dane, importują i eksportują CSV, obsługują obrazy oraz prowadzą sesje powtórek i rozwiązywania quizów. {@code SpacedRepetitionService} wylicza terminy powtórek (schemat Anki oparty na SM-2). Dzięki braku zależności od JavaFX klasy te są testowane jednostkowo.
 */
package pl.pcz.io2.fishquizfrontend.service;
