package pl.pcz.io2.fishquizfrontend.model;

import com.j256.ormlite.field.DatabaseField;
import com.j256.ormlite.table.DatabaseTable;

/**
 * Tabela łącząca zestaw fiszek z fiszkami ({@code flashcard_set_items}). ORMLite nie ma złożonych kluczy, więc jest osobne id,
 * a para (setId, flashcardId) jest unikalna.
 */
@DatabaseTable(tableName = "flashcard_set_items")
public class FlashcardSetItem {
    /** Nazwa kolumny id, używana w zapytaniach DAO. */
    public static final String ID_FIELD = "id";
    /** Nazwa kolumny z id zestawu, używana w zapytaniach DAO. */
    public static final String SET_ID_FIELD = "setId";
    /** Nazwa kolumny z id fiszki, używana w zapytaniach DAO. */
    public static final String FLASHCARD_ID_FIELD = "flashcardId";
    /** Nazwa kolumny z pozycją fiszki w zestawie, używana w zapytaniach DAO. */
    public static final String ORDER_INDEX_FIELD = "orderIndex";

    @DatabaseField(generatedId = true)
    private int id;

    @DatabaseField(canBeNull = false, uniqueCombo = true)
    private int setId;

    @DatabaseField(canBeNull = false, uniqueCombo = true)
    private int flashcardId;

    @DatabaseField
    private int orderIndex;

    /** Puste powiązanie (wymagane przez ORMLite). */
    public FlashcardSetItem() {}
    /**
     * Powiązanie fiszki z zestawem.
     * @param setId id zestawu
     * @param flashcardId id fiszki
     * @param orderIndex pozycja fiszki w zestawie
     */
    public FlashcardSetItem(int setId, int flashcardId, int orderIndex) {
        this.setId = setId;
        this.flashcardId = flashcardId;
        this.orderIndex = orderIndex;
    }

    /** @return identyfikator powiązania */
    public int getId() { return id; }
    /** @param id identyfikator powiązania */
    public void setId(int id) { this.id = id; }
    /** @return id zestawu */
    public int getSetId() { return setId; }
    /** @param setId id zestawu */
    public void setSetId(int setId) { this.setId = setId; }
    /** @return id fiszki */
    public int getFlashcardId() { return flashcardId; }
    /** @param flashcardId id fiszki */
    public void setFlashcardId(int flashcardId) { this.flashcardId = flashcardId; }
    /** @return pozycja fiszki w zestawie (rosnąco = kolejność w quizie) */
    public int getOrderIndex() { return orderIndex; }
    /** @param orderIndex pozycja fiszki w zestawie */
    public void setOrderIndex(int orderIndex) { this.orderIndex = orderIndex; }
}
