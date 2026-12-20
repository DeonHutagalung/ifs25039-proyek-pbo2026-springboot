package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.delcom.ifs25039springbootjam.usecase.AuthUseCase;

@Route("login")
@PageTitle("Masuk | Jam Saya")
public class LoginView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;
    private final AuthUseCase authUseCase;

    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final Button loginButton = new Button("Masuk");
    private final ProgressBar progress = DialogUi.progressBar();

    public LoginView(IUserRepository userRepository, AuthUseCase authUseCase) {
        this.userRepository = userRepository;
        this.authUseCase = authUseCase;

        addClassName("cf-login-wrap");
        getElement().setAttribute("role", "main");
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        username.setWidthFull();
        username.setAutofocus(true);
        password.setWidthFull();
        bindNativeInputId(username, "login-username");
        bindNativeInputId(password, "login-password");

        loginButton.setId("login-submit");
        loginButton.setWidthFull();
        loginButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        loginButton.addClickShortcut(Key.ENTER);
        loginButton.addClickListener(e -> login());

        PageCard card = new PageCard();
        card.setWidth("400px");
        card.setMaxWidth("92vw");
        VerticalLayout form = new VerticalLayout(
                new H1("Masuk ke Jam Saya"),
                new Paragraph("Perencana Energi & Waktu Lintas Zona Berbasis AI."),
                username, password, progress, loginButton,
                new RouterLink("Belum punya akun? Daftar", RegisterView.class));
        form.setPadding(false);
        card.add(form);
        add(card);
    }

    /** setId() pada web component hanya mengenai wrapper; ID harus dipasang ke <input> native. */
    private static void bindNativeInputId(Component field, String id) {
        field.getElement().executeJs(
                "const set = () => { if (this.inputElement) { this.inputElement.id = $0; } };"
                        + "if (this.updateComplete) { this.updateComplete.then(set); } else { setTimeout(set, 100); }",
                id);
    }

    private void login() {
        progress.setVisible(true);
        loginButton.setEnabled(false);
        try {
            User user = authUseCase.login(username.getValue(), password.getValue());
            AuthSession.login(user);
            UI.getCurrent().navigate(JamView.class);
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        } finally {
            progress.setVisible(false);
            loginButton.setEnabled(true);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository) != null) {
            event.forwardTo(JamView.class);
        }
    }
}
