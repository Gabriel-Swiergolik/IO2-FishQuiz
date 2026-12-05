package pl.pcz.io2.fishquizfrontend.util;

import javafx.scene.control.IndexRange;
import javafx.scene.control.TextInputControl;
import javafx.scene.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Obsługa podstawowego formatowania tekstu w fiszkach: pogrubienia ({@code <b>...</b>}),
 * pochylenia ({@code <i>...</i>}) oraz podkreślenia ({@code <u>...</u>}).
 *
 * <p>Zapewnia:
 * <ul>
 *   <li>owijanie zaznaczonego fragmentu tekstu w kontrolkach edycyjnych JavaFX,</li>
 *   <li>parsowanie znaczników (w tym zagnieżdżonych) do węzłów {@link Text} dla {@code TextFlow},</li>
 *   <li>usuwanie znaczników do postaci czystego tekstu (walidacja, tabela, wyszukiwanie).</li>
 * </ul>
 */
public final class RichTextFormatter {
    private static final Pattern TAG_PATTERN = Pattern.compile("<(/?)([biuBIU])>");

    private RichTextFormatter() {}

    /**
     * Otacza zaznaczony tekst w kontrolce podanym znacznikiem formatującym (np. {@code "b"},
     * {@code "i"}, {@code "u"}). Jeśli nic nie zaznaczono, wstawia pustą parę znaczników
     * i umieszcza kursor między nimi.
     *
     * @param control pole tekstowe ({@code TextField} lub {@code TextArea})
     * @param tag nazwa znacznika bez nawiasów ostrych ({@code "b"}, {@code "i"} lub {@code "u"})
     */
    public static void wrapSelection(TextInputControl control, String tag) {
        if (control == null || tag == null || tag.isBlank()) {
            return;
        }
        String open = "<" + tag + ">";
        String close = "</" + tag + ">";
        IndexRange selection = control.getSelection();
        String selectedText = control.getSelectedText();
        control.replaceSelection(open + selectedText + close);

        if (selectedText.isEmpty()) {
            control.positionCaret(selection.getStart() + open.length());
        } else {
            control.selectRange(selection.getStart() + open.length(),
                    selection.getStart() + open.length() + selectedText.length());
        }
    }

    /**
     * Usuwa znaczniki formatujące ({@code <b>}, {@code <i>}, {@code <u>} oraz ich zamknięcia)
     * z przekazanego tekstu.
     *
     * @param formattedText tekst mogący zawierać znaczniki formatujące (może być {@code null})
     * @return czysty tekst bez znaczników albo pusty łańcuch dla {@code null}
     */
    public static String toPlainText(String formattedText) {
        if (formattedText == null) {
            return "";
        }
        return TAG_PATTERN.matcher(formattedText).replaceAll("");
    }

    /**
     * Przetwarza tekst ze znacznikami {@code <b>}, {@code <i>}, {@code <u>} na listę
     * ostylowanych węzłów {@link Text} gotowych do wstawienia do {@code TextFlow}.
     *
     * @param formattedText tekst źródłowy ze znacznikami (może być {@code null})
     * @param baseStyleClass opcjonalna klasa CSS przypisywana każdemu węzłowi (może być {@code null})
     * @return lista węzłów {@link Text} z zastosowanym pogrubieniem, pochyleniem i podkreśleniem
     */
    public static List<Text> toTextNodes(String formattedText, String baseStyleClass) {
        List<Text> nodes = new ArrayList<>();
        if (formattedText == null || formattedText.isEmpty()) {
            return nodes;
        }

        Matcher matcher = TAG_PATTERN.matcher(formattedText);
        int boldDepth = 0;
        int italicDepth = 0;
        int underlineDepth = 0;
        int lastEnd = 0;

        while (matcher.find()) {
            if (matcher.start() > lastEnd) {
                nodes.add(styledText(formattedText.substring(lastEnd, matcher.start()),
                        boldDepth > 0, italicDepth > 0, underlineDepth > 0, baseStyleClass));
            }
            boolean closing = !matcher.group(1).isEmpty();
            String tag = matcher.group(2).toLowerCase(Locale.ROOT);
            int delta = closing ? -1 : 1;
            switch (tag) {
                case "b" -> boldDepth = Math.max(0, boldDepth + delta);
                case "i" -> italicDepth = Math.max(0, italicDepth + delta);
                case "u" -> underlineDepth = Math.max(0, underlineDepth + delta);
                default -> { }
            }
            lastEnd = matcher.end();
        }

        if (lastEnd < formattedText.length()) {
            nodes.add(styledText(formattedText.substring(lastEnd),
                    boldDepth > 0, italicDepth > 0, underlineDepth > 0, baseStyleClass));
        }
        return nodes;
    }

    private static Text styledText(String content, boolean bold, boolean italic,
                                   boolean underline, String baseStyleClass) {
        Text node = new Text(content);
        if (baseStyleClass != null && !baseStyleClass.isBlank()) {
            node.getStyleClass().add(baseStyleClass);
        }
        StringBuilder style = new StringBuilder();
        if (bold) {
            style.append("-fx-font-weight: bold;");
        }
        if (italic) {
            style.append("-fx-font-style: italic;");
        }
        if (style.length() > 0) {
            node.setStyle(style.toString());
        }
        node.setUnderline(underline);
        return node;
    }
}