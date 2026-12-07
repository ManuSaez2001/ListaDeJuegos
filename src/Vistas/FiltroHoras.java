package Vistas;

import java.util.Objects;
import java.util.regex.Pattern;
import javax.swing.UIManager;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

/**
 * Filtro del campo de horas jugadas: solo admite digitos y una coma decimal, con como mucho
 * 5 digitos enteros y 2 decimales ("42", "42,5"). Cualquier cambio (teclear o pegar) que deje
 * otra cosa no se aplica y suena el aviso del sistema.
 */
final class FiltroHoras extends DocumentFilter {

    /** Tambien vale a medio escribir: "" y "42," son validos mientras se teclea. */
    private static final Pattern PERMITIDO = Pattern.compile("\\d{0,5}(,\\d{0,2})?");

    private final JTextComponent campo;

    private FiltroHoras(JTextComponent campo) {
        this.campo = Objects.requireNonNull(campo, "campo");
    }

    /** Instala el filtro en 'campo' (su documento tiene que ser un AbstractDocument, como el de JTextField). */
    static void instalar(JTextComponent campo) {
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new FiltroHoras(campo));
    }

    @Override
    public void insertString(FilterBypass fb, int offset, String texto, AttributeSet attrs)
            throws BadLocationException {
        replace(fb, offset, 0, texto, attrs);
    }

    @Override
    public void replace(FilterBypass fb, int offset, int largo, String texto, AttributeSet attrs)
            throws BadLocationException {
        String actual = fb.getDocument().getText(0, fb.getDocument().getLength());
        // Al pegar se ignoran los espacios de los extremos ("  42 " -> "42")
        String insertado = texto == null ? "" : texto.strip();
        String nuevo = actual.substring(0, offset) + insertado + actual.substring(offset + largo);
        if (PERMITIDO.matcher(nuevo).matches()) {
            fb.replace(offset, largo, insertado, attrs);
        } else {
            UIManager.getLookAndFeel().provideErrorFeedback(campo);
        }
    }

    @Override
    public void remove(FilterBypass fb, int offset, int largo) throws BadLocationException {
        String actual = fb.getDocument().getText(0, fb.getDocument().getLength());
        String nuevo = actual.substring(0, offset) + actual.substring(offset + largo);
        // Borrar nunca deja algo invalido salvo casos raros (p. ej. quitar la coma de "12345,5")
        if (PERMITIDO.matcher(nuevo).matches()) {
            fb.remove(offset, largo);
        } else {
            UIManager.getLookAndFeel().provideErrorFeedback(campo);
        }
    }
}
