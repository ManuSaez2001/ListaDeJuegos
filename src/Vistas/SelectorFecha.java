package Vistas;

import com.github.lgooddatepicker.components.DatePicker;
import com.github.lgooddatepicker.components.DatePickerSettings;
import com.github.lgooddatepicker.components.DatePickerSettings.DateArea;
import com.github.lgooddatepicker.optionalusertools.CalendarBorderProperties;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.ArrayList;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.text.AbstractDocument;

import static Vistas.Tema.*;

/**
 * Fecha opcional con calendario desplegable (LGoodDatePicker en lib/CopyLibs) y el estilo de
 * los campos de la app (docs/UI.md). Se puede escribir la fecha (dd/MM/yyyy) o elegirla en el
 * calendario; vacio = sin fecha.
 * <p>
 * Escrita a mano:
 * <ul>
 * <li>Solo se pueden escribir digitos y las barras se ponen solas ({@link MascaraFecha}).</li>
 * <li>Solo se aceptan fechas entre {@link #MINIMA} y hoy (es la fecha en que se termino el
 * juego). Asi, mientras se escribe "2024", los años intermedios (2, 20, 202) no cuentan como
 * fechas validas.</li>
 * <li>Años de 2 digitos: 24 = 2024, 99 = 1999.</li>
 * <li>La libreria, al perder el foco, cambia un texto invalido por la ultima fecha valida (o lo
 * vacia) sin avisar; como pulsar "Guardar" quita el foco, se guardaria una fecha que el usuario
 * no escribio. Aqui el texto invalido se conserva (en rojo) y {@link #esValida()} da false.</li>
 * </ul>
 */
final class SelectorFecha extends JPanel {

    static final String FORMATO = "dd/MM/yyyy";
    private static final DateTimeFormatter MOSTRAR = DateTimeFormatter.ofPattern(FORMATO);
    /** Fecha mas antigua que se puede escribir o elegir. */
    static final LocalDate MINIMA = LocalDate.of(1970, 1, 1);
    /** Con 2 digitos, el año cae en los 100 años que empiezan 80 años antes de hoy (24 = 2024). */
    private static final int ANIOS_ATRAS_DOS_DIGITOS = 80;
    private static final int ALTO = 44;

    private final DatePicker picker;

    SelectorFecha() {
        super(new BorderLayout());
        setOpaque(false);
        picker = new DatePicker(ajustes());
        picker.setOpaque(false);
        // La libreria solo acepta el rango despues de crear el picker
        limitarRango(null);

        JTextField campo = picker.getComponentDateTextField();
        conservarTextoInvalido(campo);
        ((AbstractDocument) campo.getDocument()).setDocumentFilter(new MascaraFecha(campo));
        // La libreria le pone su propio borde: se devuelve el de FlatLaf (redondeado, como los demas campos)
        campo.setBorder(UIManager.getBorder("TextField.border"));
        estilizarCampo(campo, null);
        campo.setCaretColor(TEXTO);
        campo.setPreferredSize(new Dimension(100, ALTO));
        campo.putClientProperty("JTextField.placeholderText", "dd/mm/aaaa (opcional)");

        JButton boton = picker.getComponentToggleCalendarButton();
        boton.setText("");
        boton.setIcon(new GlyphIcon(Glifo.CALENDARIO, 18, TEXTO));
        boton.setPreferredSize(new Dimension(ALTO, ALTO));
        boton.setBackground(PANEL_SECUNDARIO);
        boton.putClientProperty("JButton.buttonType", "roundRect");
        boton.putClientProperty("JComponent.outline", BORDE);
        boton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        boton.setToolTipText("Elegir en el calendario");

        add(picker, BorderLayout.CENTER);
    }

    /** La fecha elegida, o null si el campo esta vacio. */
    LocalDate getFecha() {
        return picker.getDate();
    }

    /** Una fecha ya guardada fuera del rango (datos antiguos) amplia el rango en vez de perderse. */
    void setFecha(LocalDate fecha) {
        limitarRango(fecha);
        picker.setDate(fecha);
    }

    /**
     * false si el texto no es una fecha del rango admitido (entonces getFecha devuelve la ultima
     * fecha valida, que no es la que se ve escrita).
     */
    boolean esValida() {
        return picker.isTextFieldValid();
    }

    /** Texto para el error: que formatos y que fechas se aceptan. */
    static String ayudaFormato() {
        return "usa " + FORMATO + " (entre " + MINIMA.getYear() + " y hoy), el calendario o dejala vacia";
    }

    private void limitarRango(LocalDate incluir) {
        LocalDate desde = MINIMA;
        LocalDate hasta = LocalDate.now();
        if (incluir != null) {
            desde = incluir.isBefore(desde) ? incluir : desde;
            hasta = incluir.isAfter(hasta) ? incluir : hasta;
        }
        picker.getSettings().setDateRangeLimits(desde, hasta);
    }

    /**
     * Sustituye el FocusListener de la libreria (su unica tarea es cambiar un texto invalido por
     * la ultima fecha valida al perder el foco) por uno que solo normaliza el texto cuando es
     * valido: "17/6/24" pasa a "17/06/2024"; uno invalido queda como esta, en rojo.
     */
    private void conservarTextoInvalido(JTextField campo) {
        for (FocusListener l : campo.getFocusListeners()) {
            if (l.getClass().getEnclosingClass() == DatePicker.class) {
                campo.removeFocusListener(l);
            }
        }
        campo.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                LocalDate fecha = picker.getDate();
                String normalizado = fecha == null ? "" : MOSTRAR.format(fecha);
                if (picker.isTextFieldValid() && !normalizado.equals(campo.getText())) {
                    picker.setText(normalizado);
                }
            }
        });
    }

    /**
     * Formatos que se aceptan al escribir. La mascara solo deja digitos con barras, asi que
     * basta con el año de 2 digitos (va primero: si no, "24" seria el año 24) y el de 4.
     */
    private static ArrayList<DateTimeFormatter> formatosEscritos() {
        Locale locale = Locale.of("es", "ES");
        LocalDate baseDosDigitos = LocalDate.now().minusYears(ANIOS_ATRAS_DOS_DIGITOS);
        ArrayList<DateTimeFormatter> formatos = new ArrayList<>();
        formatos.add(new DateTimeFormatterBuilder()
                .appendPattern("dd/MM/")
                .appendValueReduced(ChronoField.YEAR, 2, 2, baseDosDigitos)
                .toFormatter(locale)
                .withResolverStyle(ResolverStyle.STRICT));
        formatos.add(DateTimeFormatter.ofPattern("dd/MM/uuuu", locale).withResolverStyle(ResolverStyle.STRICT));
        return formatos;
    }

    private static DatePickerSettings ajustes() {
        DatePickerSettings s = new DatePickerSettings(Locale.of("es", "ES"));
        // Año de 4 digitos obligatorio: la libreria prueba este formato antes que los de
        // formatosEscritos, y con "yyyy" leeria "17/06/24" como el año 24 (y no probaria mas)
        s.setFormatForDatesCommonEra(new DateTimeFormatterBuilder()
                .appendPattern("dd/MM/")
                .appendValue(ChronoField.YEAR, 4)
                .toFormatter(Locale.of("es", "ES"))
                .withResolverStyle(ResolverStyle.STRICT));
        s.setFormatsForParsing(formatosEscritos());
        s.setAllowEmptyDates(true);
        s.setGapBeforeButtonPixels(8);
        s.setBorderCalendarPopup(BorderFactory.createLineBorder(BORDE));

        Font normal = fuente(Font.PLAIN, 18);
        s.setFontValidDate(normal);
        s.setFontInvalidDate(normal);
        s.setFontVetoedDate(normal);
        s.setFontCalendarDateLabels(fuente(Font.PLAIN, 15));
        s.setFontCalendarWeekdayLabels(fuente(Font.BOLD, 14));
        s.setFontMonthAndYearMenuLabels(fuente(Font.BOLD, 15));
        s.setFontMonthAndYearNavigationButtons(fuente(Font.BOLD, 15));
        s.setFontTodayLabel(fuente(Font.PLAIN, 15));
        s.setFontClearLabel(fuente(Font.PLAIN, 15));

        // Campo de texto
        s.setColor(DateArea.TextFieldBackgroundValidDate, FONDO);
        s.setColor(DateArea.TextFieldBackgroundInvalidDate, ROJO_OSCURO);
        s.setColor(DateArea.TextFieldBackgroundVetoedDate, ROJO_OSCURO);
        s.setColor(DateArea.TextFieldBackgroundDisallowedEmptyDate, ROJO_OSCURO);
        s.setColor(DateArea.TextFieldBackgroundDisabled, PANEL);
        s.setColor(DateArea.DatePickerTextValidDate, TEXTO);
        s.setColor(DateArea.DatePickerTextInvalidDate, ROJO.brighter());
        s.setColor(DateArea.DatePickerTextVetoedDate, ROJO.brighter());
        s.setColor(DateArea.DatePickerTextDisabled, TEXTO_SECUNDARIO);

        // Calendario desplegable
        s.setColor(DateArea.BackgroundOverallCalendarPanel, PANEL);
        s.setColor(DateArea.BackgroundTopLeftLabelAboveWeekNumbers, PANEL);
        s.setColor(DateArea.BackgroundMonthAndYearMenuLabels, PANEL);
        s.setColor(DateArea.TextMonthAndYearMenuLabels, TEXTO);
        s.setColor(DateArea.BackgroundMonthAndYearNavigationButtons, PANEL_SECUNDARIO);
        s.setColor(DateArea.TextMonthAndYearNavigationButtons, TEXTO);
        s.setColor(DateArea.BackgroundCalendarPanelLabelsOnHover, HOVER_SECUNDARIO);
        s.setColor(DateArea.TextCalendarPanelLabelsOnHover, TEXTO);
        s.setColor(DateArea.CalendarBackgroundNormalDates, PANEL);
        s.setColor(DateArea.CalendarTextNormalDates, TEXTO);
        s.setColor(DateArea.CalendarBackgroundSelectedDate, ACENTO);
        s.setColor(DateArea.CalendarBorderSelectedDate, ACENTO.brighter());
        s.setColor(DateArea.CalendarBackgroundVetoedDates, PANEL_SECUNDARIO);
        s.setColor(DateArea.CalendarDefaultBackgroundHighlightedDates, SELECCION);
        s.setColor(DateArea.CalendarDefaultTextHighlightedDates, TEXTO);
        s.setColor(DateArea.CalendarTextWeekdays, TEXTO_SECUNDARIO);
        s.setColor(DateArea.CalendarTextWeekNumbers, TEXTO_SECUNDARIO);
        s.setColorBackgroundWeekdayLabels(PANEL_SECUNDARIO, true);
        s.setColor(DateArea.BackgroundTodayLabel, PANEL);
        s.setColor(DateArea.TextTodayLabel, TEXTO);
        s.setColor(DateArea.BackgroundClearLabel, PANEL);
        s.setColor(DateArea.TextClearLabel, TEXTO);
        // Las lineas de la cuadricula vienen en azul: en BORDE, salvo el fondo de los dias de la semana
        ArrayList<CalendarBorderProperties> bordes = s.getBorderPropertiesList();
        for (CalendarBorderProperties borde : bordes) {
            if (borde.backgroundColor != null && !borde.backgroundColor.equals(PANEL_SECUNDARIO)) {
                borde.backgroundColor = BORDE;
            }
        }
        s.setBorderPropertiesList(bordes);
        return s;
    }
}
