package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.delcom.ifs25039springbootjam.usecase.JamAiUseCase;
import org.delcom.ifs25039springbootjam.usecase.TimeToolsUseCase;
import org.delcom.ifs25039springbootjam.usecase.TripUseCase;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;

import java.time.Clock;

/** Halaman utama bertab: Siklus Tidur, Zona Rapat, Waktu Mundur, Nilai Waktu, & Jadwal Tersimpan. */
@Route(value = "", layout = MainLayout.class)
@RouteAlias(value = "dashboard", layout = MainLayout.class)
@PageTitle("Jam Saya | Kalkulator Waktu & Produktivitas")
public class JamView extends VerticalLayout {

    public JamView(IUserRepository userRepository, TripUseCase tripUseCase, JamAiUseCase jamAiUseCase,
                   TimeToolsUseCase timeToolsUseCase, UserUseCase userUseCase,
                   JamPresenter presenter, FileStorage storage, Clock clock) {
        setSizeFull();
        getElement().setAttribute("role", "main");
        User user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return;
        }
        add(new TripBoard(user, false, tripUseCase, jamAiUseCase, timeToolsUseCase, userUseCase,
                presenter, storage, clock));
    }
}
