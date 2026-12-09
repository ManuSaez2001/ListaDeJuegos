package Modelo;

import java.nio.file.Path;
import java.util.Date;
import java.util.Objects;

/**
 * Un juego. Ya no guarda su ranking: la posicion se obtiene de la lista de su
 * tier (ver Lista.getRank). Los setters son package-private para que solo
 * Lista pueda modificar un juego (asi tier y posicion nunca quedan desincronizados).
 *
 * @author Nico
 */
public class Juego {
    private String name;
    /**
     * Id del tier (ver Tier.getId). La clave del JSON sigue siendo "tier": en el formato
     * anterior guardaba el nombre de la constante (LIFECHANGER, S...), que es el id de los
     * tiers por defecto, asi que los archivos viejos se leen igual.
     */
    private String tier;
    private String imageRoute;
    /** Puede ser null: la fecha de finalizacion es opcional. */
    private Date endDate;
    /** Platinado / 100%. Las listas guardadas antes no lo tienen y Gson lo deja en false. */
    private boolean platinado;
    /** Rejugado (se jugo mas de una vez). Las listas guardadas antes no lo tienen y Gson lo deja en false. */
    private boolean rejugado;
    /**
     * Horas que tomo completarlo; null = sin registrar. Las listas guardadas antes no lo tienen
     * y Gson lo deja en null (y no lo escribe), asi que todos los formatos se leen igual.
     */
    private Double horas;

    public Juego(String name, String tierId, String imageRoute, Date endDate, boolean platinado, boolean rejugado,
                 Double horas) {
        this.name = name;
        this.tier = tierId;
        this.imageRoute = imageRoute;
        this.endDate = endDate;
        this.platinado = platinado;
        this.rejugado = rejugado;
        this.horas = horas;
    }

    public String getName() {
        return name;
    }

    public String getTierId() {
        return tier;
    }

    public String getImage() {
        return imageRoute;
    }

    /** Ruta absoluta de la portada (la guardada es relativa a la raiz), o null si no tiene. */
    public String getRutaImagenAbsoluta() {
        Path ruta = RutasImagenes.resolver(imageRoute);
        return ruta == null ? null : ruta.toString();
    }

    public Date getEndDate() {
        return endDate;
    }

    public boolean isPlatinado() {
        return platinado;
    }

    public boolean isRejugado() {
        return rejugado;
    }

    /** Horas que tomo completarlo, o null si no se registraron (o el valor guardado no es valido). */
    public Double getHoras() {
        return Horas.esValida(horas) ? horas : null;
    }

    void setName(String name) {
        this.name = name;
    }

    void setTierId(String tierId) {
        this.tier = tierId;
    }

    void setImage(String imageRoute) {
        this.imageRoute = imageRoute;
    }

    void setEndDate(Date endDate) {
        this.endDate = endDate;
    }

    void setPlatinado(boolean platinado) {
        this.platinado = platinado;
    }

    void setRejugado(boolean rejugado) {
        this.rejugado = rejugado;
    }

    void setHoras(Double horas) {
        this.horas = horas;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Juego)) {
            return false;
        }
        Juego otro = (Juego) o;
        return Objects.equals(name, otro.name) && Objects.equals(endDate, otro.endDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, endDate);
    }
}