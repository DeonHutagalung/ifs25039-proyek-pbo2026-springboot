package org.delcom.ifs25039springbootjam.framework.view;

import com.vaadin.flow.component.AttachEvent;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.checkbox.Checkbox;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.datetimepicker.DateTimePicker;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.tabs.Tab;
import com.vaadin.flow.component.tabs.Tabs;
import com.vaadin.flow.component.textfield.IntegerField;
import com.vaadin.flow.component.textfield.TextArea;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.shared.Registration;
import org.delcom.ifs25039springbootjam.adapter.presenter.JamPresenter;
import org.delcom.ifs25039springbootjam.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootjam.domain.entity.AdaptationStep;
import org.delcom.ifs25039springbootjam.domain.entity.AiGeneratedStep;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.DashboardSummary;
import org.delcom.ifs25039springbootjam.domain.entity.StepType;
import org.delcom.ifs25039springbootjam.domain.entity.TimeBankSummary;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntry;
import org.delcom.ifs25039springbootjam.domain.entity.TimeEntryKind;
import org.delcom.ifs25039springbootjam.domain.entity.Trip;
import org.delcom.ifs25039springbootjam.domain.entity.TripKind;
import org.delcom.ifs25039springbootjam.domain.entity.TripKindFilter;
import org.delcom.ifs25039springbootjam.domain.entity.TripSortOption;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.time.MeetingZoneAligner;
import org.delcom.ifs25039springbootjam.domain.time.MeetingZoneAligner.AlignmentReport;
import org.delcom.ifs25039springbootjam.domain.time.MeetingZoneAligner.ZoneComparison;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator.PrepItem;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator.ReversePlan;
import org.delcom.ifs25039springbootjam.domain.time.ReverseTimeCalculator.ScheduledPrepItem;
import org.delcom.ifs25039springbootjam.domain.time.SleepCycleCalculator;
import org.delcom.ifs25039springbootjam.domain.time.SleepCycleCalculator.SleepOption;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.DailyFreeTimeResult;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.EnergyAssessment;
import org.delcom.ifs25039springbootjam.domain.time.TimeToolsCalculator.MonthlyPurchaseBreakdown;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneCalculation;
import org.delcom.ifs25039springbootjam.domain.time.TimezoneWhitelist;
import org.delcom.ifs25039springbootjam.usecase.JamAiUseCase;
import org.delcom.ifs25039springbootjam.usecase.TimeToolsUseCase;
import org.delcom.ifs25039springbootjam.usecase.TripUseCase;
import org.delcom.ifs25039springbootjam.usecase.UserUseCase;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Halaman utama bertab Jam Saya:
 * 0) Live Sekarang (Jam Dunia Real-Time, Argo Nilai Waktu/Biaya Rapat, Bangun Segar Jika Tidur Sekarang),
 * 1) Nilai Waktu (Time-to-Money + Time Bank),
 * 2) Tidur & Anti-Telat (Siklus Tidur + Waktu Mundur),
 * 3) Zona Rapat (WIB/WITA/WIT/ASEAN + Jam Emas 09:00-16:00),
 * 4) Jadwal Tersimpan (CRUD, AI, upload bukti & modal zoom; juga mode read-only Admin).
 */
public class TripBoard extends VerticalLayout {

    private static final String DISCLAIMER = "Semua estimasi jadwal & siklus tidur bukan saran medis.";
    private static final DateTimeFormatter CLOCK_HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final long DEFAULT_RATE = 50_000L;

    private final User owner;
    private final int ownerId;
    private final boolean readOnly;
    private final TripUseCase tripUseCase;
    private final JamAiUseCase jamAiUseCase;
    private final TimeToolsUseCase timeToolsUseCase;
    private final UserUseCase userUseCase;
    private final JamPresenter presenter;
    private final FileStorage storage;
    private final Clock clock;

    private final Grid<Trip> grid = new Grid<>();
    private final TextField search = new TextField();
    private final ComboBox<TripKindFilter> kindFilter = new ComboBox<>();
    private final ComboBox<TripSortOption> sortOption = new ComboBox<>();

    private final Span totalTripsValue = new Span("0");
    private final Span nearestOffsetValue = new Span("-");
    private final Span nearestOffsetSub = new Span("Belum ada jadwal");
    private final Span nearestRecoveryValue = new Span("-");
    private final Span nearestStepsValue = new Span("0/0");
    private final Span hourlyValue = new Span("-");
    private final Span goldenHoursValue = new Span("-");

    private final PageCard detailSection = new PageCard();
    private Trip selectedTrip;
    private List<Trip> currentTrips = List.of();

    private Registration pollRegistration;
    private Runnable liveTickAction;
    private Runnable reloadTimeBankAction;
    private Runnable refreshArgoAction;
    private Runnable reloadDailyBudgetAction;
    private long argoSeconds;
    private boolean argoRunning;

    public TripBoard(User owner, boolean readOnly, TripUseCase tripUseCase, JamAiUseCase jamAiUseCase,
                     TimeToolsUseCase timeToolsUseCase, UserUseCase userUseCase,
                     JamPresenter presenter, FileStorage storage, Clock clock) {
        this.owner = owner;
        this.ownerId = owner.getId();
        this.readOnly = readOnly;
        this.tripUseCase = tripUseCase;
        this.jamAiUseCase = jamAiUseCase;
        this.timeToolsUseCase = timeToolsUseCase;
        this.userUseCase = userUseCase;
        this.presenter = presenter;
        this.storage = storage;
        this.clock = clock;

        setPadding(true);
        setSpacing(true);
        setWidthFull();
        setMaxWidth("1240px");
        getStyle().set("margin", "0 auto");

        VerticalLayout savedPanel = buildSavedSchedulesPanel();
        if (readOnly) {
            add(savedPanel);
            refresh();
            return;
        }

        Tab tabLive = new Tab("Live Sekarang");
        Tab tabMoney = new Tab("Nilai Waktu");
        Tab tabSleepAndReverse = new Tab("Tidur & Anti-Telat");
        Tab tabMeeting = new Tab("Zona Rapat");
        Tab tabSaved = new Tab("Jadwal Tersimpan");
        Tabs mainTabs = new Tabs(tabLive, tabMoney, tabSleepAndReverse, tabMeeting, tabSaved);
        mainTabs.setWidthFull();
        mainTabs.addClassName("cf-main-tabs");

        VerticalLayout livePanel = buildLiveNowTab(mainTabs, tabSleepAndReverse, tabMoney);
        VerticalLayout moneyPanel = buildTimeToMoneyTab();
        VerticalLayout sleepReversePanel = buildSleepAndReverseTab(mainTabs, tabSaved);
        VerticalLayout meetingPanel = buildMeetingZonesTab(mainTabs, tabSaved);

        Div content = new Div(livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
        content.setWidthFull();
        showOnly(livePanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);

        mainTabs.addSelectedChangeListener(e -> {
            Tab sel = e.getSelectedTab();
            if (sel == tabLive) {
                showOnly(livePanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
            } else if (sel == tabMoney) {
                if (reloadTimeBankAction != null) {
                    reloadTimeBankAction.run();
                }
                showOnly(moneyPanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
            } else if (sel == tabSleepAndReverse) {
                showOnly(sleepReversePanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
            } else if (sel == tabMeeting) {
                showOnly(meetingPanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
            } else {
                showOnly(savedPanel, livePanel, moneyPanel, sleepReversePanel, meetingPanel, savedPanel);
            }
        });

        add(mainTabs, content);
        refresh();
    }

    @Override
    protected void onAttach(AttachEvent attachEvent) {
        super.onAttach(attachEvent);
        if (!readOnly && liveTickAction != null) {
            UI ui = attachEvent.getUI();
            ui.setPollInterval(argoRunning ? 1000 : -1);
            pollRegistration = ui.addPollListener(ev -> liveTickAction.run());
            getElement().executeJs(
                    "if(window.__jamClockTimer){clearInterval(window.__jamClockTimer);}"
                            + "window.__jamClockTimer=setInterval(function(){"
                            + "var now=new Date();"
                            + "document.querySelectorAll('[data-live-zone]').forEach(function(el){"
                            + "try{el.textContent=new Intl.DateTimeFormat('en-GB',"
                            + "{timeZone:el.getAttribute('data-live-zone'),hour:'2-digit',minute:'2-digit',second:'2-digit',hour12:false}).format(now);}catch(e){}"
                            + "});"
                            + "},1000);");
        }
    }

    @Override
    protected void onDetach(DetachEvent detachEvent) {
        getElement().executeJs(
                "if(window.__jamClockTimer){clearInterval(window.__jamClockTimer);window.__jamClockTimer=null;}");
        if (pollRegistration != null) {
            pollRegistration.remove();
            pollRegistration = null;
        }
        UI ui = detachEvent.getUI();
        if (ui != null) {
            ui.setPollInterval(-1);
        }
        super.onDetach(detachEvent);
    }

    private static void setPollIntervalSafe(int ms) {
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.setPollInterval(ms);
        }
    }

    // ------------------------------------------------------------------ Tab 0: Live Sekarang (Real-Time)

    private VerticalLayout buildLiveNowTab(Tabs mainTabs, Tab sleepTab, Tab moneyTab) {
        VerticalLayout tab = new VerticalLayout();
        tab.setPadding(false);
        tab.setSpacing(true);

        // 1. 4 Jam Dunia Real-Time (4 zona waktu berbeda)
        Span wibClock = liveClockSpan();
        Span witaClock = liveClockSpan();
        Span witClock = liveClockSpan();
        Span londonClock = liveClockSpan();
        Span wibStatus = new Span();
        Span witaStatus = new Span();
        Span witStatus = new Span();
        Span londonStatus = new Span();

        Div clocksGrid = new Div(
                PageCard.stat("Jakarta / Medan (WIB)", wibClock, "#2563EB", wibStatus),
                PageCard.stat("Makassar / Bali (WITA)", witaClock, "#0EA5E9", witaStatus),
                PageCard.stat("Jayapura (WIT)", witClock, "#16A34A", witStatus),
                PageCard.stat("London (GMT/BST)", londonClock, "#7C3AED", londonStatus));
        clocksGrid.addClassName("cf-four-col");

        // 2. Argo Nilai Hidup & Biaya Rapat Real-Time
        PageCard argoCard = new PageCard("Argo Nilai Waktu & Biaya Rapat (Real-Time)");
        ComboBox<TimeEntryKind> argoMode = new ComboBox<>("Aktivitas");
        argoMode.setItems(TimeEntryKind.values());
        argoMode.setItemLabelGenerator(TimeEntryKind::label);
        argoMode.setValue(TimeEntryKind.DEPOSIT);
        argoMode.setWidthFull();

        IntegerField participantsField = new IntegerField("Jumlah Orang (1 = Anda sendiri, >1 = Biaya Rapat)");
        participantsField.setMin(1);
        participantsField.setMax(100);
        participantsField.setValue(1);
        participantsField.setStepButtonsVisible(true);
        participantsField.setWidthFull();

        Span argoTimer = new Span("00:00:00");
        argoTimer.addClassName("cf-argo-timer");
        Span argoMoney = new Span("Nilai waktu berjalan: Rp 0");
        argoMoney.addClassName("cf-stat-value");
        Span argoRateInfo = new Span();
        argoRateInfo.addClassName("cf-stat-sub");
        Div argoResultBox = new Div(argoTimer, argoMoney, argoRateInfo);
        argoResultBox.addClassName("cf-result-box");

        Button startBtn = new Button("Mulai Argo", VaadinIcon.PLAY.create());
        startBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        Button pauseBtn = new Button("Jeda", VaadinIcon.PAUSE.create());
        Button resetBtn = new Button("Reset", VaadinIcon.REFRESH.create());
        Button saveArgoBtn = new Button("Simpan ke Time Bank", VaadinIcon.PLUS_CIRCLE.create());
        saveArgoBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS);

        // 3. "Kalau Tidur Sekarang..." + Energi saat ini
        PageCard sleepNowCard = new PageCard("Kalau Tidur Sekarang... (Otomatis dari Jam Saat Ini)");
        Span sleepNowHeadline = new Span();
        sleepNowHeadline.addClassName("cf-stat-label");
        Div wakeOptionsBox = new Div();
        wakeOptionsBox.addClassName("cf-two-col");
        Span energyBadge = new Span();
        Span energyAdvice = new Span();
        energyAdvice.addClassName("cf-stat-sub");
        Span disclaimer = new Span(DISCLAIMER);
        disclaimer.addClassName("cf-disclaimer");
        Button toSleepTabBtn = new Button("Atur Jam Bangun Target ->",
                e -> mainTabs.setSelectedTab(sleepTab));
        toSleepTabBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);

        Runnable updateArgoDisplay = () -> {
            long rate = owner.hourlyValue() != null ? owner.hourlyValue() : DEFAULT_RATE;
            int people = participantsField.getValue() == null || participantsField.getValue() < 1
                    ? 1 : participantsField.getValue();
            argoTimer.setText(formatHms(argoSeconds));
            try {
                long rp = TimeToolsCalculator.elapsedTimeValue(argoSeconds, rate, people);
                argoMoney.setText((people > 1 ? "Biaya rapat (" + people + " org): " : "Nilai waktu berjalan: ")
                        + String.format(Locale.US, "Rp %,d", rp));
            } catch (ValidationException ignored) {
                argoMoney.setText("Rp 0");
            }
            argoRateInfo.setText("Tarif acuan: " + presenter.formatHourlyValue(rate)
                    + (owner.hourlyValue() == null ? " (default — ubah di tab Nilai Waktu)" : " (dari Profil)"));
        };

        this.refreshArgoAction = updateArgoDisplay;

        startBtn.addClickListener(e -> {
            argoRunning = true;
            setPollIntervalSafe(1000);
        });
        pauseBtn.addClickListener(e -> {
            argoRunning = false;
            setPollIntervalSafe(-1);
        });
        resetBtn.addClickListener(e -> {
            argoRunning = false;
            argoSeconds = 0;
            setPollIntervalSafe(-1);
            updateArgoDisplay.run();
        });
        participantsField.addValueChangeListener(e -> updateArgoDisplay.run());
        saveArgoBtn.addClickListener(e -> {
            if (argoSeconds <= 0) {
                Notifier.error("Jalankan argo terlebih dahulu sebelum menyimpan");
                return;
            }
            int people = participantsField.getValue() == null || participantsField.getValue() < 1
                    ? 1 : participantsField.getValue();
            int mins = Math.max(1, (int) ((argoSeconds + 59) / 60));
            String title = argoMode.getValue().label()
                    + (people > 1 ? " (Argo " + people + " org)" : " (Argo)");
            try {
                timeToolsUseCase.recordEntry(ownerId, argoMode.getValue(), title, mins);
                argoRunning = false;
                argoSeconds = 0;
                setPollIntervalSafe(-1);
                updateArgoDisplay.run();
                if (reloadTimeBankAction != null) {
                    reloadTimeBankAction.run();
                }
                Notifier.ok("Tersimpan " + mins + " menit ke Time Bank");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });

        Runnable updateLiveWidgets = () -> {
            Instant now = Instant.now(clock);
            updateZoneClock(now, "Asia/Jakarta", wibClock, wibStatus);
            updateZoneClock(now, "Asia/Makassar", witaClock, witaStatus);
            updateZoneClock(now, "Asia/Jayapura", witClock, witStatus);
            updateZoneClock(now, "Europe/London", londonClock, londonStatus);

            LocalTime localNow = ZonedDateTime.ofInstant(now, ZoneId.of("Asia/Jakarta")).toLocalTime();
            sleepNowHeadline.setText("Jika Anda mulai tidur sekarang (" + presenter.formatTime(localNow)
                    + "), pilih alarm bangun berikut:");
            wakeOptionsBox.removeAll();
            try {
                List<SleepOption> opts = SleepCycleCalculator.recommendWakeTimes(localNow);
                for (SleepOption opt : opts) {
                    String color = opt.cycles() == 5 ? "#16A34A" : (opt.cycles() == 6 ? "#2563EB" : "#64748B");
                    wakeOptionsBox.add(PageCard.stat(
                            opt.cycles() + " Siklus (" + opt.sleepHours() + "j"
                                    + (opt.sleepRemainingMinutes() > 0 ? " " + opt.sleepRemainingMinutes() + "m" : "") + ")",
                            new Span(presenter.formatTime(opt.bedtime())),
                            color,
                            new Span(opt.qualityLabel())));
                }
            } catch (ValidationException ignored) {
                // Jam selalu valid dari clock
            }

            LocalTime targetSleep = owner.getChronotype() == Chronotype.NIGHT
                    ? LocalTime.of(0, 0) : LocalTime.of(22, 0);
            EnergyAssessment energy = TimeToolsCalculator.assessEnergy(
                    owner.getChronotype(), localNow, targetSleep);
            energyBadge.setText(energy.phaseLabel() + " · "
                    + (energy.caffeineAllowed() ? "Kafein aman" : "Stop kafein (<6j tidur)"));
            energyBadge.getElement().getThemeList().clear();
            energyBadge.getElement().getThemeList().add("badge");
            energyBadge.getElement().getThemeList().add(energy.caffeineAllowed() ? "success" : "error");
            energyAdvice.setText(energy.advice());
        };

        // 4. Neraca 24 Jam & Waktu Kosong Hari Ini
        PageCard budgetCard = new PageCard("Neraca 24 Jam Hari Ini — Sisa Waktu Kosong & Ide Produktif");
        Span budgetHint = new Span(
                "Semua orang hanya punya 24 jam (1.440 menit). Lihat sisa waktu kosong murni Anda hari ini dan pilih cara memakainya.");
        budgetHint.addClassName("cf-stat-sub");

        IntegerField sleepHoursField = new IntegerField("Tidur (jam/hari)");
        sleepHoursField.setMin(0);
        sleepHoursField.setMax(16);
        sleepHoursField.setValue(8);
        sleepHoursField.setStepButtonsVisible(true);

        IntegerField workHoursField = new IntegerField("Kerja / Kuliah (jam/hari)");
        workHoursField.setMin(0);
        workHoursField.setMax(16);
        workHoursField.setValue(8);
        workHoursField.setStepButtonsVisible(true);

        IntegerField routineMinsField = new IntegerField("Mandi, Makan & Jalan (mnt)");
        routineMinsField.setMin(0);
        routineMinsField.setMax(480);
        routineMinsField.setValue(120);
        routineMinsField.setStepButtonsVisible(true);

        Span clockRemainingBadge = new Span();
        clockRemainingBadge.getElement().getThemeList().add("badge");
        clockRemainingBadge.getElement().getThemeList().add("contrast");

        Div dayBar = new Div();
        dayBar.addClassName("cf-day-bar");
        Div legendRow = new Div();
        legendRow.addClassName("cf-legend-row");

        Div budgetResultBox = new Div();
        budgetResultBox.addClassName("cf-result-box");
        Span freeHeadline = new Span();
        freeHeadline.addClassName("cf-stat-value");
        Span freeSub = new Span();
        freeSub.addClassName("cf-stat-sub");
        budgetResultBox.add(freeHeadline, freeSub);

        Span prodVal = new Span();
        Span prodSub = new Span();
        Span balancedVal = new Span();
        Span balancedSub = new Span();
        Span wasteVal = new Span();
        Span wasteSub = new Span();

        Div prodCard = PageCard.stat("Jalur Produktif 100%", prodVal, "#16A34A", prodSub);
        Button quickProdBtn = new Button("+25m Fokus ke Bank", VaadinIcon.PLUS_CIRCLE.create());
        quickProdBtn.addThemeVariants(ButtonVariant.LUMO_SUCCESS, ButtonVariant.LUMO_SMALL);
        prodCard.add(quickProdBtn);

        Div balancedCard = PageCard.stat("Mode Seimbang 70 / 30", balancedVal, "#2563EB", balancedSub);
        Button quickDeepBtn = new Button("Ambil +50m Deep Work", VaadinIcon.BOLT.create());
        quickDeepBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_SMALL);
        balancedCard.add(quickDeepBtn);

        Div wasteCard = PageCard.stat("Awas Boncos Tanpa Sadar", wasteVal, "#DC2626", wasteSub);
        Button openBankBtn = new Button("Buka Time Bank ->", e -> mainTabs.setSelectedTab(moneyTab));
        openBankBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
        wasteCard.add(openBankBtn);

        Div creativeIdeasGrid = new Div(prodCard, balancedCard, wasteCard);
        creativeIdeasGrid.addClassName("cf-three-col");

        Runnable recalcBudget = () -> {
            LocalDate today = LocalDate.now(clock);
            LocalTime localNow = ZonedDateTime.ofInstant(Instant.now(clock), ZoneId.of("Asia/Jakarta")).toLocalTime();
            int minsLeftToday = Math.max(0, 1440 - (localNow.getHour() * 60 + localNow.getMinute()));
            clockRemainingBadge.setText("Hari ini tersisa " + formatMinutesText(minsLeftToday) + " menuju 24:00");

            int loggedToday = 0;
            try {
                loggedToday = timeToolsUseCase.listEntries(ownerId).stream()
                        .filter(entry -> entry.getCreatedAt() != null && entry.getCreatedAt().toLocalDate().equals(today))
                        .mapToInt(TimeEntry::getMinutes)
                        .sum();
            } catch (DomainException ignored) {
                loggedToday = 0;
            }

            long rate = owner.hourlyValue() != null ? owner.hourlyValue() : DEFAULT_RATE;
            int sHours = sleepHoursField.getValue() == null ? 0 : sleepHoursField.getValue();
            int wHours = workHoursField.getValue() == null ? 0 : workHoursField.getValue();
            int rMins = routineMinsField.getValue() == null ? 0 : routineMinsField.getValue();
            try {
                DailyFreeTimeResult res = TimeToolsCalculator.calculateDailyFreeTime(
                        sHours, wHours, rMins, loggedToday, rate);

                dayBar.removeAll();
                addBarSegment(dayBar, res.sleepMinutes(), "#2563EB", "Tidur");
                addBarSegment(dayBar, res.workMinutes(), "#64748B", "Kerja / Kuliah");
                addBarSegment(dayBar, res.routineMinutes(), "#F59E0B", "Rutinitas");
                addBarSegment(dayBar, res.loggedMinutes(), "#16A34A", "Tercatat Hari Ini");
                addBarSegment(dayBar, res.freeMinutes(), "#06B6D4", "Waktu Kosong");

                legendRow.removeAll();
                legendRow.add(
                        legendItem("#2563EB", "Tidur " + formatMinutesText(res.sleepMinutes())),
                        legendItem("#64748B", "Kerja/Kuliah " + formatMinutesText(res.workMinutes())),
                        legendItem("#F59E0B", "Rutinitas " + formatMinutesText(res.routineMinutes())),
                        legendItem("#16A34A", "Tercatat " + formatMinutesText(res.loggedMinutes())),
                        legendItem("#06B6D4", "Kosong " + formatMinutesText(res.freeMinutes())));

                if (res.overloadMinutes() > 0) {
                    freeHeadline.setText("Jadwal Penuh (+kelebihan " + formatMinutesText(res.overloadMinutes()) + ")");
                    freeSub.setText("Komitmen Anda melebihi 24 jam! Kurangi jam kerja atau lindungi jam tidur Anda.");
                } else {
                    freeHeadline.setText("Sisa Waktu Kosong: " + formatMinutesText(res.freeMinutes())
                            + " (" + res.freePercentOfDay() + "% hari)");
                    freeSub.setText("Potensi nilai waktu kosong Anda: "
                            + String.format(Locale.US, "Rp %,d", res.potentialValueRupiah())
                            + " · Muat " + res.pomodoroCapacity() + " sesi Fokus 25m.");
                }

                prodVal.setText(res.pomodoroCapacity() + " sesi Fokus");
                prodSub.setText("Jika diisi kerja/belajar skill: +"
                        + String.format(Locale.US, "Rp %,d", res.potentialValueRupiah()) + " nilai karya.");

                balancedVal.setText(formatMinutesText(res.productiveSplitMinutes())
                        + " / " + formatMinutesText(res.leisureSplitMinutes()));
                balancedSub.setText("70% produktif (menabung saldo hiburan) + 30% santai tanpa rasa bersalah.");

                wasteVal.setText(String.format(Locale.US, "Rp %,d", res.potentialValueRupiah()));
                wasteSub.setText(res.freeMinutes() == 0
                        ? "Waktu kosong sudah habis terpakai hari ini."
                        : "Jangan biarkan " + formatMinutesText(res.freeMinutes()) + " menguap ke scrolling pasif!");
            } catch (ValidationException ex) {
                freeHeadline.setText("Angka harian tidak valid");
                freeSub.setText(ex.getMessage());
            }
        };
        this.reloadDailyBudgetAction = recalcBudget;

        quickProdBtn.addClickListener(e -> logEntry(TimeEntryKind.DEPOSIT, "Fokus Produktif (Waktu Kosong)", 25,
                () -> {
                    if (reloadTimeBankAction != null) {
                        reloadTimeBankAction.run();
                    }
                    recalcBudget.run();
                }));
        quickDeepBtn.addClickListener(e -> logEntry(TimeEntryKind.DEPOSIT, "Deep Work 50m (Waktu Kosong)", 50,
                () -> {
                    if (reloadTimeBankAction != null) {
                        reloadTimeBankAction.run();
                    }
                    recalcBudget.run();
                }));

        sleepHoursField.addValueChangeListener(e -> recalcBudget.run());
        workHoursField.addValueChangeListener(e -> recalcBudget.run());
        routineMinsField.addValueChangeListener(e -> recalcBudget.run());

        HorizontalLayout budgetInputs = new HorizontalLayout(sleepHoursField, workHoursField, routineMinsField);
        budgetInputs.setWidthFull();
        budgetInputs.getStyle().set("flex-wrap", "wrap");

        VerticalLayout budgetBody = new VerticalLayout(
                budgetHint, clockRemainingBadge, budgetInputs, dayBar, legendRow, budgetResultBox, creativeIdeasGrid);
        budgetBody.setPadding(false);
        budgetCard.add(budgetBody);

        this.liveTickAction = () -> {
            if (argoRunning) {
                argoSeconds++;
                updateArgoDisplay.run();
            }
            updateLiveWidgets.run();
            LocalTime nowWib = ZonedDateTime.ofInstant(Instant.now(clock), ZoneId.of("Asia/Jakarta")).toLocalTime();
            int leftToday = Math.max(0, 1440 - (nowWib.getHour() * 60 + nowWib.getMinute()));
            clockRemainingBadge.setText("Hari ini tersisa " + formatMinutesText(leftToday) + " menuju 24:00");
        };

        updateArgoDisplay.run();
        updateLiveWidgets.run();
        recalcBudget.run();

        HorizontalLayout argoButtons = new HorizontalLayout(startBtn, pauseBtn, resetBtn, saveArgoBtn);
        argoButtons.getStyle().set("flex-wrap", "wrap");
        VerticalLayout argoBody = new VerticalLayout(argoMode, participantsField, argoResultBox, argoButtons);
        argoBody.setPadding(false);
        argoCard.add(argoBody);

        VerticalLayout sleepNowBody = new VerticalLayout(sleepNowHeadline, wakeOptionsBox,
                energyBadge, energyAdvice, disclaimer, toSleepTabBtn);
        sleepNowBody.setPadding(false);
        sleepNowCard.add(sleepNowBody);

        Div bottomRow = new Div(argoCard, sleepNowCard);
        bottomRow.addClassName("cf-two-col");

        tab.add(clocksGrid, bottomRow, budgetCard);
        return tab;
    }

    private static Span liveClockSpan() {
        Span span = new Span("00:00:00");
        span.addClassName("cf-live-clock");
        return span;
    }

    private static void updateZoneClock(Instant now, String zoneId, Span clockSpan, Span statusSpan) {
        clockSpan.getElement().setAttribute("data-live-zone", zoneId);
        ZonedDateTime zdt = ZonedDateTime.ofInstant(now, ZoneId.of(zoneId));
        clockSpan.setText(CLOCK_HMS.format(zdt));
        int h = zdt.getHour();
        boolean active = h >= 9 && h < 17;
        statusSpan.setText(active ? "Jam kerja aktif (09:00-17:00)" : "Di luar jam kerja");
    }

    private static String formatHms(long totalSeconds) {
        long h = totalSeconds / 3600;
        long m = (totalSeconds % 3600) / 60;
        long s = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private static String formatMinutesText(int minutes) {
        int h = minutes / 60;
        int m = minutes % 60;
        if (h == 0) {
            return m + "m";
        }
        return m == 0 ? h + "j" : h + "j " + m + "m";
    }

    private static void addBarSegment(Div bar, int minutes, String color, String title) {
        if (minutes <= 0) {
            return;
        }
        Div seg = new Div();
        seg.addClassName("cf-day-seg");
        seg.getStyle().set("flex-grow", String.valueOf(minutes)).set("background", color);
        seg.getElement().setAttribute("title", title + ": " + formatMinutesText(minutes));
        bar.add(seg);
    }

    private static Span legendItem(String color, String text) {
        Span dot = new Span();
        dot.addClassName("cf-legend-dot");
        dot.getStyle().set("background", color);
        Span wrap = new Span(dot, new Span(text));
        return wrap;
    }

    // ------------------------------------------------------------------ Tab 1: Nilai Waktu (Time-to-Money)

    private VerticalLayout buildTimeToMoneyTab() {
        VerticalLayout tab = new VerticalLayout();
        tab.setPadding(false);
        tab.setSpacing(true);

        PageCard calcCard = new PageCard("Penghitung Nilai Waktu (Time-to-Money Calculator)");
        TextField monthlyIncome = new TextField("Target Penghasilan / Uang Saku Bulanan (Rp)");
        monthlyIncome.setAllowedCharPattern("[0-9]");
        monthlyIncome.setValue(owner.getMonthlyTarget() != null ? String.valueOf(owner.getMonthlyTarget()) : "4000000");
        monthlyIncome.setValueChangeMode(ValueChangeMode.EAGER);
        monthlyIncome.setWidthFull();

        IntegerField monthlyHours = new IntegerField("Total Jam Kerja / Belajar per Bulan (1-744)");
        monthlyHours.setMin(1);
        monthlyHours.setMax(744);
        monthlyHours.setValue(owner.getWorkHoursPerMonth() != null ? owner.getWorkHoursPerMonth() : 160);
        monthlyHours.setValueChangeMode(ValueChangeMode.EAGER);
        monthlyHours.setWidthFull();

        TextField itemPrice = new TextField("Harga Barang yang Ingin Dibeli (Rp)");
        itemPrice.setAllowedCharPattern("[0-9]");
        itemPrice.setValue("250000");
        itemPrice.setValueChangeMode(ValueChangeMode.EAGER);
        itemPrice.setWidthFull();

        Div resultBox = new Div();
        resultBox.addClassName("cf-result-box");
        Span costHeadline = new Span();
        costHeadline.addClassName("cf-stat-value");
        Span costDetail = new Span();
        costDetail.addClassName("cf-stat-sub");
        resultBox.add(costHeadline, costDetail);

        Runnable recalc = () -> {
            try {
                long income = parseRupiah(monthlyIncome.getValue(), "Penghasilan bulanan");
                int hours = monthlyHours.getValue() == null ? 0 : monthlyHours.getValue();
                long price = parseRupiah(itemPrice.getValue(), "Harga barang");
                MonthlyPurchaseBreakdown res = TimeToolsCalculator.calculateMonthlyPurchaseBreakdown(
                        price, income, hours);
                costHeadline.setText("Butuh " + res.hours() + " jam " + res.remainingMinutes()
                        + " menit kerja (" + res.percentOfMonthlyIncome() + "% gaji bulanan)");
                costDetail.setText("Tarif waktu Anda: " + presenter.formatHourlyValue(res.hourlyRate())
                        + " · Dengan jadwal " + hours + " jam/bln (±22 hari kerja/bln), setara "
                        + res.actualWorkDays() + " hari kerja.");
            } catch (ValidationException ex) {
                costHeadline.setText("Masukkan angka yang valid");
                costDetail.setText(ex.getMessage());
            }
        };
        monthlyIncome.addValueChangeListener(e -> recalc.run());
        monthlyHours.addValueChangeListener(e -> recalc.run());
        itemPrice.addValueChangeListener(e -> recalc.run());
        recalc.run();

        Button hFull = new Button("160 jam/bln (8j/hari)", e -> monthlyHours.setValue(160));
        Button hPart = new Button("80 jam/bln (Part-time)", e -> monthlyHours.setValue(80));
        Div quickHours = new Div(hFull, hPart);
        quickHours.addClassName("cf-quick-row");

        Button q1 = new Button("Kopi 50rb", e -> itemPrice.setValue("50000"));
        Button q2 = new Button("Sepatu 500rb", e -> itemPrice.setValue("500000"));
        Button q3 = new Button("Laptop 10jt", e -> itemPrice.setValue("10000000"));
        Div quickPrices = new Div(q1, q2, q3);
        quickPrices.addClassName("cf-quick-row");

        Button saveRateBtn = new Button("Simpan Tarif Ini ke Profil", VaadinIcon.USER_CHECK.create(), e -> {
            try {
                long income = parseRupiah(monthlyIncome.getValue(), "Penghasilan bulanan");
                int hours = monthlyHours.getValue() == null ? 0 : monthlyHours.getValue();
                TimeToolsCalculator.hourlyRateFromMonthly(income, hours);
                userUseCase.updateProfile(ownerId, owner.getFullName(), null, null,
                        owner.getChronotype(), income, hours);
                owner.setMonthlyTarget(income);
                owner.setWorkHoursPerMonth(hours);
                if (refreshArgoAction != null) {
                    refreshArgoAction.run();
                }
                if (reloadTimeBankAction != null) {
                    reloadTimeBankAction.run();
                }
                refresh();
                Notifier.ok("Target & jam kerja tersimpan ke Profil");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });
        saveRateBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        VerticalLayout calcBody = new VerticalLayout(monthlyIncome, monthlyHours, quickHours, itemPrice,
                quickPrices, resultBox, saveRateBtn);
        calcBody.setPadding(false);
        calcCard.add(calcBody);

        // Kartu pendamping: Time Bank & Audit Waktu Terbuang
        PageCard bankCard = new PageCard("Audit Waktu Terbuang & Time Bank");
        Span bankHint = new Span(
                "Tabung menit dari fokus untuk mencairkan waktu hiburan, dan lihat nilai Rupiah dari waktu yang terbuang.");
        bankHint.addClassName("cf-stat-sub");

        Span bankBalance = new Span("0 menit");
        Span lossTotal = new Span("0 menit");
        Span lossRupiah = new Span("-");
        Div bankStats = new Div(
                PageCard.stat("Saldo Hiburan", bankBalance, "#16A34A", new Span("Fokus (+) dikurangi Hiburan (-)")),
                PageCard.stat("Waktu Terbuang", lossTotal, "#DC2626", lossRupiah));
        bankStats.addClassName("cf-two-col");

        Grid<TimeEntry> entryGrid = new Grid<>();
        entryGrid.setWidthFull();
        entryGrid.setHeight("220px");
        entryGrid.addColumn(e -> e.getKind().label()).setHeader("Jenis").setAutoWidth(true);
        entryGrid.addColumn(TimeEntry::getTitle).setHeader("Aktivitas").setFlexGrow(1);
        entryGrid.addColumn(e -> e.getMinutes() + " mnt").setHeader("Durasi").setAutoWidth(true);

        Runnable reloadBank = () -> {
            try {
                TimeBankSummary summary = timeToolsUseCase.getSummary(ownerId);
                bankBalance.setText(summary.balanceMinutes() + " menit");
                lossTotal.setText(summary.lossMinutes() + " menit");
                lossRupiah.setText(summary.lossRupiah() == null
                        ? "Simpan tarif ke Profil untuk lihat Rp"
                        : String.format(Locale.US, "Hilang Rp %,d", summary.lossRupiah()));
                entryGrid.setItems(timeToolsUseCase.listEntries(ownerId));
                if (reloadDailyBudgetAction != null) {
                    reloadDailyBudgetAction.run();
                }
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        };
        this.reloadTimeBankAction = reloadBank;

        entryGrid.addComponentColumn(entry -> {
            Button delBtn = new Button(VaadinIcon.TRASH.create(), ev -> {
                try {
                    timeToolsUseCase.deleteEntry(ownerId, entry.getId());
                    reloadBank.run();
                    Notifier.ok("Catatan dihapus");
                } catch (DomainException ex) {
                    Notifier.error(ex.getMessage());
                }
            });
            delBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_ICON);
            delBtn.getElement().setAttribute("aria-label", "Hapus catatan waktu");
            return delBtn;
        }).setHeader("").setAutoWidth(true).setFlexGrow(0);

        ComboBox<TimeEntryKind> entryKindField = new ComboBox<>("Jenis Catatan");
        entryKindField.setItems(TimeEntryKind.values());
        entryKindField.setItemLabelGenerator(TimeEntryKind::label);
        entryKindField.setValue(TimeEntryKind.LOSS);

        TextField entryTitleField = new TextField("Aktivitas");
        entryTitleField.setPlaceholder("mis. Scroll sosmed / Belajar");

        IntegerField entryMinutesField = new IntegerField("Menit");
        entryMinutesField.setMin(1);
        entryMinutesField.setMax(1440);
        entryMinutesField.setValue(30);
        entryMinutesField.setWidth("100px");

        Button addCustomEntryBtn = new Button("Catat", VaadinIcon.PLUS.create(), e -> {
            int mins = entryMinutesField.getValue() == null ? 0 : entryMinutesField.getValue();
            String title = entryTitleField.getValue() == null || entryTitleField.getValue().isBlank()
                    ? entryKindField.getValue().label() : entryTitleField.getValue();
            logEntry(entryKindField.getValue(), title, mins, reloadBank);
            entryTitleField.clear();
        });
        addCustomEntryBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout customBankForm = new HorizontalLayout(
                entryKindField, entryTitleField, entryMinutesField, addCustomEntryBtn);
        customBankForm.setWidthFull();
        customBankForm.setAlignItems(FlexComponent.Alignment.END);
        customBankForm.getStyle().set("flex-wrap", "wrap");
        customBankForm.expand(entryTitleField);

        Button logFocus = new Button("+25m Fokus", e -> logEntry(TimeEntryKind.DEPOSIT, "Fokus 25m", 25, reloadBank));
        logFocus.addThemeVariants(ButtonVariant.LUMO_SUCCESS);
        Button logBreak = new Button("-15m Hiburan", e -> logEntry(TimeEntryKind.WITHDRAW, "Hiburan", 15, reloadBank));
        Button logLoss = new Button("30m Scrolling (Boncos)",
                e -> logEntry(TimeEntryKind.LOSS, "Scrolling tanpa tujuan", 30, reloadBank));
        logLoss.addThemeVariants(ButtonVariant.LUMO_ERROR);
        Div quickBank = new Div(logFocus, logBreak, logLoss);
        quickBank.addClassName("cf-quick-row");

        reloadBank.run();
        VerticalLayout bankBody = new VerticalLayout(bankHint, bankStats, customBankForm, quickBank, entryGrid);
        bankBody.setPadding(false);
        bankCard.add(bankBody);

        Div row = new Div(calcCard, bankCard);
        row.addClassName("cf-two-col");
        tab.add(row);
        return tab;
    }

    private void logEntry(TimeEntryKind kind, String title, int minutes, Runnable reload) {
        try {
            timeToolsUseCase.recordEntry(ownerId, kind, title, minutes);
            reload.run();
            Notifier.ok("Catatan waktu tersimpan");
        } catch (DomainException ex) {
            Notifier.error(ex.getMessage());
        }
    }

    // ------------------------------------------------------------------ Tab 2: Tidur & Anti-Telat (Gabungan Ringkas)

    private VerticalLayout buildSleepAndReverseTab(Tabs mainTabs, Tab savedTab) {
        VerticalLayout tab = new VerticalLayout();
        tab.setPadding(false);
        tab.setSpacing(true);

        // Kartu Kiri: Kalkulator Siklus Tidur
        PageCard sleepCard = new PageCard("Kalkulator Siklus Tidur (90m + 15m Terlelap)");
        TimePicker wakePicker = new TimePicker("Jam harus bangun pagi");
        wakePicker.setValue(LocalTime.of(6, 0));
        wakePicker.setWidthFull();

        Div optionsGrid = new Div();
        optionsGrid.addClassName("cf-two-col");

        Runnable recalcSleep = () -> {
            optionsGrid.removeAll();
            try {
                for (SleepOption opt : SleepCycleCalculator.recommendBedtimes(wakePicker.getValue())) {
                    String accent = opt.cycles() == 5 ? "#16A34A" : (opt.cycles() == 6 ? "#2563EB" : "#F59E0B");
                    optionsGrid.add(PageCard.stat(
                            opt.cycles() + " Siklus (" + opt.sleepHours() + "j"
                                    + (opt.sleepRemainingMinutes() > 0 ? " " + opt.sleepRemainingMinutes() + "m" : "") + ")",
                            new Span(presenter.formatTime(opt.bedtime())),
                            accent,
                            new Span(opt.qualityLabel())));
                }
            } catch (ValidationException ex) {
                Notifier.error(ex.getMessage());
            }
        };
        wakePicker.addValueChangeListener(e -> recalcSleep.run());
        recalcSleep.run();

        Button saveSleepBtn = new Button("Simpan Jadwal Tidur", VaadinIcon.BOOKMARK.create(), e -> {
            try {
                LocalTime wake = wakePicker.getValue();
                SleepOption ideal = SleepCycleCalculator.recommendBedtimes(wake).get(1);
                LocalDate today = LocalDate.now(clock);
                LocalDateTime start = LocalDateTime.of(today, ideal.bedtime());
                LocalDateTime end = LocalDateTime.of(today, wake);
                if (!end.isAfter(start)) {
                    end = end.plusDays(1);
                }
                Trip created = tripUseCase.createTrip(ownerId,
                        "Target Bangun " + presenter.formatTime(wake) + " (Tidur " + presenter.formatTime(ideal.bedtime()) + ")",
                        TripKind.TRAVEL, "Asia/Jakarta", "Asia/Jakarta",
                        start, end, ideal.bedtime(), wake, null, null);
                selectedTrip = created;
                refresh();
                mainTabs.setSelectedTab(savedTab);
                Notifier.ok("Jadwal tidur tersimpan");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });
        saveSleepBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        Button aiSleepBtn = new Button("Susun Rutinitas AI", VaadinIcon.MAGIC.create(), e -> {
            try {
                LocalTime wake = wakePicker.getValue();
                SleepOption ideal = SleepCycleCalculator.recommendBedtimes(wake).get(1);
                LocalDate today = LocalDate.now(clock);
                LocalDateTime start = LocalDateTime.of(today, ideal.bedtime());
                LocalDateTime end = LocalDateTime.of(today, wake);
                if (!end.isAfter(start)) {
                    end = end.plusDays(1);
                }
                Trip created = tripUseCase.createTrip(ownerId,
                        "Rutinitas Bangun " + presenter.formatTime(wake),
                        TripKind.TRAVEL, "Asia/Jakarta", "Asia/Jakarta",
                        start, end, ideal.bedtime(), wake, null, null);
                selectedTrip = created;
                refresh();
                openAiDialog(created, "Bangun pukul " + presenter.formatTime(wake)
                        + ", jam tidur ideal " + presenter.formatTime(ideal.bedtime())
                        + ". Susun langkah tidur, batas kafein 6 jam sebelumnya, dan cahaya pagi.");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });

        Span disclaimer = new Span(DISCLAIMER);
        disclaimer.addClassName("cf-disclaimer");
        HorizontalLayout sleepActions = new HorizontalLayout(saveSleepBtn, aiSleepBtn);
        sleepActions.getStyle().set("flex-wrap", "wrap");
        VerticalLayout sleepBody = new VerticalLayout(wakePicker, optionsGrid, sleepActions, disclaimer);
        sleepBody.setPadding(false);
        sleepCard.add(sleepBody);

        // Kartu Kanan: Kalkulator Waktu Mundur
        PageCard reverseCard = new PageCard("Kalkulator Waktu Mundur (Anti-Telat)");
        TextField eventName = new TextField("Nama Acara");
        eventName.setValue("Presentasi Proyek PBO");
        eventName.setWidthFull();

        TimePicker eventStart = new TimePicker("Jam Mulai Acara");
        eventStart.setValue(LocalTime.of(13, 0));
        IntegerField trafficBuffer = new IntegerField("Toleransi Macet (menit)");
        trafficBuffer.setMin(0);
        trafficBuffer.setMax(720);
        trafficBuffer.setValue(15);

        List<PrepItem> items = new ArrayList<>(List.of(
                new PrepItem("Mandi", 20),
                new PrepItem("Makan", 30),
                new PrepItem("Perjalanan", 45)));

        Div resultBox = new Div();
        resultBox.addClassName("cf-result-box");
        Span startHeadline = new Span();
        startHeadline.addClassName("cf-stat-value");
        Span startSub = new Span();
        startSub.addClassName("cf-stat-sub");
        resultBox.add(startHeadline, startSub);

        Div itemListDiv = new Div();
        itemListDiv.addClassName("cf-step-list");

        Runnable[] renderHolder = new Runnable[1];
        renderHolder[0] = () -> {
            itemListDiv.removeAll();
            for (int i = 0; i < items.size(); i++) {
                int idx = i;
                PrepItem item = items.get(i);
                Div row = new Div();
                row.addClassName("cf-step-item");
                Span label = new Span(item.name() + " (" + item.minutes() + " mnt)");
                label.addClassName("cf-step-note");
                Button removeBtn = new Button(VaadinIcon.TRASH.create(), ev -> {
                    items.remove(idx);
                    renderHolder[0].run();
                });
                removeBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_ICON);
                row.add(label, removeBtn);
                itemListDiv.add(row);
            }
            try {
                int buf = trafficBuffer.getValue() == null ? 0 : trafficBuffer.getValue();
                ReversePlan plan = ReverseTimeCalculator.planBackward(eventStart.getValue(), items, buf);
                startHeadline.setText("Wajib Mulai Bersiap Pukul " + presenter.formatTime(plan.startPrepAt()));
                String timelineText = plan.timeline().stream()
                        .map(s -> presenter.formatTime(s.startAt()) + " " + s.name())
                        .collect(Collectors.joining(" -> "));
                startSub.setText(timelineText);
            } catch (ValidationException ex) {
                startHeadline.setText("Lengkapi daftar persiapan");
                startSub.setText(ex.getMessage());
            }
        };
        eventStart.addValueChangeListener(e -> renderHolder[0].run());
        trafficBuffer.addValueChangeListener(e -> renderHolder[0].run());

        TextField newPrepName = new TextField("Tambah Persiapan");
        newPrepName.setPlaceholder("mis. Siapkan berkas");
        IntegerField newPrepMin = new IntegerField("Menit");
        newPrepMin.setMin(1);
        newPrepMin.setMax(720);
        newPrepMin.setValue(15);
        Button addPrepBtn = new Button("Tambah", VaadinIcon.PLUS.create(), e -> {
            if (newPrepName.getValue() == null || newPrepName.getValue().isBlank()) {
                Notifier.error("Nama persiapan wajib diisi");
                return;
            }
            int mins = newPrepMin.getValue() == null ? 0 : newPrepMin.getValue();
            if (mins <= 0 || mins > 720) {
                Notifier.error("Durasi harus 1..720 menit");
                return;
            }
            items.add(new PrepItem(newPrepName.getValue().trim(), mins));
            newPrepName.clear();
            renderHolder[0].run();
        });

        Button saveReverseBtn = new Button("Simpan Rencana Persiapan", VaadinIcon.BOOKMARK.create(), e -> {
            try {
                int buf = trafficBuffer.getValue() == null ? 0 : trafficBuffer.getValue();
                ReversePlan plan = ReverseTimeCalculator.planBackward(eventStart.getValue(), items, buf);
                String name = eventName.getValue().isBlank() ? "Acara Penting" : eventName.getValue().trim();
                LocalDate today = LocalDate.now(clock);
                LocalDateTime depart = LocalDateTime.of(today, plan.startPrepAt());
                LocalDateTime arrive = LocalDateTime.of(today, plan.eventStartAt());
                if (!arrive.isAfter(depart)) {
                    arrive = arrive.plusDays(1);
                }
                Trip created = tripUseCase.createTrip(ownerId,
                        name + " (Siap " + presenter.formatTime(plan.startPrepAt()) + ")",
                        TripKind.TRAVEL, "Asia/Jakarta", "Asia/Jakarta",
                        depart, arrive, LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
                selectedTrip = created;
                refresh();
                mainTabs.setSelectedTab(savedTab);
                Notifier.ok("Rencana waktu mundur tersimpan");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });
        saveReverseBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        renderHolder[0].run();
        HorizontalLayout timeRow = new HorizontalLayout(eventStart, trafficBuffer);
        timeRow.setWidthFull();
        timeRow.getStyle().set("flex-wrap", "wrap");
        HorizontalLayout addRow = new HorizontalLayout(newPrepName, newPrepMin, addPrepBtn);
        addRow.setAlignItems(FlexComponent.Alignment.END);
        addRow.getStyle().set("flex-wrap", "wrap");

        VerticalLayout reverseBody = new VerticalLayout(eventName, timeRow, resultBox, addRow,
                itemListDiv, saveReverseBtn);
        reverseBody.setPadding(false);
        reverseCard.add(reverseBody);

        Div twoCol = new Div(sleepCard, reverseCard);
        twoCol.addClassName("cf-two-col");
        tab.add(twoCol);
        return tab;
    }

    // ------------------------------------------------------------------ Tab 3: Penyelaras Zona Rapat

    private VerticalLayout buildMeetingZonesTab(Tabs mainTabs, Tab savedTab) {
        VerticalLayout tab = new VerticalLayout();
        tab.setPadding(false);
        tab.setSpacing(true);

        PageCard card = new PageCard("Konverter & Penyelaras Waktu Rapat (WIB, WITA, WIT & ASEAN)");
        ComboBox<String> baseZone = new ComboBox<>("Kota Acuan");
        baseZone.setItems(TimezoneWhitelist.zones());
        baseZone.setItemLabelGenerator(MeetingZoneAligner::friendlyName);
        baseZone.setValue("Asia/Jakarta");

        DateTimePicker baseDateTime = new DateTimePicker("Tanggal & Jam Acuan");
        baseDateTime.setValue(LocalDateTime.now(clock).withHour(10).withMinute(0).withSecond(0).withNano(0));

        MultiSelectComboBox<String> compareZones = new MultiSelectComboBox<>("Kota Pembanding");
        compareZones.setItems(TimezoneWhitelist.zones());
        compareZones.setItemLabelGenerator(MeetingZoneAligner::friendlyName);
        compareZones.setValue(Set.of("Asia/Makassar", "Asia/Jayapura", "Asia/Singapore"));
        compareZones.setWidthFull();

        Div goldenBanner = new Div();
        goldenBanner.addClassName("cf-golden-box");

        Grid<ZoneComparison> zoneGrid = new Grid<>();
        zoneGrid.setWidthFull();
        zoneGrid.setHeight("260px");
        zoneGrid.addColumn(ZoneComparison::displayName).setHeader("Kota / Wilayah").setFlexGrow(1);
        zoneGrid.addColumn(z -> presenter.formatTime(z.localTime())).setHeader("Jam Setempat").setAutoWidth(true);
        zoneGrid.addColumn(ZoneComparison::dayShiftLabel).setHeader("Hari").setAutoWidth(true);
        zoneGrid.addComponentColumn(z -> {
            Span badge = new Span(z.inWorkHours() ? "Jam Aktif (09:00-16:00)" : "Di Luar Jam Kerja");
            badge.getElement().getThemeList().add("badge");
            badge.getElement().getThemeList().add(z.inWorkHours() ? "success" : "contrast");
            return badge;
        }).setHeader("Status").setAutoWidth(true);

        Runnable recalc = () -> {
            try {
                AlignmentReport report = MeetingZoneAligner.align(
                        baseZone.getValue(), baseDateTime.getValue(), new ArrayList<>(compareZones.getValue()));
                zoneGrid.setItems(report.comparisons());
                if (report.goldenRanges().isEmpty()) {
                    goldenBanner.setText("Jam Emas Rapat (09:00-16:00 semua kota): Tidak ada irisan jam kerja bersama.");
                } else {
                    String rangesText = report.goldenRanges().stream()
                            .map(r -> presenter.formatTime(r.startInBase()) + " - " + presenter.formatTime(r.endInBase()))
                            .collect(Collectors.joining(", "));
                    goldenBanner.setText("Jam Emas Rapat (waktu " + MeetingZoneAligner.friendlyName(baseZone.getValue())
                            + "): " + rangesText + " (semua kota aktif 09:00-16:00)");
                }
            } catch (ValidationException ex) {
                Notifier.error(ex.getMessage());
            }
        };
        baseZone.addValueChangeListener(e -> recalc.run());
        baseDateTime.addValueChangeListener(e -> recalc.run());
        compareZones.addValueChangeListener(e -> recalc.run());
        recalc.run();

        Button saveMeetingBtn = new Button("Simpan Agenda Lintas Zona", VaadinIcon.BOOKMARK.create(), e -> {
            try {
                String dest = compareZones.getValue().stream()
                        .filter(z -> !z.equals(baseZone.getValue()))
                        .findFirst()
                        .orElse(baseZone.getValue());
                LocalDateTime depart = baseDateTime.getValue();
                Trip created = tripUseCase.createTrip(ownerId,
                        "Rapat " + MeetingZoneAligner.friendlyName(baseZone.getValue())
                                + " -> " + MeetingZoneAligner.friendlyName(dest),
                        TripKind.TRAVEL, baseZone.getValue(), dest,
                        depart, depart.plusHours(2),
                        LocalTime.of(22, 0), LocalTime.of(6, 0), null, null);
                selectedTrip = created;
                refresh();
                mainTabs.setSelectedTab(savedTab);
                Notifier.ok("Agenda rapat lintas zona tersimpan");
            } catch (DomainException ex) {
                Notifier.error(ex.getMessage());
            }
        });
        saveMeetingBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);

        HorizontalLayout topControls = new HorizontalLayout(baseZone, baseDateTime);
        topControls.setWidthFull();
        topControls.getStyle().set("flex-wrap", "wrap");

        VerticalLayout body = new VerticalLayout(topControls, compareZones, goldenBanner, zoneGrid, saveMeetingBtn);
        body.setPadding(false);
        card.add(body);
        tab.add(card);
        return tab;
    }

    // ------------------------------------------------------------------ Tab 4: Jadwal Tersimpan

    private VerticalLayout buildSavedSchedulesPanel() {
        VerticalLayout panel = new VerticalLayout();
        panel.setPadding(false);
        panel.setSpacing(true);
        panel.setWidthFull();

        Div statsGrid = new Div(
                PageCard.stat("Total Jadwal", totalTripsValue, "#2563EB", null),
                PageCard.stat("Selisih Zona Terdekat", nearestOffsetValue, "#0EA5E9", nearestOffsetSub),
                PageCard.stat("Estimasi Pemulihan", nearestRecoveryValue, "#F59E0B", null),
                PageCard.stat("Langkah Selesai", nearestStepsValue, "#16A34A", null));
        statsGrid.addClassName("cf-four-col");

        Div metaGrid = new Div(
                PageCard.stat("Nilai Waktu / Jam", hourlyValue, "#7C3AED", null),
                PageCard.stat("Jam Emas (Non-AI)", goldenHoursValue, "#EC4899", null));
        metaGrid.addClassName("cf-two-col");

        Span disclaimer = new Span(DISCLAIMER);
        disclaimer.addClassName("cf-disclaimer");

        PageCard tableCard = new PageCard();
        tableCard.add(buildToolbar(), buildGrid());

        panel.add(statsGrid, metaGrid, disclaimer, tableCard, detailSection);
        return panel;
    }

    private HorizontalLayout buildToolbar() {
        search.setPlaceholder("Cari judul / zona...");
        search.setPrefixComponent(VaadinIcon.SEARCH.create());
        search.setClearButtonVisible(true);
        search.setValueChangeMode(ValueChangeMode.LAZY);
        search.addValueChangeListener(e -> refresh());

        kindFilter.setLabel("Jenis");
        kindFilter.setItems(TripKindFilter.values());
        kindFilter.setItemLabelGenerator(TripKindFilter::label);
        kindFilter.setValue(TripKindFilter.ALL);
        kindFilter.addValueChangeListener(e -> refresh());

        sortOption.setLabel("Urutan");
        sortOption.setItems(TripSortOption.values());
        sortOption.setItemLabelGenerator(TripSortOption::label);
        sortOption.setValue(TripSortOption.NEWEST_FIRST);
        sortOption.addValueChangeListener(e -> refresh());

        Button reload = new Button("Muat ulang", VaadinIcon.REFRESH.create(), e -> refresh());
        HorizontalLayout bar = new HorizontalLayout(search, kindFilter, sortOption, reload);
        if (!readOnly) {
            Button addTrip = new Button("Tambah Rencana", VaadinIcon.PLUS.create(), e -> openTripDialog(null));
            addTrip.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            bar.add(addTrip);
        }
        bar.setWidthFull();
        bar.setAlignItems(FlexComponent.Alignment.END);
        bar.getStyle().set("flex-wrap", "wrap").set("margin-bottom", "0.75rem");
        return bar;
    }

    private Grid<Trip> buildGrid() {
        GridStyles.apply(grid);
        grid.setSelectionMode(Grid.SelectionMode.SINGLE);
        grid.addSelectionListener(e -> e.getFirstSelectedItem().ifPresent(trip -> {
            selectedTrip = trip;
            renderDetailSection();
        }));

        grid.addColumn(Trip::getTitle).setHeader("Judul").setSortable(true).setFlexGrow(2).setWidth("180px");
        grid.addComponentColumn(this::kindBadge).setHeader("Jenis")
                .setComparator(Comparator.comparing(Trip::getKind)).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(this::zoneSummary).setHeader("Zona / Shift").setFlexGrow(1).setWidth("170px");
        grid.addColumn(t -> presenter.formatDateTime(t.getDepartAt())).setHeader("Mulai")
                .setComparator(Comparator.comparing(Trip::getDepartAt)).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(this::estimationSummary).setHeader("Estimasi").setFlexGrow(1).setWidth("200px");
        grid.addComponentColumn(this::tripThumbnail).setHeader("Gambar").setAutoWidth(true).setFlexGrow(0);
        grid.addComponentColumn(this::tripActions).setHeader("Aksi").setKey("aksi").setAutoWidth(true).setFlexGrow(0);
        return grid;
    }

    private Span kindBadge(Trip t) {
        Span badge = new Span(t.getKind() == TripKind.TRAVEL ? "Lintas Zona" : "Rutinitas");
        badge.getElement().getThemeList().add("badge");
        badge.getElement().getThemeList().add(t.getKind() == TripKind.TRAVEL ? "contrast" : "primary");
        return badge;
    }

    private String zoneSummary(Trip t) {
        if (t.getKind() == TripKind.NIGHT_SHIFT) {
            return MeetingZoneAligner.friendlyName(t.getOriginZone());
        }
        return MeetingZoneAligner.friendlyName(t.getOriginZone()) + " -> " + MeetingZoneAligner.friendlyName(t.getDestZone());
    }

    private String estimationSummary(Trip t) {
        TimezoneCalculation calc = tripUseCase.calculateTrip(t);
        return presenter.formatOffsetAndDirection(calc) + " · " + presenter.formatRecovery(calc);
    }

    private Component tripThumbnail(Trip t) {
        if (!t.hasImage()) {
            return new Span("-");
        }
        return clickableThumbnail(FileStorage.urlOf(t.getImagePath()), "Gambar: " + t.getTitle());
    }

    private Image clickableThumbnail(String url, String title) {
        Image image = new Image(url, title);
        image.setHeight("38px");
        image.getStyle().set("cursor", "pointer").set("border-radius", "6px").set("object-fit", "cover");
        image.addClickListener(e -> new ImagePreviewDialog(url, title).open());
        return image;
    }

    private Component tripActions(Trip t) {
        Button stepsBtn = new Button("Detail", VaadinIcon.LIST_OL.create(), e -> {
            selectedTrip = t;
            grid.select(t);
            renderDetailSection();
        });
        stepsBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        if (readOnly) {
            return stepsBtn;
        }
        Button aiBtn = new Button(VaadinIcon.MAGIC.create(), e -> openAiDialog(t, null));
        aiBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        aiBtn.getElement().setAttribute("aria-label", "Generate AI");
        aiBtn.getElement().setAttribute("title", "Generate Jadwal AI");

        Button editBtn = new Button(VaadinIcon.EDIT.create(), e -> openTripDialog(t));
        editBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
        editBtn.getElement().setAttribute("aria-label", "Edit");
        editBtn.getElement().setAttribute("title", "Edit Rencana");

        Button deleteBtn = new Button(VaadinIcon.TRASH.create(), e -> confirmDeleteTrip(t));
        deleteBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_ICON);
        deleteBtn.getElement().setAttribute("aria-label", "Hapus");
        deleteBtn.getElement().setAttribute("title", "Hapus Rencana");

        HorizontalLayout actions = new HorizontalLayout(stepsBtn, aiBtn, editBtn, deleteBtn);
        actions.setSpacing(false);
        return actions;
    }

    public final void refresh() {
        try {
            currentTrips = tripUseCase.listTrips(
                    ownerId, search.getValue(), kindFilter.getValue(), sortOption.getValue());
            grid.setItems(currentTrips);
            syncSelectedTrip();

            DashboardSummary summary = tripUseCase.getDashboardSummary(ownerId);
            totalTripsValue.setText(String.valueOf(summary.totalTrips()));
            nearestOffsetValue.setText(presenter.formatOffsetAndDirection(summary.nearestCalculation()));
            nearestOffsetSub.setText(summary.nearestTripTitle() == null ? "Belum ada jadwal" : summary.nearestTripTitle());
            nearestRecoveryValue.setText(presenter.formatRecovery(summary.nearestCalculation()));
            nearestStepsValue.setText(
                    presenter.formatStepsProgress(summary.nearestStepsDone(), summary.nearestStepsTotal()));
            hourlyValue.setText(presenter.formatHourlyValue(summary.hourlyValue()));
            goldenHoursValue.setText(presenter.formatGoldenHours(summary.chronotype()));

            renderDetailSection();
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
    }

    private void syncSelectedTrip() {
        if (currentTrips.isEmpty()) {
            selectedTrip = null;
            return;
        }
        if (selectedTrip != null) {
            Integer wantedId = selectedTrip.getId();
            for (Trip t : currentTrips) {
                if (t.getId().equals(wantedId)) {
                    selectedTrip = t;
                    grid.select(t);
                    return;
                }
            }
        }
        selectedTrip = currentTrips.get(0);
        grid.select(selectedTrip);
    }

    private void renderDetailSection() {
        detailSection.removeAll();
        if (selectedTrip == null) {
            Div empty = new Div(new Span(readOnly
                    ? "Pengguna ini belum memiliki jadwal tersimpan."
                    : "Belum ada jadwal tersimpan. Simpan dari kalkulator tab mana saja atau klik '+ Tambah Rencana'."));
            empty.addClassName("cf-empty-box");
            detailSection.add(empty);
            return;
        }

        Trip trip = selectedTrip;
        TimezoneCalculation calc = tripUseCase.calculateTrip(trip);

        Span heading = new Span("Langkah Harian: " + trip.getTitle());
        heading.addClassName("cf-card-title");

        Span meta = new Span(zoneSummary(trip)
                + " | Tidur biasa " + presenter.formatTime(trip.getUsualSleepTime())
                + "-" + presenter.formatTime(trip.getUsualWakeTime())
                + " | Estimasi: " + presenter.formatOffsetAndDirection(calc)
                + " · " + presenter.formatRecovery(calc));
        meta.addClassName("cf-stat-label");

        HorizontalLayout headerRow = new HorizontalLayout();
        headerRow.setWidthFull();
        headerRow.setAlignItems(FlexComponent.Alignment.CENTER);
        VerticalLayout titleBlock = new VerticalLayout(heading, meta);
        titleBlock.setPadding(false);
        titleBlock.setSpacing(false);
        headerRow.add(titleBlock);
        headerRow.expand(titleBlock);

        if (!readOnly) {
            Button aiBtn = new Button("Generate Jadwal AI", VaadinIcon.MAGIC.create(), e -> openAiDialog(trip, null));
            aiBtn.addThemeVariants(ButtonVariant.LUMO_CONTRAST);
            Button addStepBtn = new Button("Tambah Langkah", VaadinIcon.PLUS.create(), e -> openAddStepDialog(trip));
            addStepBtn.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
            headerRow.add(aiBtn, addStepBtn);
        }
        headerRow.getStyle().set("flex-wrap", "wrap");
        detailSection.add(headerRow);

        try {
            List<AdaptationStep> steps = tripUseCase.listSteps(trip.getId());
            if (steps.isEmpty()) {
                Div empty = new Div(new Span(readOnly
                        ? "Belum ada langkah harian pada jadwal ini."
                        : "Belum ada langkah harian. Klik 'Generate Jadwal AI' untuk menyusun otomatis atau 'Tambah Langkah'."));
                empty.addClassName("cf-empty-box");
                detailSection.add(empty);
                return;
            }
            Div stepList = new Div();
            stepList.addClassName("cf-step-list");
            for (AdaptationStep step : steps) {
                stepList.add(buildStepRow(step));
            }
            detailSection.add(stepList);
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
    }

    private Div buildStepRow(AdaptationStep step) {
        Div row = new Div();
        row.addClassName("cf-step-item");
        if (step.isDone()) {
            row.addClassName("cf-step-item-done");
        }

        Checkbox done = new Checkbox(step.isDone());
        done.setReadOnly(readOnly);
        if (!readOnly) {
            done.addValueChangeListener(e -> {
                if (e.isFromClient()) {
                    try {
                        tripUseCase.toggleStepDone(ownerId, step.getId(), Boolean.TRUE.equals(e.getValue()));
                        refresh();
                    } catch (DomainException ex) {
                        Notifier.error(ex.getMessage());
                        done.setValue(!Boolean.TRUE.equals(e.getValue()));
                    }
                }
            });
        }

        Span dayBadge = new Span("Hari " + step.getDayNumber());
        dayBadge.addClassName("cf-step-day");

        Span typeBadge = new Span(step.getType().label());
        typeBadge.getElement().getThemeList().add("badge");
        if (step.getType() == StepType.SLEEP) {
            typeBadge.getElement().getThemeList().add("primary");
        } else if (step.getType() == StepType.CAFFEINE) {
            typeBadge.getElement().getThemeList().add("success");
        } else {
            typeBadge.getElement().getThemeList().add("contrast");
        }

        Span timeSpan = new Span(presenter.formatTime(step.getTime()));
        timeSpan.addClassName("cf-step-time");

        Span noteSpan = new Span(step.getNote() == null || step.getNote().isBlank() ? "-" : step.getNote());
        noteSpan.addClassName("cf-step-note");

        Div main = new Div(done, dayBadge, typeBadge, timeSpan, noteSpan);
        main.addClassName("cf-step-main");
        row.add(main);

        HorizontalLayout right = new HorizontalLayout();
        right.setAlignItems(FlexComponent.Alignment.CENTER);
        right.setSpacing(true);
        if (step.hasProof()) {
            right.add(clickableThumbnail(FileStorage.urlOf(step.getProofPath()), "Bukti Hari " + step.getDayNumber()));
        }
        if (!readOnly) {
            Button proofBtn = new Button("Bukti", VaadinIcon.UPLOAD.create(), e -> openStepProofDialog(step));
            proofBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_SMALL);
            Button delBtn = new Button(VaadinIcon.TRASH.create(), e -> confirmDeleteStep(step));
            delBtn.addThemeVariants(ButtonVariant.LUMO_TERTIARY, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_ICON);
            delBtn.getElement().setAttribute("title", "Hapus Langkah");
            right.add(proofBtn, delBtn);
        }
        row.add(right);
        return row;
    }

    // ------------------------------------------------------------------ Dialogs (CRUD, Langkah, AI)

    private void openTripDialog(Trip existing) {
        boolean isEdit = existing != null;
        Dialog dialog = DialogUi.create(isEdit ? "Edit Rencana" : "Tambah Rencana", isEdit ? "Edit" : "Baru");
        dialog.setWidth("600px");

        TextField title = new TextField("Judul Rencana");
        title.setWidthFull();
        title.setRequired(true);
        title.setMaxLength(200);

        ComboBox<TripKind> kind = new ComboBox<>("Jenis");
        kind.setItems(TripKind.values());
        kind.setItemLabelGenerator(TripKind::label);
        kind.setWidthFull();

        ComboBox<String> originZone = new ComboBox<>("Zona Asal");
        originZone.setItems(TimezoneWhitelist.zones());
        originZone.setItemLabelGenerator(MeetingZoneAligner::friendlyName);
        originZone.setWidthFull();

        ComboBox<String> destZone = new ComboBox<>("Zona Tujuan");
        destZone.setItems(TimezoneWhitelist.zones());
        destZone.setItemLabelGenerator(MeetingZoneAligner::friendlyName);
        destZone.setWidthFull();

        IntegerField shiftHours = new IntegerField("Pergeseran Shift (-12..12 jam, != 0)");
        shiftHours.setMin(-12);
        shiftHours.setMax(12);
        shiftHours.setStepButtonsVisible(true);
        shiftHours.setWidthFull();

        DateTimePicker departAt = new DateTimePicker("Waktu Mulai");
        departAt.setWidthFull();
        DateTimePicker arriveAt = new DateTimePicker("Waktu Selesai / Tiba");
        arriveAt.setWidthFull();

        TimePicker sleepTime = new TimePicker("Jam Tidur Biasa");
        sleepTime.setWidthFull();
        TimePicker wakeTime = new TimePicker("Jam Bangun Biasa");
        wakeTime.setWidthFull();

        if (isEdit) {
            title.setValue(existing.getTitle());
            kind.setValue(existing.getKind());
            originZone.setValue(existing.getOriginZone());
            destZone.setValue(existing.getDestZone());
            if (existing.getShiftHours() != null) {
                shiftHours.setValue(existing.getShiftHours());
            }
            departAt.setValue(existing.getDepartAt());
            arriveAt.setValue(existing.getArriveAt());
            sleepTime.setValue(existing.getUsualSleepTime());
            wakeTime.setValue(existing.getUsualWakeTime());
        } else {
            kind.setValue(TripKind.TRAVEL);
            originZone.setValue("Asia/Jakarta");
            destZone.setValue("Asia/Seoul");
            departAt.setValue(LocalDateTime.now(clock).plusDays(1).withHour(8).withMinute(0).withSecond(0).withNano(0));
            arriveAt.setValue(LocalDateTime.now(clock).plusDays(1).withHour(17).withMinute(0).withSecond(0).withNano(0));
            sleepTime.setValue(LocalTime.of(22, 0));
            wakeTime.setValue(LocalTime.of(6, 0));
        }

        Runnable syncKindFields = () -> {
            boolean nightShift = kind.getValue() == TripKind.NIGHT_SHIFT;
            destZone.setVisible(!nightShift);
            shiftHours.setVisible(nightShift);
            if (nightShift && originZone.getValue() != null) {
                destZone.setValue(originZone.getValue());
            }
        };
        kind.addValueChangeListener(e -> syncKindFields.run());
        syncKindFields.run();

        String[] fileName = new String[1];
        byte[][] fileData = new byte[1][];
        Upload upload = createImageUpload("Seret gambar rencana (opsional) ke sini", fileName, fileData);

        ProgressBar bar = DialogUi.progressBar();
        VerticalLayout body = new VerticalLayout(title, kind, originZone, destZone, shiftHours,
                departAt, arriveAt, sleepTime, wakeTime, new Span("Gambar Rencana (opsional)"), upload, bar);
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            String oldImage = isEdit ? existing.getImagePath() : null;
            String stored = fileData[0] == null ? oldImage : storage.store(fileName[0], fileData[0]);
            try {
                Trip result;
                if (isEdit) {
                    result = tripUseCase.updateTrip(ownerId, existing.getId(), title.getValue(), kind.getValue(),
                            originZone.getValue(), destZone.getValue(), departAt.getValue(), arriveAt.getValue(),
                            sleepTime.getValue(), wakeTime.getValue(), shiftHours.getValue(), stored);
                    if (fileData[0] != null) {
                        storage.delete(oldImage);
                    }
                } else {
                    result = tripUseCase.createTrip(ownerId, title.getValue(), kind.getValue(),
                            originZone.getValue(), destZone.getValue(), departAt.getValue(), arriveAt.getValue(),
                            sleepTime.getValue(), wakeTime.getValue(), shiftHours.getValue(), stored);
                }
                return result;
            } catch (DomainException ex) {
                if (fileData[0] != null) {
                    storage.delete(stored);
                }
                throw ex;
            }
        }, saved -> {
            selectedTrip = saved;
            Notifier.ok(isEdit ? presenter.tripUpdatedMessage(saved) : presenter.tripAddedMessage(saved));
            dialog.close();
            refresh();
        }, Notifier::error, save, cancel));

        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void confirmDeleteTrip(Trip t) {
        Dialog dialog = DialogUi.create("Konfirmasi Hapus Rencana", "Hapus");
        ProgressBar bar = DialogUi.progressBar();
        dialog.add(new VerticalLayout(
                new Span("Hapus rencana \"" + t.getTitle() + "\" beserta seluruh langkahnya?"),
                bar));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button confirm = new Button("Hapus");
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(e -> Async.run(bar, () -> {
            List<AdaptationStep> tripSteps = tripUseCase.listSteps(t.getId());
            tripUseCase.deleteTrip(ownerId, t.getId());
            if (t.hasImage()) {
                storage.delete(t.getImagePath());
            }
            for (AdaptationStep s : tripSteps) {
                if (s.hasProof()) {
                    storage.delete(s.getProofPath());
                }
            }
            return t;
        }, deleted -> {
            if (selectedTrip != null && deleted.getId().equals(selectedTrip.getId())) {
                selectedTrip = null;
            }
            Notifier.ok(presenter.tripDeletedMessage(deleted));
            dialog.close();
            refresh();
        }, Notifier::error, confirm, cancel));
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void openAddStepDialog(Trip trip) {
        Dialog dialog = DialogUi.create("Tambah Langkah Harian", "Langkah");
        IntegerField day = new IntegerField("Hari ke- (1..7)");
        day.setMin(1);
        day.setMax(7);
        day.setValue(1);
        day.setStepButtonsVisible(true);
        day.setWidthFull();

        ComboBox<StepType> type = new ComboBox<>("Tipe");
        type.setItems(StepType.values());
        type.setItemLabelGenerator(StepType::label);
        type.setValue(StepType.SLEEP);
        type.setWidthFull();

        TimePicker time = new TimePicker("Jam Setempat");
        time.setValue(LocalTime.of(22, 0));
        time.setWidthFull();

        TextField note = new TextField("Catatan");
        note.setMaxLength(500);
        note.setWidthFull();

        String[] fileName = new String[1];
        byte[][] fileData = new byte[1][];
        Upload upload = createImageUpload("Seret bukti (opsional) ke sini", fileName, fileData);

        ProgressBar bar = DialogUi.progressBar();
        VerticalLayout body = new VerticalLayout(day, type, time, note, new Span("Bukti (opsional)"), upload, bar);
        body.setPadding(false);
        dialog.add(body);

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            int dayVal = day.getValue() == null ? 0 : day.getValue();
            AdaptationStep saved = tripUseCase.addStep(ownerId, trip.getId(), dayVal,
                    type.getValue(), time.getValue(), note.getValue());
            if (fileData[0] != null) {
                String stored = storage.store(fileName[0], fileData[0]);
                try {
                    tripUseCase.updateStepProof(ownerId, saved.getId(), stored);
                } catch (DomainException ex) {
                    storage.delete(stored);
                    throw ex;
                }
            }
            return saved;
        }, saved -> {
            Notifier.ok("Langkah ditambahkan");
            dialog.close();
            refresh();
        }, Notifier::error, save, cancel));
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void openStepProofDialog(AdaptationStep step) {
        Dialog dialog = DialogUi.create("Unggah Bukti Langkah", "Bukti");
        String[] fileName = new String[1];
        byte[][] fileData = new byte[1][];
        Upload upload = createImageUpload("Seret gambar bukti ke sini", fileName, fileData);
        ProgressBar bar = DialogUi.progressBar();
        dialog.add(new VerticalLayout(upload, bar));

        Button cancel = new Button("Batal", e -> dialog.close());
        Button save = new Button("Simpan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            String stored = storage.store(fileName[0], fileData[0]);
            String oldProof = step.getProofPath();
            try {
                tripUseCase.updateStepProof(ownerId, step.getId(), stored);
            } catch (DomainException ex) {
                storage.delete(stored);
                throw ex;
            }
            storage.delete(oldProof);
            return stored;
        }, ok -> {
            Notifier.ok("Bukti langkah diperbarui");
            dialog.close();
            refresh();
        }, Notifier::error, save, cancel));
        dialog.getFooter().add(cancel, save);
        dialog.open();
    }

    private void confirmDeleteStep(AdaptationStep step) {
        Dialog dialog = DialogUi.create("Konfirmasi Hapus Langkah", "Hapus");
        ProgressBar bar = DialogUi.progressBar();
        dialog.add(new VerticalLayout(
                new Span("Hapus langkah Hari " + step.getDayNumber() + " (" + step.getType().label() + ")?"),
                bar));
        Button cancel = new Button("Batal", e -> dialog.close());
        Button confirm = new Button("Hapus");
        confirm.addThemeVariants(ButtonVariant.LUMO_PRIMARY, ButtonVariant.LUMO_ERROR);
        confirm.addClickListener(e -> Async.run(bar, () -> {
            tripUseCase.deleteStep(ownerId, step.getId());
            if (step.hasProof()) {
                storage.delete(step.getProofPath());
            }
            return step;
        }, ok -> {
            Notifier.ok("Langkah dihapus");
            dialog.close();
            refresh();
        }, Notifier::error, confirm, cancel));
        dialog.getFooter().add(cancel, confirm);
        dialog.open();
    }

    private void openAiDialog(Trip trip, String prefillPrompt) {
        Dialog dialog = DialogUi.create("Susun Jadwal Harian dengan AI", "AI");
        dialog.setWidth("720px");

        TimezoneCalculation calc = tripUseCase.calculateTrip(trip);
        Span summary = new Span("Rencana: " + trip.getTitle()
                + " | Estimasi: " + presenter.formatOffsetAndDirection(calc)
                + " | " + presenter.formatRecovery(calc) + " · Bukan saran medis.");
        summary.addClassName("cf-disclaimer");

        TextArea prompt = new TextArea("Konteks Tambahan untuk AI");
        prompt.setWidthFull();
        prompt.setMinHeight("110px");
        prompt.setMaxLength(4000);
        if (prefillPrompt != null && !prefillPrompt.isBlank()) {
            prompt.setValue(prefillPrompt);
        } else {
            prompt.setPlaceholder("Contoh: terbang Medan ke Seoul besok, biasa tidur 22.00, bangun 06.00");
        }

        ProgressBar bar = DialogUi.progressBar();

        Grid<AiGeneratedStep> preview = new Grid<>();
        preview.addColumn(AiGeneratedStep::dayNumber).setHeader("Hari").setAutoWidth(true);
        preview.addColumn(i -> i.type().label()).setHeader("Tipe").setAutoWidth(true);
        preview.addColumn(i -> presenter.formatTime(i.time())).setHeader("Jam").setAutoWidth(true);
        preview.addColumn(AiGeneratedStep::note).setHeader("Catatan").setFlexGrow(1);
        preview.setHeight("240px");
        preview.setVisible(false);

        VerticalLayout body = new VerticalLayout(summary, prompt, bar, preview);
        body.setPadding(false);
        dialog.add(body);

        List<AiGeneratedStep> generated = new ArrayList<>();
        Button cancel = new Button("Batal", e -> dialog.close());
        Button process = new Button("Proses AI", VaadinIcon.MAGIC.create());
        Button apply = new Button("Terapkan");
        apply.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        apply.setEnabled(false);

        process.addClickListener(e -> {
            apply.setEnabled(false);
            Async.run(bar, () -> jamAiUseCase.generateSchedule(ownerId, trip.getId(), prompt.getValue()), items -> {
                generated.clear();
                generated.addAll(items);
                preview.setItems(items);
                preview.setVisible(true);
                apply.setEnabled(true);
            }, Notifier::error, process);
        });

        apply.addClickListener(e -> Async.run(bar,
                () -> jamAiUseCase.applySchedule(ownerId, trip.getId(), new ArrayList<>(generated)),
                saved -> {
                    selectedTrip = trip;
                    Notifier.ok(presenter.aiAppliedMessage(saved.size()));
                    dialog.close();
                    refresh();
                }, Notifier::error, apply, process, cancel));

        dialog.getFooter().add(cancel, process, apply);
        dialog.open();
    }

    private static Upload createImageUpload(String dropLabel, String[] fileNameHolder, byte[][] fileDataHolder) {
        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) FileStorage.MAX_BYTES);
        upload.setDropLabel(new Span(dropLabel));
        upload.addSucceededListener(e -> {
            try {
                fileDataHolder[0] = buffer.getInputStream().readAllBytes();
                fileNameHolder[0] = e.getFileName();
            } catch (IOException ex) {
                Notifier.error("Gagal membaca file");
            }
        });
        upload.addFileRejectedListener(e -> Notifier.error(e.getErrorMessage()));
        upload.getElement().addEventListener("file-remove", e -> {
            fileDataHolder[0] = null;
            fileNameHolder[0] = null;
        });
        return upload;
    }

    private static long parseRupiah(String raw, String label) throws ValidationException {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(label + " wajib diisi");
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " terlalu besar");
        }
    }

    private static void showOnly(VerticalLayout active, VerticalLayout... all) {
        for (VerticalLayout panel : all) {
            panel.setVisible(panel == active);
        }
    }
}
