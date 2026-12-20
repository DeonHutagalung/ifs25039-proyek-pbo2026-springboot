package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;

/** Gaya grid konsisten; tinggi mengisi sisa halaman (lihat .cf-grid di styles.css). */
final class GridStyles {

    private GridStyles() {
    }

    static void apply(Grid<?> grid) {
        grid.addThemeVariants(GridVariant.LUMO_ROW_STRIPES, GridVariant.LUMO_NO_BORDER);
        grid.addClassName("cf-grid");
        grid.setWidthFull();
    }
}
