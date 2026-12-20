package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

/** Rute lama /tools diarahkan ke beranda bertab utama. */
@Route(value = "tools", layout = MainLayout.class)
@PageTitle("Jam Saya")
public class TimeToolsView extends VerticalLayout implements BeforeEnterObserver {

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        event.forwardTo(JamView.class);
    }
}
