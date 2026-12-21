package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.HasSize;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteAlias;
import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootjam.framework.auth.AuthSession;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;

import java.io.IOException;

/** Pengaturan profil: nama, password baru, foto, chronotype, target bulanan, jam kerja per bulan. */
@Route(value = "profile", layout = MainLayout.class)
@RouteAlias(value = "settings", layout = MainLayout.class)
@PageTitle("Profil | Jam Saya")
public class ProfileView extends VerticalLayout {

    public ProfileView(IUserRepository userRepository, UserUseCase userUseCase,
                       JamPresenter presenter, FileStorage storage) {
        getElement().setAttribute("role", "main");
        User user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return;
        }
        int userId = user.getId();
        String oldPhoto = user.getPhotoPath();

        Avatar avatar = new Avatar(user.getFullName());
        avatar.setHeight("96px");
        avatar.setWidth("96px");
        if (oldPhoto != null && !oldPhoto.isBlank()) {
            avatar.setImage(FileStorage.urlOf(oldPhoto));
        }

        TextField username = new TextField("Username");
        username.setValue(user.getUsername());
        username.setReadOnly(true);
        TextField fullName = new TextField("Nama lengkap");
        fullName.setValue(user.getFullName());

        ComboBox<Chronotype> chronotype = new ComboBox<>("Chronotype (untuk Jam Emas, bukan AI)");
        chronotype.setItems(Chronotype.values());
        chronotype.setItemLabelGenerator(c -> c.label() + " (" + c.goldenHours() + ")");
        chronotype.setClearButtonVisible(true);
        chronotype.setValue(user.getChronotype());

        TextField monthlyTarget = new TextField("Target bulanan (opsional, Rupiah)");
        monthlyTarget.setAllowedCharPattern("[0-9]");
        if (user.getMonthlyTarget() != null) {
            monthlyTarget.setValue(String.valueOf(user.getMonthlyTarget()));
        }

        TextField workHours = new TextField("Jam kerja per bulan (opsional, 1-744)");
        workHours.setAllowedCharPattern("[0-9]");
        if (user.getWorkHoursPerMonth() != null) {
            workHours.setValue(String.valueOf(user.getWorkHoursPerMonth()));
        }

        Span summaryInfo = new Span("Nilai waktu/jam: " + presenter.formatHourlyValue(user.hourlyValue())
                + " | Jam Emas: " + presenter.formatGoldenHours(user.getChronotype()));
        summaryInfo.addClassName("cf-stat-label");

        PasswordField newPassword = new PasswordField("Password baru (min. 8 karakter, kosongkan bila tetap)");
        PasswordField confirm = new PasswordField("Konfirmasi password baru");

        for (HasSize f : new HasSize[]{username, fullName, chronotype, monthlyTarget, workHours, newPassword, confirm}) {
            f.setWidthFull();
        }

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) FileStorage.MAX_BYTES);
        upload.setDropLabel(new Span("Seret foto profil ke sini"));
        String[] photoName = new String[1];
        byte[][] photoData = new byte[1][];
        upload.addSucceededListener(e -> {
            try {
                photoData[0] = buffer.getInputStream().readAllBytes();
                photoName[0] = e.getFileName();
            } catch (IOException ex) {
                Notifier.error("Gagal membaca file foto");
            }
        });
        upload.addFileRejectedListener(e -> Notifier.error(e.getErrorMessage()));
        upload.getElement().addEventListener("file-remove", e -> {
            photoData[0] = null;
            photoName[0] = null;
        });

        ProgressBar bar = DialogUi.progressBar();
        Button save = new Button("Simpan Perubahan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            Long parsedTarget = parseLongOrNull(monthlyTarget.getValue(), "Target bulanan");
            Integer parsedHours = parseIntOrNull(workHours.getValue(), "Jam kerja per bulan");
            userUseCase.updateProfile(userId, fullName.getValue(), newPassword.getValue(), confirm.getValue(),
                    chronotype.getValue(), parsedTarget, parsedHours);
            if (photoData[0] != null) {
                String stored = storage.store(photoName[0], photoData[0]);
                try {
                    userUseCase.updatePhoto(userId, stored);
                } catch (DomainException ex) {
                    storage.delete(stored);
                    throw ex;
                }
                storage.delete(oldPhoto);
            }
            return userId;
        }, id -> {
            Notifier.ok("Profil berhasil diperbarui");
            UI.getCurrent().getPage().reload();
        }, Notifier::error, save));

        PageCard card = new PageCard("Profil Saya");
        card.setMaxWidth("620px");
        card.getStyle().set("margin", "1rem auto");
        VerticalLayout form = new VerticalLayout(avatar, username, fullName, chronotype, monthlyTarget, workHours,
                summaryInfo, newPassword, confirm, new Span("Foto profil (opsional)"), upload, bar, save);
        form.setPadding(false);
        card.add(form);
        add(card);
    }

    private static Long parseLongOrNull(String raw, String label) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " harus berupa angka bulat");
        }
    }

    private static Integer parseIntOrNull(String raw, String label) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " harus berupa angka bulat");
        }
    }
}
