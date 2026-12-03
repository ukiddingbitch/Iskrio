package sk.iskrio.studio;
import org.junit.Test;import static org.junit.Assert.*;

public class OcrModelSelectionTest {
 @Test public void choosesMeasuredModelsFromDistinctiveEvidence(){assertEquals("CzechBest",OcrModelSelection.precision("PŘÍLIŠ žluťoučký kůň"));assertEquals("PolishBest",OcrModelSelection.precision("Łódź, zażółć gęślą jaźń"));assertEquals("GermanBest",OcrModelSelection.precision("Grüße aus Köln"));assertEquals("GermanBest",OcrModelSelection.precision("Bücher und Öl"));}
 @Test public void keepsAmbiguousLatinOnSharedModel(){for(String s:new String[]{"Dobrý deň, krásny svet.","ľudia a kôň", "Keep original words 123", "Örebro", "Život, šťastie a čokoláda"})assertNull(s,OcrModelSelection.precision(s));}
 @Test public void keepsMixedScriptsAndLanguagesOnSharedModel(){for(String s:new String[]{"Přečti Łódź", "Grüße Příliš", "Книга Straße", "Příliš ľudia"})assertNull(s,OcrModelSelection.precision(s));}
}
