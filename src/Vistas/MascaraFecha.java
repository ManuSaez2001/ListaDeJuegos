package Vistas;

import java.util.Objects;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.JTextComponent;

/**
 * Mascara dd/MM/yyyy para un campo de fecha: solo admite digitos (maximo 8) y escribe las
 * barras solas. Cualquier cambio (teclear, pegar, borrar o el texto que pone el datepicker)
 * se reduce a sus digitos y se vuelve a formatear, asi el campo nunca tiene otra forma.
 * <ul>
 * <li>Al escribir el 2.º o el 4.º digito se añade la barra siguiente ("17" pasa a "17/").</li>
 * <li>Borrar una barra en medio borra tambien el digito anterior (si no, volveria a aparecer);
 * la barra del final se borra sola.</li>
 * <li>Escribir algo que no es un digito no cambia nada y suena el aviso del sistema (salvo "/",
 * que se ignora en silencio).</li>
 * </ul>
 */
final class MascaraFecha extends DocumentFilter {

    private static final int MAX_DIGITOS = 8;

    private final JTextComponent campo;

    MascaraFecha(JTextComponent campo) {
        this.campo = Objects.requireNonNull(campo, "campo");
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
        String insertado = texto == null ? "" : texto;
        if (!insertado.isEmpty() && digitos(insertado).isEmpty()) {
            // Una "/" escrita por costumbre se ignora sin avisar: las barras ya se ponen solas
            if (!insertado.chars().allMatch(c -> c == '/')) {
                UIManager.getLookAndFeel().provideErrorFeedback(campo);
            }
            return;
        }
        String nuevo = actual.substring(0, offset) + insertado + actual.substring(offset + largo);
        int digitosAntesDelCursor = digitos(actual.substring(0, offset) + insertado).length();
        aplicar(fb, actual, nuevo, digitosAntesDelCursor, !insertado.isEmpty());
    }

    @Override
    public void remove(FilterBypass fb, int offset, int largo) throws BadLocationException {
        String actual = fb.getDocument().getText(0, fb.getDocument().getLength());
        if (largo == 1 && actual.charAt(offset) == '/' && offset > 0 && offset < actual.length() - 1) {
            // Una barra en medio volveria a aparecer al formatear: se borra tambien el digito
            // anterior. La barra final ("17/06/") si se borra sola.
            offset--;
            largo++;
        }
        String nuevo = actual.substring(0, offset) + actual.substring(offset + largo);
        aplicar(fb, actual, nuevo, digitos(actual.substring(0, offset)).length(), false);
    }

    private void aplicar(FilterBypass fb, String actual, String nuevo, int digitosAntesDelCursor,
                         boolean escribiendo) throws BadLocationException {
        String d = digitos(nuevo);
        if (d.length() > MAX_DIGITOS) {
            d = d.substring(0, MAX_DIGITOS);
        }
        String formateado = formatear(d, escribiendo);
        if (!formateado.equals(actual)) {
            fb.replace(0, actual.length(), formateado, null);
        }
        int cursor = posicion(formateado, Math.min(digitosAntesDelCursor, d.length()));
        // El caret se mueve despues de que el documento termine de notificar el cambio
        SwingUtilities.invokeLater(() -> campo.setCaretPosition(Math.min(cursor, campo.getDocument().getLength())));
    }

    /** "17062024" -> "17/06/2024"; escribiendo, "17" -> "17/" y "1706" -> "17/06/". */
    static String formatear(String digitos, boolean barraFinal) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < digitos.length(); i++) {
            if (i == 2 || i == 4) {
                sb.append('/');
            }
            sb.append(digitos.charAt(i));
        }
        if (barraFinal && (digitos.length() == 2 || digitos.length() == 4)) {
            sb.append('/');
        }
        return sb.toString();
    }

    /** Posicion en 'texto' justo despues de 'n' digitos (y de la barra que los siga). */
    private static int posicion(String texto, int n) {
        int vistos = 0;
        int i = 0;
        while (i < texto.length() && vistos < n) {
            if (Character.isDigit(texto.charAt(i))) {
                vistos++;
            }
            i++;
        }
        while (n > 0 && i < texto.length() && texto.charAt(i) == '/') {
            i++;
        }
        return i;
    }

    private static String digitos(String s) {
        StringBuilder sb = new StringBuilder();
        for (char c : s.toCharArray()) {
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
