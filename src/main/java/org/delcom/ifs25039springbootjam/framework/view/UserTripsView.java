package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.delcom.ifs25039springbootjam.usecase.JamAiUseCase;
import org.delcom.ifs25039springbootjam.usecase.TimeToolsUseCase;
import org.delcom.ifs25039springbootjam.usecase.TripUseCase;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;

import java.time.Clock;
import java.util.List;

/** (ADMIN) Peninjauan jadwal tersimpan milik pengguna lain, read-only. URL: /user-trips[/{userId}] */
@Route(value = "user-trips", layout = MainLayout.class)
@PageTitle("Jadwal Pengguna | Jam Saya")
public class UserTripsView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final User viewer;
    private final UserUseCase userUseCase;
    private final TripUseCase tripUseCase;
    private final JamAiUseCase jamAiUseCase;
    private final TimeToolsUseCase timeToolsUseCase;
    private final JamPresenter presenter;
    private final FileStorage storage;
    private final Clock clock;

    public UserTripsView(IUserRepository userRepository, UserUseCase userUseCase, TripUseCase tripUseCase,
                         JamAiUseCase jamAiUseCase, TimeToolsUseCase timeToolsUseCase,
                         JamPresenter presenter, FileStorage storage, Clock clock) {
        this.viewer = AuthSession.currentUser(userRepository);
        this.userUseCase = userUseCase;
        this.tripUseCase = tripUseCase;
        this.jamAiUseCase = jamAiUseCase;
        this.timeToolsUseCase = timeToolsUseCase;
        this.presenter = presenter;
        this.storage = storage;
        this.clock = clock;
        setSizeFull();
        getElement().setAttribute("role", "main");
    }

    private boolean isAdmin() {
        return viewer != null && viewer.getRole() == Role.ADMIN;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!isAdmin()) {
            event.forwardTo(JamView.class);
        }
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer userId) {
        removeAll();
        if (!isAdmin()) {
            return;
        }
        try {
            List<User> users = userUseCase.listUsers();
            ComboBox<User> picker = new ComboBox<>("Pengguna");
            picker.setItems(users);
            picker.setItemLabelGenerator(u -> u.getFullName() + " (" + u.getUsername() + ")");
            picker.setWidth("360px");
            picker.addValueChangeListener(e -> {
                if (e.isFromClient() && e.getValue() != null) {
                    getUI().ifPresent(ui -> ui.navigate(UserTripsView.class, e.getValue().getId()));
                }
            });
            add(picker);

            if (userId == null) {
                add(new PageCard("Pilih pengguna untuk melihat jadwal tersimpan miliknya (read-only)."));
                return;
            }
            User target = userUseCase.getUser(userId);
            picker.setValue(target);
            add(new Span("Jadwal milik " + target.getFullName() + " (read-only)"),
                    new TripBoard(target, true, tripUseCase, jamAiUseCase, timeToolsUseCase,
                            userUseCase, presenter, storage, clock));
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
    }
}
