package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.ErrorParameter;
import com.vaadin.flow.router.HasErrorParameter;
import com.vaadin.flow.router.NotFoundException;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouterLink;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Halaman 404 kustom yang ramah aksesibilitas (memiliki title, landmark main, dan H1).
 */
@PageTitle("Halaman Tidak Ditemukan | Jam Saya")
public class NotFoundView extends VerticalLayout implements HasErrorParameter<NotFoundException> {

    private final Paragraph detail = new Paragraph("Rute yang Anda tuju tidak tersedia.");

    public NotFoundView() {
        addClassName("cf-login-wrap");
        getElement().setAttribute("role", "main");
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        PageCard card = new PageCard();
        card.setWidth("420px");
        card.setMaxWidth("92vw");
        VerticalLayout content = new VerticalLayout(
                new H1("Halaman Tidak Ditemukan"),
                detail,
                new RouterLink("Kembali ke Halaman Utama", JamView.class));
        content.setPadding(false);
        card.add(content);
        add(card);
    }

    @Override
    public int setErrorParameter(BeforeEnterEvent event, ErrorParameter<NotFoundException> parameter) {
        String path = event.getLocation().getPath();
        detail.setText("Halaman '" + path + "' tidak ditemukan.");
        return HttpServletResponse.SC_NOT_FOUND;
    }
}
