package com.peerup.controller;

import javafx.fxml.FXML;

/** FXML controller for the ratings screen. Shared actions and data binding live in ScreenController. */
public final class RatingsController extends ScreenController {
    /** Explicit FXML event entry point; shared validation and rating updates are in the base class. */
    @Override
    @FXML
    public void submitRating() {
        super.submitRating();
    }
}
