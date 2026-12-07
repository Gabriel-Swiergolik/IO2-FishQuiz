package pl.pcz.io2.fishquizfrontend.util;

import javafx.scene.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RichTextFormatterTest {

    @Test
    void toPlainTextStripsFormattingTags() {
        assertEquals("kot i pies", RichTextFormatter.toPlainText("<b>kot</b> i <i><u>pies</u></i>"));
        assertEquals("", RichTextFormatter.toPlainText(null));
    }

    @Test
    void toTextNodesAppliesNestedStyles() {
        List<Text> nodes = RichTextFormatter.toTextNodes("A <b>B <i><u>C</u></i></b> D", "quiz-back");

        assertEquals(4, nodes.size());
        assertEquals("A ", nodes.get(0).getText());
        assertEquals("", nodes.get(0).getStyle());
        assertFalse(nodes.get(0).isUnderline());

        assertEquals("B ", nodes.get(1).getText());
        assertTrue(nodes.get(1).getStyle().contains("-fx-font-weight: bold;"));
        assertFalse(nodes.get(1).isUnderline());

        assertEquals("C", nodes.get(2).getText());
        assertTrue(nodes.get(2).getStyle().contains("-fx-font-weight: bold;"));
        assertTrue(nodes.get(2).getStyle().contains("-fx-font-style: italic;"));
        assertTrue(nodes.get(2).isUnderline());

        assertEquals(" D", nodes.get(3).getText());
        assertEquals("", nodes.get(3).getStyle());
        assertFalse(nodes.get(3).isUnderline());
    }
}