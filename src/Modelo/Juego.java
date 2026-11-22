
/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Modelo;

import java.awt.PopupMenu;
import java.util.Date;
import java.util.Objects;

/**
 *
 * @author Nico
 */
public class Juego {
    private String name;
    private Tier tier;
    private int rank;
    private String imageRoute;
    private Date endDate;

    public Juego(String name, Tier tier, int rank, String imageRoute, Date endDate) {
        this.name = name;
        this.tier = tier;
        this.rank = rank;
        this.imageRoute = imageRoute;
        this.endDate = endDate;
    }

    public String getName() {
        return name;
    }

    public Tier getTier() {
        return tier;
    }

    public int getRank() {
        return rank;
    }

    public String getImage() {
        return imageRoute;
    }

    public Date getEndDate() {
        return endDate;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Juego)) {   // tambien cubre null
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
