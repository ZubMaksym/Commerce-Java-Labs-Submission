package market.cosmocats.storage;

import jakarta.persistence.*;
import market.cosmocats.domain.Category;

@Entity
@Table(name = "category")
public class CategoryRow {
    @Id
    private String code;
    private String label;

    protected CategoryRow() {}

    public CategoryRow(Category category, String label) {
        this.code = category.name();
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
