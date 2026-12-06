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
    private Tier tier;
    private String imageRoute;
    /** Puede ser null: la fecha de finalizacion es opcional. */
    private Date endDate;
    /** Platinado / 100%. Las listas guardadas antes no lo tienen y Gson lo deja en false. */
    private boolean platinado;

    public Juego(String name, Tier tier, String imageRoute, Date endDate, boolean platinado) {
        this.name = name;
        this.tier = tier;
        this.imageRoute = imageRoute;
        this.endDate = endDate;
        this.platinado = platinado;
    }

    public String getName() {
        return name;
    }

    public Tier getTier() {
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

    void setName(String name) {
        this.name = name;
    }

    void setTier(Tier tier) {
        this.tier = tier;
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