package com.peerup.controller;

import com.peerup.data.PeerUpData;
import com.peerup.data.PeerUpData.*;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** Actions shared by PeerUp's FXML screens. */
public abstract class ScreenController {
    public static String user = "student";
    public static String role = "Student / Tutee";
    public static String partner = "";
    public static Tutor chosen;
    private static String searchQuery = "";
    private static Session selectedSession;
    private static Request selectedRequest;

    @FXML private Label greeting, profileLabel, screenKey, detailSubject, detailStatus, detailWhen, ratingStatus;
    @FXML private ImageView profileAvatar, tutorAvatar, otherAvatar;
    @FXML private TextField email, query, name, subjects, availability, time, message, tutorYear, tutorProgram;
    @FXML private PasswordField password;
    @FXML private TextArea note, ratingFeedback;
    @FXML private DatePicker date;
    @FXML private ComboBox<String> roleChoice, contactBox, subjectBox, filterChoice, sortChoice;
    @FXML private ComboBox<Tutor> ratingTutor;
    @FXML private ComboBox<Integer> stars;
    @FXML private ListView<Tutor> tutorList;
    @FXML private ListView<String> rows, historyRows;
    @FXML private ListView<Message> chat;

    private String screen = "";

    @FXML public void initialize() {
        screen = screenKey == null ? "" : screenKey.getText();
        if (roleChoice != null) {
            roleChoice.setItems(FXCollections.observableArrayList("Student / Tutee", "Peer Tutor"));
            roleChoice.getSelectionModel().selectFirst();
        }
        if (chat != null) configureChatCells();
        if (tutorList != null) configureTutorCells();
        if (rows != null) configurePeopleRows();
        if (stars != null) stars.getSelectionModel().select(Integer.valueOf(5));
        if (filterChoice != null) {
            filterChoice.setItems(FXCollections.observableArrayList("All tutors", "Available only"));
            filterChoice.setMaxWidth(Double.MAX_VALUE);
            filterChoice.getSelectionModel().selectFirst();
        }
        if (sortChoice != null) {
            sortChoice.setItems(FXCollections.observableArrayList("Rating (high to low)", "Name (A-Z)", "Availability (A-Z)"));
            sortChoice.setMaxWidth(Double.MAX_VALUE);
            sortChoice.getSelectionModel().selectFirst();
        }
        if (query != null && screen.equals("tutors") && !searchQuery.isBlank()) { query.setText(searchQuery); }
        if (screen.equals("profile") && role.equals("Peer Tutor")) { Tutor existing = findTutorForUser(); if (existing != null) { tutorYear.setText(existing.year()); tutorProgram.setText(existing.program()); } }
        if (subjectBox != null && chosen != null)
            subjectBox.setItems(FXCollections.observableArrayList(chosen.subjects().split(",\\s*")));
        if (screen.equals("profile") && role.equals("Peer Tutor")) {
            Tutor t = findTutorForUser();
            if (t != null) { name.setText(t.name()); name.setEditable(false); subjects.setText(t.subjects()); availability.setText(t.availability()); tutorYear.setText(t.year()); tutorProgram.setText(t.program()); }
        }
        if (profileAvatar != null) setAvatar(profileAvatar, currentUserAvatarKey(), 54);
        if (tutorAvatar != null && chosen != null) setAvatar(tutorAvatar, chosen.name(), 96);
        if (otherAvatar != null && selectedSession != null) setAvatar(otherAvatar,
                role.equals("Peer Tutor") ? selectedSession.student() : selectedSession.tutor(), 54);
        refresh();
        if (screen.equals("tutors")) applySearch();
    }

    private void refresh() {
        if (greeting != null) greeting.setText("Hello, " + capitalize(user) + "!");
        if (tutorList != null) tutorList.setItems(FXCollections.observableArrayList(PeerUpData.tutors));
        if (ratingTutor != null) {
            List<Tutor> eligible = rateableTutors();
            ratingTutor.setItems(FXCollections.observableArrayList(eligible));
            if (ratingStatus != null) {
                ratingStatus.setText(role.equals("Peer Tutor")
                        ? "Ratings can be submitted from a student / tutee account."
                        : eligible.isEmpty() ? "Complete a tutoring session before rating a tutor."
                          : "Choose a tutor from your completed sessions, select stars, and write a review.");
            }
        }
        if (stars != null) stars.setItems(FXCollections.observableArrayList(1, 2, 3, 4, 5));
        if (historyRows != null) historyRows.setItems(FXCollections.observableArrayList(PeerUpData.history));
        if (rows != null) {
            if (screen.equals("notifications")) rows.setItems(FXCollections.observableArrayList(PeerUpData.notices.stream().sorted().map(Object::toString).toList()));
            else if (screen.equals("ratings")) rows.setItems(FXCollections.observableArrayList(PeerUpData.history.stream().filter(h -> h.startsWith("Feedback • ")).toList()));
            else if (screen.equals("requests")) {
                List<Request> own = ownRequests();
                rows.setItems(FXCollections.observableArrayList(own.stream().map(Object::toString).toList()));
                rows.getSelectionModel().selectedIndexProperty().addListener((o, a, b) -> { int i = b.intValue(); selectedRequest = i >= 0 && i < own.size() ? own.get(i) : null; });
            } else if (screen.equals("sessions") || screen.equals("dashboard")) {
                List<Session> own = ownSessions();
                rows.setItems(FXCollections.observableArrayList(own.stream().map(Object::toString).toList()));
            }
        }
        if (profileLabel != null && chosen != null) profileLabel.setText(chosen.name() + "\n" + chosen.year() + " • " + chosen.program() + " • UNO-R\n★ " + String.format(Locale.US, "%.1f", chosen.rating()) + " (" + chosen.ratingCount() + " reviews)\nSubjects: " + chosen.subjects() + "\nAvailability: " + chosen.availability());
        if (detailSubject != null && selectedSession != null) {
            detailSubject.setText(selectedSession.subject()); detailStatus.setText("with " + (role.equals("Peer Tutor") ? selectedSession.student() : selectedSession.tutor()) + " • " + selectedSession.state()); detailWhen.setText(selectedSession.date() + " • " + selectedSession.time());
        }
        refreshContacts();
    }

    private List<Request> ownRequests() { return PeerUpData.requests.stream().filter(r -> r.state().equals("Pending") && (role.equals("Peer Tutor") ? r.tutor().equalsIgnoreCase(tutorName()) : r.student().equalsIgnoreCase(user))).toList(); }
    private List<Session> ownSessions() { return PeerUpData.sessions.stream().filter(s -> role.equals("Peer Tutor") ? s.tutor().equalsIgnoreCase(tutorName()) : s.student().equalsIgnoreCase(user)).toList(); }
    private void refreshContacts() {
        if (contactBox == null) return;
        List<String> contacts = new ArrayList<>();
        if (role.equals("Peer Tutor")) {
            ownRequests().forEach(r -> contacts.add(r.student()));
            ownSessions().forEach(s -> contacts.add(s.student()));
        } else PeerUpData.tutors.forEach(t -> contacts.add(userKey(t.name())));
        PeerUpData.messages.stream().filter(m -> m.from().equalsIgnoreCase(user) || m.to().equalsIgnoreCase(user)).forEach(m -> contacts.add(m.from().equalsIgnoreCase(user) ? m.to() : m.from()));
        String previous = contactBox.getValue();
        List<String> unique = contacts.stream().distinct().collect(Collectors.toList());
        contactBox.setItems(FXCollections.observableArrayList(unique));
        if (previous != null && unique.contains(previous)) contactBox.setValue(previous);
        else if (!unique.isEmpty()) contactBox.getSelectionModel().selectFirst();
        showChat();
    }
    private Tutor findTutorForUser() { return PeerUpData.tutors.stream().filter(t -> userKey(t.name()).equalsIgnoreCase(user)).findFirst().orElse(null); }
    private String tutorName() { Tutor t = findTutorForUser(); return t == null ? capitalize(user) : t.name(); }
    private static String userKey(String value) { return value.split("\\s+")[0].toLowerCase(Locale.ROOT); }
    private static String capitalize(String value) { return value == null || value.isBlank() ? "" : Character.toUpperCase(value.charAt(0)) + value.substring(1); }

    private String currentUserAvatarKey() {
        Tutor tutor = role.equals("Peer Tutor") ? findTutorForUser() : null;
        return tutor == null ? user : tutor.name();
    }

    private static void setAvatar(ImageView view, String identity, double size) {
        String key = canonicalAvatarIdentity(identity);
        int number = Math.floorMod(key.hashCode(), 9) + 1;
        var resource = ScreenController.class.getResource("/com/peerup/view/avatars/avatar-" + number + ".png");
        if (resource != null) view.setImage(new Image(resource.toExternalForm(), size, size, true, true));
        view.setFitWidth(size);
        view.setFitHeight(size);
        view.setPreserveRatio(true);
        view.setSmooth(true);
    }

    private static String canonicalAvatarIdentity(String identity) {
        String key = identity == null || identity.isBlank() ? "guest" : identity.trim().toLowerCase(Locale.ROOT);
        int at = key.indexOf('@');
        if (at > 0) key = key.substring(0, at);
        for (Tutor tutor : PeerUpData.tutors) {
            if (key.equalsIgnoreCase(tutor.name()) || key.equalsIgnoreCase(userKey(tutor.name()))) {
                return tutor.name().trim().toLowerCase(Locale.ROOT);
            }
        }
        return key;
    }

    @FXML public void continueLogin() { MainController.show("login"); }
    @FXML public void logout() { user = ""; role = "Student / Tutee"; chosen = null; selectedSession = null; selectedRequest = null; MainController.logout(); }
    @FXML public void login() {
        String address = email == null ? "" : email.getText().trim().toLowerCase(Locale.ROOT);
        Account account = PeerUpData.accounts.get(address);
        if (account == null || password == null || !account.passwordHash().equals(PeerUpData.hash(password.getText()))) { alert("Invalid login. Demo accounts: student@unor.edu.ph / student123 or mika@unor.edu.ph / tutor123."); return; }
        user = address.substring(0, address.indexOf('@'));
        role = account.role();
        MainController.setAuthenticated(true);
        MainController.show("dashboard");
    }
    @FXML public void register() {
        String address = email == null ? "" : email.getText().trim().toLowerCase(Locale.ROOT);
        if (!address.matches("[a-z0-9._-]+@unor\\.edu\\.ph") || password == null || password.getText().length() < 6) { alert("Enter a valid UNO-R email and a password of at least 6 characters."); return; }
        if (PeerUpData.accounts.containsKey(address)) { alert("That account already exists."); return; }
        String newRole = roleChoice == null || roleChoice.getValue() == null ? "Student / Tutee" : roleChoice.getValue();
        PeerUpData.accounts.put(address, new Account(address, PeerUpData.hash(password.getText()), newRole));
        if (newRole.equals("Peer Tutor")) PeerUpData.tutors.add(new Tutor(capitalize(address.substring(0, address.indexOf('@'))), "3rd Year", "BSIT", "", "Not set", 0, 0));
        PeerUpData.history.add("Registered " + address + " as " + newRole); PeerUpData.save(); alert("Account registered. Log in to continue.");
    }
    @FXML public void filterAll() { if (filterChoice != null) filterChoice.setValue("All tutors"); applySearch(); }
    @FXML public void filterAvailable() { if (filterChoice != null) filterChoice.setValue("Available only"); applySearch(); }
    @FXML public void filterTopRated() { if (sortChoice != null) sortChoice.setValue("Rating (high to low)"); applySearch(); }
    @FXML public void find() {
        searchQuery = query == null ? "" : query.getText().trim();
        if (tutorList == null) { MainController.show("tutors"); return; }
        applySearch();
    }

    private void configureTutorCells() {
        tutorList.setCellFactory(list -> new ListCell<>() {
            private final ImageView avatar = new ImageView();
            private final Label tutorName = new Label();
            private final Label metadata = new Label();
            private final Label ratingAvailability = new Label();
            private final Label arrow = new Label("›");
            private final VBox details = new VBox(5, tutorName, metadata, ratingAvailability);
            private final HBox row = new HBox(14, avatar, details, arrow);

            {
                avatar.setFitWidth(56);
                avatar.setFitHeight(56);
                avatar.setPreserveRatio(true);
                tutorName.getStyleClass().add("tutor-name");
                metadata.getStyleClass().add("tutor-metadata");
                ratingAvailability.getStyleClass().add("tutor-rating");
                arrow.getStyleClass().add("tutor-arrow");
                details.setAlignment(Pos.CENTER_LEFT);
                row.setAlignment(Pos.CENTER_LEFT);
                row.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(details, Priority.ALWAYS);
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(Tutor tutor, boolean empty) {
                super.updateItem(tutor, empty);
                if (empty || tutor == null) {
                    setGraphic(null);
                    return;
                }
                setAvatar(avatar, tutor.name(), 56);
                tutorName.setText(tutor.name());
                metadata.setText(tutor.program() + " • " + tutor.year().toLowerCase(Locale.ROOT) + " • " + tutor.subjects());
                String availability = tutor.availability().equalsIgnoreCase("Not set") ? "Availability not set" : "Available";
                ratingAvailability.setText("★ " + String.format(Locale.US, "%.1f", tutor.rating()) + "  •  " + availability);
                setGraphic(row);
            }
        });
    }

    private void configurePeopleRows() {
        rows.setCellFactory(list -> new ListCell<>() {
            private final ImageView avatar = new ImageView();
            private final Label text = new Label();
            private final HBox content = new HBox(12, avatar, text);

            {
                avatar.setFitWidth(42);
                avatar.setFitHeight(42);
                avatar.setPreserveRatio(true);
                text.setWrapText(true);
                text.setMaxWidth(Double.MAX_VALUE);
                content.setAlignment(Pos.CENTER_LEFT);
                content.setMaxWidth(Double.MAX_VALUE);
                HBox.setHgrow(text, Priority.ALWAYS);
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                text.setText(item);
                setAvatar(avatar, identityForRow(getIndex(), item), 42);
                setGraphic(content);
            }
        });
    }

    private String identityForRow(int index, String item) {
        if (screen.equals("requests")) {
            List<Request> items = ownRequests();
            if (index >= 0 && index < items.size()) return role.equals("Peer Tutor") ? items.get(index).student() : items.get(index).tutor();
        } else if (screen.equals("sessions") || screen.equals("dashboard")) {
            List<Session> items = ownSessions();
            if (index >= 0 && index < items.size()) return role.equals("Peer Tutor") ? items.get(index).student() : items.get(index).tutor();
        } else if (screen.equals("ratings") && item.startsWith("Feedback • ")) {
            String[] parts = item.split(" • ", 3);
            if (parts.length > 1) return parts[1];
        }
        return currentUserAvatarKey();
    }

    @FXML public void ratingTutorSelected() {
        if (ratingStatus == null || ratingTutor == null || ratingTutor.getValue() == null) return;
        Tutor t = ratingTutor.getValue();
        ratingStatus.setText("Your review will update " + t.name() + "'s "
                + String.format(Locale.US, "%.1f", t.rating()) + " average across " + t.ratingCount() + " reviews.");
    }
    @FXML public void applySearch() {
        if (tutorList == null) return;
        String q = query == null ? "" : query.getText().trim().toLowerCase(Locale.ROOT);
        String selectedFilter = filterChoice == null ? "All tutors" : Objects.toString(filterChoice.getValue(), "All tutors");
        String selectedSort = sortChoice == null ? "Rating (high to low)" : Objects.toString(sortChoice.getValue(), "Rating (high to low)");
        List<Tutor> results = PeerUpData.tutors.stream()
                .filter(t -> (t.name() + " " + t.subjects() + " " + t.availability() + " " + t.program() + " " + t.year()).toLowerCase(Locale.ROOT).contains(q))
                .filter(t -> !selectedFilter.equals("Available only") || !t.availability().equalsIgnoreCase("Not set"))
                .sorted(selectedSort.startsWith("Name") ? Comparator.comparing(Tutor::name, String.CASE_INSENSITIVE_ORDER)
                        : selectedSort.startsWith("Availability") ? Comparator.comparing(Tutor::availability, String.CASE_INSENSITIVE_ORDER)
                          : Comparator.comparingDouble(Tutor::rating).reversed())
                .toList();
        PeerUpData.searchResults.clear(); PeerUpData.searchResults.addAll(results); tutorList.setItems(FXCollections.observableArrayList(results));
    }
    @FXML public void openTutor() { if (tutorList != null && tutorList.getSelectionModel().getSelectedItem() != null) { chosen = tutorList.getSelectionModel().getSelectedItem(); MainController.show("tutor-profile"); } }
    @FXML public void openTutorOnDoubleClick(javafx.scene.input.MouseEvent event) { if (event.getClickCount() == 2) openTutor(); }
    @FXML public void requestSelected() {
        if (role.equals("Peer Tutor")) { alert("Sign in with a student / tutee account to request tutoring."); return; }
        if (tutorList == null || tutorList.getSelectionModel().getSelectedItem() == null) { alert("Select a tutor from the list first."); return; }
        chosen = tutorList.getSelectionModel().getSelectedItem(); MainController.show("request");
    }
    @FXML public void request() { if (chosen == null) { alert("Choose a tutor first."); return; } MainController.show("request"); }
    @FXML public void sendRequest() {
        if (chosen == null) { alert("Choose a tutor first."); return; }
        if (date == null || date.getValue() == null || time == null || time.getText().isBlank()) { alert("Choose a date and enter a time."); return; }
        String d = date.getValue().toString(), tm = time.getText().trim();
        String subj = subjectBox == null || subjectBox.getValue() == null ? chosen.subjects() : subjectBox.getValue();
        boolean clash = PeerUpData.sessions.stream().anyMatch(s -> s.tutor().equalsIgnoreCase(chosen.name()) && s.date().equals(d) && s.time().equalsIgnoreCase(tm) && active(s));
        if (clash) { alert("The tutor already has a session at that date and time."); return; }
        Request req = new Request(user, chosen.name(), subj, d, tm, note == null ? "" : note.getText().trim(), "Pending", LocalDateTime.now());
        PeerUpData.requests.offer(req); PeerUpData.history.add("Request sent to " + chosen.name());
        PeerUpData.notices.offer(new Notice(LocalDateTime.now(), "Tutoring request sent to " + chosen.name()));
        MainController.pushUndo(() -> PeerUpData.requests.remove(req)); PeerUpData.save(); MainController.show("dashboard");
    }
    private static boolean active(Session s) { return !s.state().equals("Cancelled") && !s.state().equals("Completed"); }
    @FXML public void accept() { processRequest(true); }
    @FXML public void decline() { processRequest(false); }
    private void processRequest(boolean yes) {
        Request req = selectedRequest != null && ownRequests().contains(selectedRequest) ? selectedRequest : ownRequests().stream().findFirst().orElse(null);
        if (req == null) { alert("There are no pending requests. Select a request first."); return; }
        if (yes && PeerUpData.sessions.stream().anyMatch(s -> s.tutor().equalsIgnoreCase(req.tutor()) && s.date().equals(req.date()) && s.time().equalsIgnoreCase(req.time()) && active(s))) { alert("This request conflicts with an existing session; it remains pending."); return; }
        List<Request> beforeQueue = new ArrayList<>(PeerUpData.requests);
        PeerUpData.requests.remove(req);
        Session created = yes ? new Session(req.student(), req.tutor(), req.subject(), req.date(), req.time(), "Confirmed") : null;
        if (created != null) PeerUpData.sessions.add(created);
        String action = yes ? "Accepted" : "Declined";
        PeerUpData.history.add(action + " tutoring request from " + req.student());
        PeerUpData.notices.offer(new Notice(LocalDateTime.now(), action + " tutoring request " + req.student() + " sent to " + req.tutor()));
        MainController.pushUndo(() -> { PeerUpData.requests.clear(); PeerUpData.requests.addAll(beforeQueue); if (created != null) PeerUpData.sessions.remove(created); });
        selectedRequest = null; PeerUpData.save(); refresh();
    }
    @FXML public void markComplete() { changeSessionState("Completed"); }
    @FXML public void cancelSession() { changeSessionState("Cancelled"); }
    private void changeSessionState(String state) {
        Session old = selectedSession;
        if (old == null && rows != null) { int i = rows.getSelectionModel().getSelectedIndex(); List<Session> own = ownSessions(); if (i >= 0 && i < own.size()) old = own.get(i); }
        if (old == null) { alert("Select a session first."); return; }
        Session before = old, updated = new Session(old.student(), old.tutor(), old.subject(), old.date(), old.time(), state);
        PeerUpData.sessions.remove(old); PeerUpData.sessions.add(updated); selectedSession = updated;
        PeerUpData.history.add("Session " + state.toLowerCase(Locale.ROOT) + " • " + old.subject());
        MainController.pushUndo(() -> { PeerUpData.sessions.remove(updated); PeerUpData.sessions.add(before); selectedSession = before; });
        PeerUpData.save(); refresh();
    }
    @FXML public void openSessionDetails() {
        if (historyRows != null) historyRows.setItems(FXCollections.observableArrayList(PeerUpData.history));
        if (rows != null) { int i = rows.getSelectionModel().getSelectedIndex(); List<Session> own = ownSessions(); if (i >= 0 && i < own.size()) selectedSession = own.get(i); }
        if (selectedSession == null) { alert("Select a session first."); return; } MainController.show("session-details");
    }
    @FXML public void reschedule() {
        if (selectedSession == null) { alert("Select a session first."); return; }
        TextInputDialog dialog = new TextInputDialog(selectedSession.date() + " " + selectedSession.time()); dialog.setHeaderText("Enter new date and time"); dialog.setContentText("Use YYYY-MM-DD HH:MM AM/PM");
        dialog.showAndWait().ifPresent(value -> { String[] p = value.trim().split("\\s+", 2); if (p.length < 2) { alert("Enter date and time."); return; }
            Session old = selectedSession; boolean clash = PeerUpData.sessions.stream().anyMatch(s -> s != old && s.tutor().equalsIgnoreCase(old.tutor()) && s.date().equals(p[0]) && s.time().equalsIgnoreCase(p[1]) && active(s));
            if (clash) { alert("That tutor already has a session then."); return; }
            Session updated = new Session(old.student(), old.tutor(), old.subject(), p[0], p[1], "Rescheduled"); PeerUpData.sessions.remove(old); PeerUpData.sessions.add(updated); selectedSession = updated;
            PeerUpData.history.add("Session rescheduled • " + old.tutor()); MainController.pushUndo(() -> { PeerUpData.sessions.remove(updated); PeerUpData.sessions.add(old); selectedSession = old; }); PeerUpData.save(); refresh();
        });
    }
    @FXML public void showChat() {
        if (chat == null || contactBox == null || contactBox.getValue() == null) return;
        partner = contactBox.getValue();
        chat.setItems(FXCollections.observableArrayList(PeerUpData.messages.stream()
                .filter(m -> (m.from().equalsIgnoreCase(user) && m.to().equalsIgnoreCase(partner))
                        || (m.from().equalsIgnoreCase(partner) && m.to().equalsIgnoreCase(user)))
                .toList()));
        if (!chat.getItems().isEmpty()) chat.scrollTo(chat.getItems().size() - 1);
    }

    private void configureChatCells() {
        chat.getStyleClass().add("chat-list");
        chat.setCellFactory(list -> new ListCell<>() {
            private final VBox content = new VBox(3);
            private final HBox messageLine = new HBox(7);
            private final Region spacer = new Region();
            private final ImageView avatar = new ImageView();
            private final Label bubble = new Label();
            private final Label timeLabel = new Label();
            private final Label dayLabel = new Label();
            private final DateTimeFormatter clock = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault());

            {
                bubble.setWrapText(true);
                bubble.setMaxWidth(285);
                avatar.setFitWidth(34);
                avatar.setFitHeight(34);
                avatar.setPreserveRatio(true);
                bubble.getStyleClass().add("chat-bubble");
                timeLabel.getStyleClass().add("chat-time");
                dayLabel.getStyleClass().add("chat-day");
                timeLabel.setMaxWidth(Double.MAX_VALUE);
                dayLabel.setAlignment(Pos.CENTER);
                dayLabel.setMaxWidth(Double.MAX_VALUE);
                messageLine.setMaxWidth(Double.MAX_VALUE);
                content.setMaxWidth(Double.MAX_VALUE);
                content.getChildren().addAll(messageLine, timeLabel, dayLabel);
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(Message item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                boolean outgoing = item.from().equalsIgnoreCase(ScreenController.user);
                setAvatar(avatar, outgoing ? ScreenController.user : ScreenController.partner, 34);
                bubble.setText(item.body());
                bubble.getStyleClass().setAll("chat-bubble", outgoing ? "chat-bubble-outgoing" : "chat-bubble-incoming");
                if (outgoing) {
                    messageLine.getChildren().setAll(spacer, bubble, avatar);
                    messageLine.setAlignment(Pos.CENTER_RIGHT);
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    timeLabel.setAlignment(Pos.CENTER_RIGHT);
                } else {
                    messageLine.getChildren().setAll(avatar, bubble, spacer);
                    messageLine.setAlignment(Pos.CENTER_LEFT);
                    HBox.setHgrow(spacer, Priority.ALWAYS);
                    timeLabel.setAlignment(Pos.CENTER_LEFT);
                }
                timeLabel.setText(item.at().format(clock));
                LocalDate sentDate = item.at().toLocalDate();
                if (sentDate.equals(LocalDate.now().minusDays(1))) {
                    dayLabel.setText("Yesterday");
                    dayLabel.setVisible(true);
                    dayLabel.setManaged(true);
                } else if (sentDate.isBefore(LocalDate.now().minusDays(1))) {
                    dayLabel.setText(item.at().format(DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())));
                    dayLabel.setVisible(true);
                    dayLabel.setManaged(true);
                } else {
                    dayLabel.setText("");
                    dayLabel.setVisible(false);
                    dayLabel.setManaged(false);
                }
                setGraphic(content);
            }
        });
    }
    @FXML public void send() {
        if (message == null || message.getText().isBlank() || partner == null || partner.isBlank()) { alert("Choose a contact and type a message."); return; }
        Message sent = new Message(user, partner, message.getText().trim(), LocalDateTime.now()); PeerUpData.messages.add(sent); PeerUpData.history.add("Message sent to " + partner); PeerUpData.notices.offer(new Notice(LocalDateTime.now(), "New message from " + user));
        MainController.pushUndo(() -> PeerUpData.messages.remove(sent)); PeerUpData.save(); message.clear(); showChat();
    }
    @FXML public void saveProfile() {
        if (name == null || name.getText().isBlank()) { alert("Enter your name."); return; }
        Tutor old = findTutorForUser(); if (old == null && !role.equals("Peer Tutor")) { alert("Only tutor accounts have a tutor profile."); return; }
        if (old != null) PeerUpData.tutors.remove(old);
        Tutor baseUpdated = new Tutor(name.getText().trim(), tutorYear == null || tutorYear.getText().isBlank() ? (old == null ? "3rd Year" : old.year()) : tutorYear.getText().trim(), tutorProgram == null || tutorProgram.getText().isBlank() ? (old == null ? "BSIT" : old.program()) : tutorProgram.getText().trim(), subjects == null ? "" : subjects.getText().trim(), availability == null ? "Not set" : availability.getText().trim(), old == null ? 0 : old.rating(), old == null ? 0 : old.ratingCount());
        final Tutor updated = old == null ? baseUpdated : new Tutor(old.name(), baseUpdated.year(), baseUpdated.program(), baseUpdated.subjects(), baseUpdated.availability(), baseUpdated.rating(), baseUpdated.ratingCount());
        PeerUpData.tutors.add(updated); PeerUpData.history.add("Tutor profile updated • " + updated.name()); MainController.pushUndo(() -> { PeerUpData.tutors.remove(updated); if (old != null) PeerUpData.tutors.add(old); }); PeerUpData.save(); alert("Profile saved.");
    }
    private List<Tutor> rateableTutors() {
        if (!role.equals("Student / Tutee")) return List.of();
        Set<String> completedTutorNames = PeerUpData.sessions.stream()
                .filter(s -> s.student().equalsIgnoreCase(user) && s.state().equals("Completed"))
                .map(Session::tutor).collect(Collectors.toCollection(() -> new TreeSet<>(String.CASE_INSENSITIVE_ORDER)));
        return PeerUpData.tutors.stream().filter(t -> completedTutorNames.contains(t.name())).toList();
    }

    @FXML public void submitRating() {
        if (!role.equals("Student / Tutee")) { alert("Only a student / tutee account can submit tutor ratings."); return; }
        Tutor t = ratingTutor == null ? null : ratingTutor.getValue(); Integer score = stars == null ? null : stars.getValue();
        if (t == null || score == null || ratingFeedback == null || ratingFeedback.getText().isBlank()) { alert("Select a tutor, choose a star rating, and write feedback."); return; }
        boolean completed = PeerUpData.sessions.stream().anyMatch(s -> s.student().equalsIgnoreCase(user) && s.tutor().equalsIgnoreCase(t.name()) && s.state().equals("Completed"));
        if (!completed) { alert("You can rate a tutor after a completed session."); return; }
        PeerUpData.tutors.remove(t); double average = ((t.rating() * t.ratingCount()) + score) / (t.ratingCount() + 1.0);
        Tutor updated = new Tutor(t.name(), t.year(), t.program(), t.subjects(), t.availability(), average, t.ratingCount() + 1); PeerUpData.tutors.add(updated);
        String feedback = "Feedback • " + t.name() + " • " + "★".repeat(score) + " • " + ratingFeedback.getText().trim();
        PeerUpData.history.add(feedback);
        MainController.pushUndo(() -> { PeerUpData.tutors.remove(updated); PeerUpData.tutors.add(t); PeerUpData.history.remove(feedback); });
        PeerUpData.save(); ratingFeedback.clear(); refresh(); alert("Rating and feedback saved. Thank you!");
    }
    @FXML public void sessions() { MainController.show("sessions"); }
    @FXML public void messages() { MainController.show("messages"); }
    @FXML public void goNotifications() { MainController.show("notifications"); }
    @FXML public void goSessionDetails() { openSessionDetails(); }
    @FXML public void goRequests() { MainController.show("requests"); }
    @FXML public void goProfile() { MainController.show("profile"); }
    @FXML public void goRatings() { MainController.show("ratings"); }
    private void alert(String text) { new Alert(Alert.AlertType.INFORMATION, text, ButtonType.OK).showAndWait(); }
}









