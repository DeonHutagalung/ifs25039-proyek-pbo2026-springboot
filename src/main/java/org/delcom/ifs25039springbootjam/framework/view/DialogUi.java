package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.progressbar.ProgressBar;

/** Pembuat dialog seragam: header biru primer + badge, footer abu-abu dengan tombol di kanan. */
final class DialogUi {

    private DialogUi() {
    }

    static Dialog create(String title, String badgeText) {
        Dialog dialog = new Dialog();
        dialog.addClassName("cf-dialog");
        dialog.setHeaderTitle(title);
        dialog.setModal(true);
        dialog.setCloseOnOutsideClick(false);
        dialog.setWidth("540px");
        if (badgeText != null) {
            Span badge = new Span(badgeText);
            badge.getElement().getThemeList().add("badge");
            badge.addClassName("cf-dialog-badge");
            dialog.getHeader().add(badge);
        }
        return dialog;
    }

    /** ProgressBar indeterminat, tersembunyi sampai ada proses berjalan. */
    static ProgressBar progressBar() {
        ProgressBar bar = new ProgressBar();
        bar.setIndeterminate(true);
        bar.setVisible(false);
        return bar;
    }
}
