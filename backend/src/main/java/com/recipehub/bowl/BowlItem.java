package com.recipehub.bowl;

import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.Unit;
import com.recipehub.common.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "bowl_items")
public class BowlItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Bowl bowl;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Ingredient ingredient;

    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    private Unit unit;

    private int position;

    protected BowlItem() {
    }

    BowlItem(Bowl bowl, Ingredient ingredient, BigDecimal quantity, Unit unit, int position) {
        this.bowl = bowl;
        this.ingredient = ingredient;
        this.quantity = quantity;
        this.unit = unit;
        this.position = position;
    }

    public Ingredient getIngredient() { return ingredient; }
    public BigDecimal getQuantity() { return quantity; }
    public Unit getUnit() { return unit; }
}
