package org.delcom.ifs25039springbootjam.framework.view;

import com.github.mvysny.kaributesting.v10.MockVaadin;
import com.github.mvysny.kaributesting.v10.Routes;
import com.github.mvysny.kaributesting.v10.spring.MockSpringServlet;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import org.delcom.ifs25039springbootjam.adapter.ai.InMemoryJamAiService;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKindFilter;
import org.delcom.ifs25039springbootjam.domain.repository.IJamAiService;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.function.BooleanSupplier;

import static com.github.mvysny.kaributesting.v10.GridKt._getCellComponent;
import static com.github.mvysny.kaributesting.v10.LocatorJ._assertNone;
import static com.github.mvysny.kaributesting.v10.LocatorJ._click;
import static com.github.mvysny.kaributesting.v10.LocatorJ._find;
import static com.github.mvysny.kaributesting.v10.LocatorJ._get;
import static com.github.mvysny.kaributesting.v10.LocatorJ._setValue;
import static org.assertj.core.api.Assertions.assertThat;

/** Pengujian UI Vaadin end-to-end tanpa browser memakai Karibu Testing 2.7.3 + H2. */
@SpringBootTest
@ActiveProfiles("test")
class KaribuViewTest {

    @TestConfiguration
    static class TestAiConfig {
        @Bean
        @Primary
        IJamAiService testJamAiService() {
            return new InMemoryJamAiService();
        }
    }

    private static Routes routes;

    @Autowired
    private ApplicationContext ctx;

    @BeforeAll
    static void discoverRoutes() {
        routes = new Routes().autoDiscoverViews("org.delcom.ifs25039springbootjam.framework.view");
    }

    @BeforeEach
    void setup() {
        MockVaadin.setup(UI::new, new MockSpringServlet(routes, ctx, UI::new));
    }

    @AfterEach
    void tearDown() {
        AuthSession.logout();
        MockVaadin.tearDown();
    }

    @Test
    void anonymousAccessRedirectsToLoginAndAllFiveTabsWork() {
        UI.getCurrent().navigate("");
        assertThat(currentRoute()).isEqualTo("login");

        UI.getCurrent().navigate("users");
        assertThat(currentRoute()).isEqualTo("login");

        loginViaForm("test-admin", "test-admin-password-123");
        assertThat(currentRoute()).isEmpty();

        UI.getCurrent().navigate("login");
        assertThat(currentRoute()).isEmpty();

        // Tab 0: Live Sekarang -> Jam Dunia Live, Argo Nilai Waktu, & Kalau Tidur Sekarang
        assertThat(_find(Button.class, s -> s.withText("Mulai Argo"))).isNotEmpty();
        assertThat(_find(Span.class, s -> s.withClasses("cf-disclaimer"))).isNotEmpty();

        // Tab 1: Nilai Waktu -> menampilkan penghitung Time-to-Money
        Tabs tabs = _get(Tabs.class);
        tabs.setSelectedIndex(1);
        assertThat(_find(Button.class, s -> s.withText("Simpan Tarif Ini ke Profil"))).isNotEmpty();

        // Tab 2: Tidur & Anti-Telat -> menampilkan 22:15 & 11:10
        tabs.setSelectedIndex(2);
        assertThat(_find(Span.class, s -> s.withText("22:15"))).isNotEmpty();
        assertThat(_find(Span.class, s -> s.withText("Wajib Mulai Bersiap Pukul 11:10"))).isNotEmpty();

        // Tab 3: Zona Rapat -> menampilkan perbandingan & Jam Emas
        tabs.setSelectedIndex(3);
        assertThat(_find(Button.class, s -> s.withText("Simpan Agenda Lintas Zona"))).isNotEmpty();

        // Tab 4: Jadwal Tersimpan -> 4 data seed dan filter NIGHT_SHIFT
        tabs.setSelectedIndex(4);
        @SuppressWarnings("unchecked")
        Grid<Trip> grid = _get(Grid.class);
        assertThat(grid.getListDataView().getItems().toList()).hasSize(4);

        @SuppressWarnings("unchecked")
        ComboBox<TripKindFilter> filter = _get(ComboBox.class, s -> s.withLabel("Jenis"));
        _setValue(filter, TripKindFilter.NIGHT_SHIFT);
        assertThat(grid.getListDataView().getItems().toList()).hasSize(1);
    }

    @Test
    void registerUserCannotAccessAdminRoutesAndCanSavePlanAndRunAi() throws Exception {
        UI.getCurrent().navigate("register");
        assertThat(currentRoute()).isEqualTo("register");

        List<TextField> textFields = _find(TextField.class);
        _setValue(textFields.get(0), "Pengguna Karibu");
        _setValue(textFields.get(1), "karibu.user");
        List<PasswordField> passFields = _find(PasswordField.class);
        _setValue(passFields.get(0), "password123");
        _setValue(passFields.get(1), "password123");
        _click(_get(Button.class, s -> s.withText("Daftar")));
        assertThat(currentRoute()).isEqualTo("login");

        loginViaForm("karibu.user", "password123");
        assertThat(currentRoute()).isEmpty();

        UI.getCurrent().navigate("users");
        assertThat(currentRoute()).isEmpty();
        UI.getCurrent().navigate("user-trips");
        assertThat(currentRoute()).isEmpty();

        // Pindah ke Tab 4 (Jadwal Tersimpan) lalu tambah rencana & generate AI
        _get(Tabs.class).setSelectedIndex(4);
        _click(_get(Button.class, s -> s.withText("Tambah Rencana")));
        Dialog addDialog = _get(Dialog.class);
        TextField titleField = _get(addDialog, TextField.class, s -> s.withLabel("Judul Rencana"));
        _setValue(titleField, "Jakarta ke Tokyo Uji");
        _click(_get(addDialog, Button.class, s -> s.withText("Simpan")));
        waitUntil(() -> _find(Dialog.class).isEmpty());

        @SuppressWarnings("unchecked")
        Grid<Trip> grid = _get(Grid.class);
        assertThat(grid.getListDataView().getItems().toList()).hasSize(1);

        Component actionsCell = _getCellComponent(grid, 0, "aksi");
        _click(_get(actionsCell, Button.class, s -> s.withAttribute("aria-label", "Generate AI")));

        Dialog aiDialog = _get(Dialog.class);
        TextArea prompt = _get(aiDialog, TextArea.class);
        _setValue(prompt, "terbang besok pagi, biasa tidur 22.00");
        _click(_get(aiDialog, Button.class, s -> s.withText("Proses AI")));

        Button applyBtn = _get(aiDialog, Button.class, s -> s.withText("Terapkan"));
        waitUntil(applyBtn::isEnabled);

        @SuppressWarnings("unchecked")
        Grid<AiGeneratedStep> previewGrid = _get(aiDialog, Grid.class);
        assertThat(previewGrid.getListDataView().getItems().toList()).isNotEmpty();

        _click(applyBtn);
        waitUntil(() -> _find(Dialog.class).isEmpty());

        UI.getCurrent().navigate("profile");
        assertThat(currentRoute()).isEqualTo("profile");

        // Rute lama /tools mengarah ke beranda
        UI.getCurrent().navigate("tools");
        assertThat(currentRoute()).isEmpty();
    }

    @Test
    void adminCanViewUsersAndReadOnlyUserTrips() {
        loginViaForm("test-admin", "test-admin-password-123");

        UI.getCurrent().navigate("users");
        assertThat(currentRoute()).isEqualTo("users");
        assertThat(_get(Grid.class).getListDataView().getItems().count()).isGreaterThanOrEqualTo(1);

        UI.getCurrent().navigate("user-trips/1");
        assertThat(currentRoute()).isEqualTo("user-trips/1");
        _assertNone(Button.class, s -> s.withText("Tambah Rencana"));
    }

    private void loginViaForm(String username, String password) {
        UI.getCurrent().navigate("login");
        _setValue(_get(TextField.class, s -> s.withLabel("Username")), username);
        _setValue(_get(PasswordField.class, s -> s.withLabel("Password")), password);
        _click(_get(Button.class, s -> s.withId("login-submit")));
    }

    private static String currentRoute() {
        return UI.getCurrent().getInternals().getActiveViewLocation().getPath();
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            MockVaadin.clientRoundtrip();
            if (condition.getAsBoolean()) {
                return;
            }
            Thread.sleep(20);
        }
        assertThat(condition.getAsBoolean()).isTrue();
    }
}
