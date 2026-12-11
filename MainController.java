package com.peerup.controller;

import com.peerup.data.PeerUpData;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;

/** Hosts the individual FXML screens and owns Back/Undo actions. */
public class MainController {
    private static MainController instance;
    private static final Deque<String> backStack = new ArrayDeque<>();
    private static final Deque<Runnable> undoStack = new ArrayDeque<>();
    private static String current = "";
    private static boolean authenticated;
    @FXML private StackPane screenHost;
    @FXML private HBox topNavigation, bottomNavigation;

    @FXML private void initialize() { instance = this; current = ""; authenticated = false; show("splash"); }

    public static void show(String screen) {
        if (instance == null || screen == null || screen.isBlank()) return;
        if (!authenticated && !screen.equals("splash") && !screen.equals("login")) screen = "login";
        if (authenticated && (screen.equals("splash") || screen.equals("login"))) screen = "dashboard";
        if (!current.isEmpty() && !current.equals(screen)) backStack.push(current);
        current = screen;
        instance.updateNavigationVisibility();
        PeerUpData.history.add("Navigation: " + screen);
        PeerUpData.save();
        instance.load(screen);
    }
    public static void setAuthenticated(boolean value) {
        authenticated = value;
        backStack.clear();
        undoStack.clear();
        if (value) current = "";
        if (instance != null) instance.updateNavigationVisibility();
    }
    public static void logout() {
        authenticated = false;
        backStack.clear(); undoStack.clear(); current = "";
        if (instance != null) show("login");
    }
    public static void pushUndo(Runnable action) { if (action != null) undoStack.push(action); }

    private void updateNavigationVisibility() {
        boolean visible = authenticated && !current.isBlank() && !current.equals("login") && !current.equals("splash");
        if (topNavigation != null) { topNavigation.setVisible(visible); topNavigation.setManaged(visible); }
        if (bottomNavigation != null) { bottomNavigation.setVisible(visible); bottomNavigation.setManaged(visible); }
    }

    @FXML private void back() {
        if (!backStack.isEmpty()) { current = backStack.pop(); PeerUpData.history.add("Navigation back: " + current); PeerUpData.save(); load(current); }
    }
    @FXML private void undo() {
        if (!undoStack.isEmpty()) { undoStack.pop().run(); PeerUpData.history.add("Undo action"); PeerUpData.save(); load(current); }
    }
    private void load(String screen) {
        try {
            Parent node = FXMLLoader.load(getClass().getResource("/com/peerup/view/" + screen + ".fxml"));
            screenHost.getChildren().setAll(node);
        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
        }
    }
    @FXML private void home() { show("dashboard"); }
    @FXML private void tutors() { show("tutors"); }
    @FXML private void sessions() { show("sessions"); }
    @FXML private void messages() { show("messages"); }
    @FXML private void more() { show("more"); }
    @FXML private void refresh() { load(current.isBlank() ? "splash" : current); }
}


