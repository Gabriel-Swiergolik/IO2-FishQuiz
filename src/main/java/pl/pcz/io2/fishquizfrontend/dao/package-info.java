/**
 * Interfejsy dostępu do danych (DAO) i wyjątek {@code DataAccessException}.
 *
 * <p>{@code GenericDAO} definiuje podstawowe operacje CRUD, a interfejsy szczegółowe dodają zapytania domenowe (np. fiszki do powtórki). Błędy {@code SQLException} są opakowywane w niekontrolowany {@code DataAccessException}.
 */
package pl.pcz.io2.fishquizfrontend.dao;
