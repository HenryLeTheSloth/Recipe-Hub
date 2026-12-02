package com.recipehub.bowl;

import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.Unit;
import com.recipehub.common.BaseEntity;
import com.recipehub.user.User;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bowls")
public class Bowl extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private User user;

    private String name;

    @OneToMany(mappedBy = "bowl", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    private List<BowlItem> items = new ArrayList<>();

    protected Bowl() {
    }

    public Bowl(User user, String name) {
        this.user = user;
        this.name = name;
    }

    public void addItem(Ingredient ingredient, BigDecimal quantity, Unit unit) {
        items.add(new BowlItem(this, ingredient, quantity, unit, items.size()));
    }

    /** Đổi tên và xóa hết dòng (gọi addItem sau đó); luôn đổi updatedAt để danh sách xếp "mới sửa trước". */
    public void reset(String name) {
        this.name = name;
        items.clear();
        touch();
    }

    public User getUser() { return user; }
    public String getName() { return name; }
    public List<BowlItem> getItems() { return items; }
}
