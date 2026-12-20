package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;

/** Modal preview: klik gambar untuk toggle zoom 1.0x <-> 1.8x; tombol Perkecil, Perbesar, Tutup di footer. */
public class ImagePreviewDialog extends Dialog {

    private static final double MIN_ZOOM = 0.4;
    private static final double MAX_ZOOM = 3.0;
    private static final double STEP = 0.2;
    private static final double DEFAULT_ZOOM = 1.0;
    private static final double TOGGLE_ZOOM = 1.8;

    private final Image image;
    private double zoom = DEFAULT_ZOOM;

    public ImagePreviewDialog(String url, String title) {
        addClassName("cf-dialog");
        setHeaderTitle(title == null || title.isBlank() ? "Pratinjau Gambar" : title);
        setWidth("760px");
        setModal(true);

        image = new Image(url, title == null ? "Gambar" : title);
        image.getStyle().set("display", "block").set("max-width", "none").set("cursor", "zoom-in")
                .set("transition", "width .15s ease");
        image.addClickListener(e -> setZoom(Math.abs(zoom - DEFAULT_ZOOM) < 0.01 ? TOGGLE_ZOOM : DEFAULT_ZOOM));

        Div viewport = new Div(image);
        viewport.getStyle().set("overflow", "auto").set("max-height", "65vh");
        add(viewport);

        Button zoomOut = new Button("Perkecil", e -> setZoom(zoom - STEP));
        Button zoomIn = new Button("Perbesar", e -> setZoom(zoom + STEP));
        Button close = new Button("Tutup", e -> close());
        getFooter().add(zoomOut, zoomIn, close);
        setZoom(DEFAULT_ZOOM);
    }

    private void setZoom(double value) {
        zoom = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, value));
        image.getStyle().set("width", String.format("%.0f%%", zoom * 100));
    }
}
