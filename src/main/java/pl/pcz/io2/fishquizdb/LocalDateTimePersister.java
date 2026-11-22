package pl.pcz.io2.fishquizdb;

import com.j256.ormlite.field.FieldType;
import com.j256.ormlite.field.SqlType;
import com.j256.ormlite.field.types.StringType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Zapis {@link LocalDateTime} w kolumnie tekstowej SQLite dla ORMLite.
 *
 * <p>Daty i godziny są zapisywane w formacie ISO ({@code yyyy-MM-dd'T'HH:mm:ss}), który
 * zachowuje porządek chronologiczny przy porównaniach tekstowych ({@code <=}) w SQL.
 * Przy odczycie obsługiwany jest również starszy format samej daty ({@code yyyy-MM-dd}).
 */
public class LocalDateTimePersister extends StringType {
    private static final LocalDateTimePersister SINGLETON = new LocalDateTimePersister();
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private LocalDateTimePersister() {
        super(SqlType.STRING, new Class<?>[] { LocalDateTime.class });
    }

    /**
     * Zwraca jedyną instancję persistera wymaganą przez ORMLite.
     *
     * @return instancja persistera {@code LocalDateTimePersister}
     */
    public static LocalDateTimePersister getSingleton() {
        return SINGLETON;
    }

    /**
     * Zamienia obiekt {@link LocalDateTime} na tekst ISO przed zapisem do bazy.
     *
     * @param fieldType opis pola ORMLite (nieużywany)
     * @param javaObject wartość pola typu {@link LocalDateTime}
     * @return data i godzina jako tekst {@code yyyy-MM-dd'T'HH:mm:ss}
     */
    @Override
    public Object javaToSqlArg(FieldType fieldType, Object javaObject) {
        return ((LocalDateTime) javaObject).format(FORMATTER);
    }

    /**
     * Odczytuje datę i godzinę zapisaną jako tekst ISO w bazie danych.
     * Dla zachowania kompatybilności wstecznej wartości w formacie {@code yyyy-MM-dd}
     * są zamieniane na początek dnia ({@code 00:00:00}).
     *
     * @param fieldType opis pola ORMLite (nieużywany)
     * @param sqlArg wartość tekstowa z bazy
     * @param columnPos numer kolumny (nieużywany)
     * @return odczytany obiekt {@link LocalDateTime}
     */
    @Override
    public Object sqlArgToJava(FieldType fieldType, Object sqlArg, int columnPos) {
        String text = (String) sqlArg;
        if (text.length() == 10) {
            return LocalDate.parse(text, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
        }
        return LocalDateTime.parse(text, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }
}