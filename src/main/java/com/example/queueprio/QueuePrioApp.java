package com.example.queueprio;

import com.example.queueprio.datastructures.*;
import com.example.queueprio.model.*;
import javafx.application.Application;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class QueuePrioApp extends Application {

    private static final MasterDatabase db = new MasterDatabase();
    private static final CircularQueue intakeBuffer = new CircularQueue(50);
    private static final StatusUndoStack undoStack = new StatusUndoStack();
    private static final PriorityOrderedQueue priorityQueue = new PriorityOrderedQueue();
    private static final BinaryMaxHeap maxHeap = new BinaryMaxHeap(100);

    private BorderPane rootLayout;

    private String signedInRole = null; // null = signed out, e.g. "Barangay Captain"
    private VBox sidebarSessionBox;
    private Label lblSignedInRole;

    public static void main(String[] args) {
        preloadSampleData();
        launch(args);
    }

    private static void preloadSampleData() {
        Complaint c1 = new Complaint("BC-0231", "Pedro Alcala", "09171234567", "Drainage", "—", "Purok 3 corner", "The canal does not drain and the street floods when it rains.", "Phone call", "Unassigned", "None", LocalDateTime.now().minusHours(10));
        c1.reportCount = 4;
        c1.statusHistory.add("Recorded as Unassigned (Walk-in)");
        c1.statusHistory.add("Unassigned -> Unassigned (Additional report received)");
        db.insert(c1);
        priorityQueue.insert(c1);
        maxHeap.insert(c1);

        Complaint c2 = new Complaint("BC-0232", "Maria Santos", "09189876543", "Road", "—", "Main road near the chapel", "Large potholes causing accidents.", "Walk-in", "In Progress", "None", LocalDateTime.now().minusHours(30));
        c2.reportCount = 3;
        db.insert(c2);
        priorityQueue.insert(c2);
        maxHeap.insert(c2);

        Complaint c3 = new Complaint("BC-0233", "Juan Dela Cruz", "09223334455", "Community Dispute", "Neighbor conflict", "Purok 5 Block 2", "Loud music and boundary encroachment.", "Walk-in", "Unassigned", "None", LocalDateTime.now().minusHours(20));
        c3.reportCount = 1;
        db.insert(c3);
        priorityQueue.insert(c3);
        maxHeap.insert(c3);

        Complaint c4 = new Complaint("BC-0234", "Elena Cruz", "09170001122", "Other", "Broken drainage cover", "Purok 8 footpath", "Open manhole cover near footpath.", "Walk-in", "Unassigned", "None", LocalDateTime.now().minusHours(200));
        db.insert(c4);
        priorityQueue.insert(c4);
        maxHeap.insert(c4);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("QueuePrio - Barangay Complaint System");

        rootLayout = new BorderPane();
        rootLayout.setLeft(createSidebar());
        rootLayout.setCenter(createComplaintSubmissionView());

        Scene scene = new Scene(rootLayout, 1280, 768);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(15);
        sidebar.setStyle("-fx-background-color: #1b2a4a; -fx-padding: 20px;");
        sidebar.setPrefWidth(240);

        Label brandTitle = new Label("QueuePrio");
        brandTitle.setStyle("-fx-text-fill: white; -fx-font-size: 22px; -fx-font-weight: bold;");
        Label brandSub = new Label("Barangay Complaint System");
        brandSub.setStyle("-fx-text-fill: #8ca0c2; -fx-font-size: 11px;");

        Label residentHeader = new Label("FOR RESIDENTS");
        residentHeader.setStyle("-fx-text-fill: #6c82a8; -fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 10px 0 0 0;");

        Button btnSubmitForm = createNavButton("Complaint Submission Form", true);
        Button btnPortal = createNavButton("Barangay Complaint Portal", false);

        Label staffHeader = new Label("FOR BARANGAY STAFF");
        staffHeader.setStyle("-fx-text-fill: #6c82a8; -fx-font-size: 10px; -fx-font-weight: bold; -fx-padding: 10px 0 0 0;");

        Button btnAdminDash = createNavButton("Admin Priority Dashboard", false);
        Button btnStaffEntry = createNavButton("Staff Entry Mode", false);

        btnSubmitForm.setOnAction(e -> {
            setActiveNav(sidebar, btnSubmitForm);
            rootLayout.setCenter(createComplaintSubmissionView());
        });
        btnPortal.setOnAction(e -> {
            setActiveNav(sidebar, btnPortal);
            rootLayout.setCenter(createComplaintPortalView());
        });

        btnAdminDash.setOnAction(e -> {
            setActiveNav(sidebar, btnAdminDash);
            openStaffProtectedView(() -> createAdminDashboardView());
        });
        btnStaffEntry.setOnAction(e -> {
            setActiveNav(sidebar, btnStaffEntry);
            openStaffProtectedView(() -> createStaffEntryView());
        });

        lblSignedInRole = new Label("Signed in: Barangay Captain");
        lblSignedInRole.setStyle("-fx-text-fill: #8ca0c2; -fx-font-size: 11px; -fx-padding: 12px 0 0 0;");

        Button btnSignOut = createNavButton("Sign Out", false);
        btnSignOut.setOnAction(e -> {
            signedInRole = null;
            updateSidebarSession();
            setActiveNav(sidebar, btnSubmitForm);
            rootLayout.setCenter(createComplaintSubmissionView());
        });

        sidebarSessionBox = new VBox(8, lblSignedInRole, btnSignOut);
        sidebarSessionBox.setVisible(false);
        sidebarSessionBox.setManaged(false);

        sidebar.getChildren().addAll(
                brandTitle, brandSub,
                residentHeader, btnSubmitForm, btnPortal,
                staffHeader, btnAdminDash, btnStaffEntry,
                sidebarSessionBox
        );
        return sidebar;
    }

    private void updateSidebarSession() {
        boolean loggedIn = (signedInRole != null);
        sidebarSessionBox.setVisible(loggedIn);
        sidebarSessionBox.setManaged(loggedIn);
        if (loggedIn) {
            lblSignedInRole.setText("Signed in: " + signedInRole);
        }
    }

    private void openStaffProtectedView(java.util.function.Supplier<javafx.scene.Node> targetViewSupplier) {
        if (signedInRole != null) {
            rootLayout.setCenter(targetViewSupplier.get());
        } else {
            rootLayout.setCenter(createStaffSignInView(targetViewSupplier));
        }
    }

    private Button createNavButton(String text, boolean active) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setAlignment(Pos.BASELINE_LEFT);
        styleNavButton(btn, active);
        return btn;
    }

    private void styleNavButton(Button btn, boolean active) {
        if (active) {
            btn.setStyle("-fx-background-color: #2c4372; -fx-text-fill: white; -fx-font-size: 13px; -fx-padding: 10px 12px; -fx-background-radius: 6px;");
        } else {
            btn.setStyle("-fx-background-color: transparent; -fx-text-fill: #b0c4de; -fx-font-size: 13px; -fx-padding: 10px 12px; -fx-background-radius: 6px;");
        }
    }

    private void setActiveNav(VBox sidebar, Button activeBtn) {
        for (javafx.scene.Node node : sidebar.getChildren()) {
            if (node instanceof Button) {
                styleNavButton((Button) node, node == activeBtn);
            }
        }
    }

    private StackPane createStaffSignInView(java.util.function.Supplier<javafx.scene.Node> onSuccessTarget) {
        StackPane wrapper = new StackPane();
        wrapper.setStyle("-fx-background-color: #f4f6f9;");
        wrapper.setPadding(new Insets(24));

        VBox card = new VBox(12);
        card.setMaxWidth(360);
        card.setMaxHeight(Region.USE_PREF_SIZE);
        card.setPadding(new Insets(26));
        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-border-color: #e2e8f0;" +
                        "-fx-border-radius: 8px;"
        );

        Label title = new Label("Barangay Staff Sign In");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label subtitle = new Label("Only barangay staff may open the priority dashboard or encode a report. The two resident screens need no sign-in.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        Label lblUser = new Label("Username");
        lblUser.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        TextField tfUser = new TextField();
        tfUser.setPromptText("Enter username");

        Label lblPass = new Label("Password");
        lblPass.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        PasswordField pfPass = new PasswordField();
        pfPass.setPromptText("Enter password");

        Label lblError = new Label();
        lblError.setWrapText(true);
        lblError.setVisible(false);
        lblError.setManaged(false);
        lblError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 11.5px; -fx-font-weight: bold;");

        Button btnSignIn = new Button("Sign In");
        btnSignIn.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 7px 18px; -fx-background-radius: 6px;");

        Runnable attemptLogin = () -> {
            String user = tfUser.getText().trim();
            String pass = pfPass.getText();

            if (("captain".equalsIgnoreCase(user) && "admin123".equals(pass)) ||
                    ("admin".equalsIgnoreCase(user) && "admin123".equals(pass))) {
                signedInRole = "Barangay Captain";
                updateSidebarSession();
                rootLayout.setCenter(onSuccessTarget.get());
            } else if ("staff".equalsIgnoreCase(user) && "staff123".equals(pass)) {
                signedInRole = "Barangay Secretary";
                updateSidebarSession();
                rootLayout.setCenter(onSuccessTarget.get());
            } else {
                lblError.setText("Invalid staff username or password.");
                lblError.setVisible(true);
                lblError.setManaged(true);
            }
        };

        btnSignIn.setOnAction(e -> attemptLogin.run());
        pfPass.setOnAction(e -> attemptLogin.run());

        VBox userBox = new VBox(5, lblUser, tfUser);
        VBox passBox = new VBox(5, lblPass, pfPass);

        card.getChildren().addAll(title, subtitle, userBox, passBox, lblError, btnSignIn);
        wrapper.getChildren().add(card);
        return wrapper;
    }

    private ScrollPane createComplaintSubmissionView() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f4f6f9;");

        Label title = new Label("Complaint Submission Form");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1b2a4a;");
        Label subtitle = new Label("Fill in the details of your concern. You will receive a tracking code.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox headerBox = new VBox(3, title, subtitle);

        Label lblCardTitle = new Label("Complaint details");
        lblCardTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");


        TextField tfFirstName = new TextField();
        tfFirstName.setPromptText("First name");
        VBox firstBox = createFormField("First name", tfFirstName);
        HBox.setHgrow(firstBox, Priority.ALWAYS);

        TextField tfLastName = new TextField();
        tfLastName.setPromptText("Last name");
        VBox lastBox = createFormField("Last name", tfLastName);
        HBox.setHgrow(lastBox, Priority.ALWAYS);

        ComboBox<String> cbSuffix = new ComboBox<>(FXCollections.observableArrayList(
                "None", "Jr.", "Sr.", "I", "II", "III", "IV", "V"
        ));
        cbSuffix.setValue("None");
        cbSuffix.setPrefWidth(88);
        VBox suffixBox = createFormField("Suffix", cbSuffix);

        TextField tfContact = new TextField();
        tfContact.setPromptText("09XXXXXXXXX");
        VBox contactBox = createFormField("Contact number (7 to 13 digits)", tfContact);
        HBox.setHgrow(contactBox, Priority.ALWAYS);

        HBox row1 = new HBox(12, firstBox, lastBox, suffixBox, contactBox);


        ComboBox<String> cbCategory = new ComboBox<>(FXCollections.observableArrayList(
                "Drainage", "Road", "Dumping", "Streetlight", "Community Dispute", "Other"
        ));
        cbCategory.setValue("Drainage");
        cbCategory.setMaxWidth(Double.MAX_VALUE);
        VBox categoryBox = createFormField("Category", cbCategory);
        HBox.setHgrow(categoryBox, Priority.ALWAYS);
        categoryBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(
                "Not applicable", "Neighbor conflict", "Family conflict", "Noise complaint", "Boundary or property dispute"
        ));
        cbType.setValue("Not applicable");
        cbType.setDisable(true);
        cbType.setMaxWidth(Double.MAX_VALUE);
        VBox typeBox = createFormField("Complaint type", cbType);
        HBox.setHgrow(typeBox, Priority.ALWAYS);
        typeBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        cbCategory.setOnAction(e -> {
            if ("Community Dispute".equals(cbCategory.getValue())) {
                cbType.setDisable(false);
                cbType.setValue("Neighbor conflict");
            } else {
                cbType.setDisable(true);
                cbType.setValue("Not applicable");
            }
        });

        HBox row2 = new HBox(12, categoryBox, typeBox);

        TextField tfLocation = new TextField();
        tfLocation.setPromptText("Location or landmark");
        VBox row3 = createFormField("Location or landmark", tfLocation);

        TextArea taDesc = new TextArea();
        taDesc.setPromptText("Describe the concern...");
        taDesc.setPrefRowCount(4);
        taDesc.setWrapText(true);
        VBox row4 = createFormField("Description of the concern", taDesc);

        Button btnSubmit = new Button("Submit Complaint");
        btnSubmit.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9px 18px; -fx-background-radius: 6px;");

        Button btnClear = createSecondaryBtn("Clear Form");
        HBox buttonRow = new HBox(10, btnSubmit, btnClear);

        Label lblFeedback = new Label();
        lblFeedback.setWrapText(true);
        lblFeedback.setMaxWidth(Double.MAX_VALUE);
        lblFeedback.setVisible(false);
        lblFeedback.setManaged(false);

        VBox leftCard = new VBox(14, lblCardTitle, row1, row2, row3, row4, buttonRow, lblFeedback);
        leftCard.setPadding(new Insets(20));
        HBox.setHgrow(leftCard, Priority.ALWAYS);
        leftCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblTrackHeader = new Label("Your tracking code");
        lblTrackHeader.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label lblTrackingDisplay = new Label("BC-XXXX");
        lblTrackingDisplay.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #2563eb;");

        Label lblNote1 = new Label("Write this code down. You will need it to check the status of your complaint at the Barangay Complaint Portal.");
        lblNote1.setWrapText(true);
        lblNote1.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        Label lblNote2 = new Label("If a similar open report already exists at the same location within the last 7 days, your report keeps its own tracking code and is held for barangay staff duplicate review before any link is confirmed.");
        lblNote2.setWrapText(true);
        lblNote2.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        VBox rightCard = new VBox(12, lblTrackHeader, lblTrackingDisplay, lblNote1, lblNote2);
        rightCard.setPadding(new Insets(20));
        rightCard.setPrefWidth(310);
        rightCard.setMinWidth(310);
        rightCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        btnSubmit.setOnAction(e -> {
            String first = tfFirstName.getText().trim();
            String last = tfLastName.getText().trim();
            String suffix = cbSuffix.getValue();
            String contact = tfContact.getText().trim();
            String loc = tfLocation.getText().trim();
            String desc = taDesc.getText().trim();
            LocalDateTime filedAt = LocalDateTime.now();

            lblFeedback.setVisible(true);
            lblFeedback.setManaged(true);

            String validationError = validateComplaintInputs(first, last, contact, loc, desc, filedAt);
            if (validationError != null) {
                lblFeedback.setText(validationError);
                lblFeedback.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
                return;
            }

            String generatedCode = db.generateUniqueTrackingCode();

            Complaint draft = new Complaint(
                    generatedCode, first, last, suffix, contact,
                    cbCategory.getValue(), cbType.getValue(), loc,
                    desc, "Web Portal", "Unassigned", "None",
                    filedAt
            );

            Complaint saved = db.insert(draft);
            Complaint[] actionable = db.actionableQueueList();
            priorityQueue.rebuild(actionable);
            maxHeap.rebuild(actionable);

            lblTrackingDisplay.setText(saved.trackingCode);
            if (saved.candidateParentCode != null) {
                lblFeedback.setText("Submitted. Your tracking code is " + saved.trackingCode +
                        " (flagged for staff duplicate review against " + saved.candidateParentCode + ").");
            } else {
                lblFeedback.setText("Submitted. Your tracking code is " + saved.trackingCode + ".");
            }
            lblFeedback.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
        });

        btnClear.setOnAction(e -> {
            tfFirstName.clear();
            tfLastName.clear();
            cbSuffix.setValue("None");
            tfContact.clear();
            tfLocation.clear();
            taDesc.clear();
            lblFeedback.setVisible(false);
            lblFeedback.setManaged(false);
        });

        HBox mainContent = new HBox(18, leftCard, rightCard);
        VBox.setVgrow(mainContent, Priority.ALWAYS);
        root.getChildren().addAll(headerBox, mainContent);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        return scroll;
    }

    private VBox createFormField(String labelText, javafx.scene.Node control) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");
        return new VBox(5, lbl, control);
    }

    private String validateComplaintInputs(String firstName, String lastName, String contactNumber,
                                           String location, String description, LocalDateTime filedAt) {
        if (firstName == null || firstName.trim().isEmpty() || lastName == null || lastName.trim().isEmpty()) {
            return "Please enter both First name and Last name.";
        }
        if (location == null || location.trim().isEmpty()) {
            return "Please enter a location or landmark.";
        }
        if (description == null || description.trim().isEmpty()) {
            return "Please enter a description of the concern.";
        }
        if (contactNumber != null && !contactNumber.trim().isEmpty() && !contactNumber.trim().matches("\\d{7,13}")) {
            return "Contact number must be 7 to 13 digits (or left blank).";
        }
        if (filedAt != null && filedAt.isAfter(LocalDateTime.now().plusMinutes(1))) {
            return "Date received cannot be in the future.";
        }
        return null;
    }

    private ScrollPane createComplaintPortalView() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f4f6f9;");

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");


        Label title = new Label("Barangay Complaint Portal");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1b2a4a;");
        Label subtitle = new Label("Enter the tracking code you received to check the status of your complaint.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox headerBox = new VBox(3, title, subtitle);


        Label lblPrompt = new Label("Tracking code, for example BC-0231");
        lblPrompt.setStyle("-fx-font-size: 11.5px; -fx-font-weight: bold; -fx-text-fill: #334155;");

        TextField tfSearchCode = new TextField();
        tfSearchCode.setPromptText("BC-XXXX");
        tfSearchCode.setPrefWidth(220);

        Button btnSearch = new Button("Search");
        btnSearch.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 18px; -fx-background-radius: 6px;");

        Button btnNewComplaint = createSecondaryBtn("File a New Complaint");
        btnNewComplaint.setOnAction(e -> {

            if (rootLayout.getLeft() instanceof VBox sidebar && sidebar.getChildren().size() > 3
                    && sidebar.getChildren().get(3) instanceof Button btnForm) {
                setActiveNav(sidebar, btnForm);
            }
            rootLayout.setCenter(createComplaintSubmissionView());
        });

        HBox searchRow = new HBox(10, tfSearchCode, btnSearch, btnNewComplaint);
        searchRow.setAlignment(Pos.CENTER_LEFT);

        Label lblBanner = new Label();
        lblBanner.setMaxWidth(Double.MAX_VALUE);
        lblBanner.setVisible(false);
        lblBanner.setManaged(false);

        VBox searchCard = new VBox(10, lblPrompt, searchRow, lblBanner);
        searchCard.setPadding(new Insets(18));
        searchCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        VBox resultCard = new VBox(16);
        resultCard.setPadding(new Insets(20));
        resultCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        resultCard.setVisible(false);
        resultCard.setManaged(false);
        VBox.setVgrow(resultCard, Priority.ALWAYS);


        java.util.function.Consumer<Complaint> renderComplaint = (Complaint c) -> {
            resultCard.getChildren().clear();
            resultCard.setVisible(true);
            resultCard.setManaged(true);


            Label lblCode = new Label(c.trackingCode);
            lblCode.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #2563eb;");

            Label pillStatus = new Label(c.status);
            String statusBg = switch (c.status) {
                case "Resolved" -> "#16a34a";
                case "In Progress" -> "#2563eb";
                case "Referred" -> "#7c3aed";
                default -> "#64748b";
            };
            pillStatus.setStyle("-fx-background-color: " + statusBg + "; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4px 14px; -fx-background-radius: 14px;");

            String prio = c.getClassification();
            Label pillPriority = new Label(prio);
            String prioBg = switch (prio) {
                case "CRITICAL" -> "#dc2626";
                case "HIGH" -> "#ea580c";
                case "MEDIUM" -> "#16a34a";
                default -> "#64748b";
            };
            pillPriority.setStyle("-fx-background-color: " + prioBg + "; -fx-text-fill: white; -fx-font-size: 11px; -fx-font-weight: bold; -fx-padding: 4px 16px; -fx-background-radius: 14px;");

            HBox topBadges = new HBox(10, lblCode, pillStatus, pillPriority);
            topBadges.setAlignment(Pos.CENTER_LEFT);


            GridPane metaGrid = new GridPane();
            metaGrid.setHgap(36);
            metaGrid.setVgap(12);

            String typeText = (c.complaintType == null || "Not applicable".equals(c.complaintType)) ? "—" : c.complaintType;
            String refText = (c.referral == null || "No referral needed".equals(c.referral)) ? "None" : c.referral;
            String repeatText = (c.reportCount > 1) ? "Yes (" + c.reportCount + " reports)" : "Not a repeat";

            metaGrid.add(createMetaItem("Category", c.category), 0, 0);
            metaGrid.add(createMetaItem("Complaint type", typeText), 1, 0);
            metaGrid.add(createMetaItem("Location", c.location), 2, 0);
            metaGrid.add(createMetaItem("Date received", c.dateReceived.format(dtf)), 3, 0);
            metaGrid.add(createMetaItem("Similar reports", String.valueOf(c.reportCount)), 4, 0);

            metaGrid.add(createMetaItem("Waiting time", c.getRawWaitingHours() + " hours"), 0, 1);
            metaGrid.add(createMetaItem("Priority score", c.calculatePriorityScore() + " points"), 1, 1);
            metaGrid.add(createMetaItem("Referral", refText), 2, 1);
            metaGrid.add(createMetaItem("Repeat report", repeatText), 3, 1);


            Label lblDescCap = new Label("Description");
            lblDescCap.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
            Label lblDescVal = new Label(c.description == null || c.description.isEmpty() ? "No description provided." : c.description);
            lblDescVal.setWrapText(true);
            lblDescVal.setStyle("-fx-font-size: 12.5px; -fx-text-fill: #1e293b;");
            VBox descBox = new VBox(3, lblDescCap, lblDescVal);


            Label lblHistTitle = new Label("Status history");
            lblHistTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

            TableView<DoublyLinkedList.HistoryNode> historyTable = new TableView<>();
            historyTable.setPrefHeight(220);
            historyTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

            TableColumn<DoublyLinkedList.HistoryNode, String> colTime = new TableColumn<>("Date and time");
            colTime.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().timestamp));
            colTime.setMaxWidth(180);
            colTime.setMinWidth(150);

            TableColumn<DoublyLinkedList.HistoryNode, String> colChange = new TableColumn<>("Change");
            colChange.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().change));
            colChange.setMaxWidth(240);
            colChange.setMinWidth(180);

            TableColumn<DoublyLinkedList.HistoryNode, String> colNote = new TableColumn<>("Note");
            colNote.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().note));

            historyTable.getColumns().addAll(colTime, colChange, colNote);

            ObservableList<DoublyLinkedList.HistoryNode> nodes = FXCollections.observableArrayList();
            DoublyLinkedList.HistoryNode curr = c.statusHistory.head;
            while (curr != null) {
                nodes.add(curr);
                curr = curr.next;
            }
            historyTable.setItems(nodes);

            lblBanner.setVisible(true);
            lblBanner.setManaged(true);
            lblBanner.setText("Found " + c.trackingCode + ". " + nodes.size() + (nodes.size() == 1 ? " entry" : " entries") + " in its history.");
            lblBanner.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");

            resultCard.getChildren().addAll(topBadges, metaGrid, descBox, lblHistTitle, historyTable);
        };

        Runnable performSearch = () -> {
            String code = tfSearchCode.getText().trim();
            if (code.isEmpty()) {
                lblBanner.setVisible(true);
                lblBanner.setManaged(true);
                lblBanner.setText("Please enter a tracking code.");
                lblBanner.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
                resultCard.setVisible(false);
                resultCard.setManaged(false);
                return;
            }
            Complaint found = db.searchByCode(code);
            if (found == null) {
                lblBanner.setVisible(true);
                lblBanner.setManaged(true);
                lblBanner.setText("Complaint \"" + code + "\" was not found.");
                lblBanner.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
                resultCard.setVisible(false);
                resultCard.setManaged(false);
            } else {
                renderComplaint.accept(found);
            }
        };

        btnSearch.setOnAction(e -> performSearch.run());
        tfSearchCode.setOnAction(e -> performSearch.run()); // Allows pressing Enter in the text box

        root.getChildren().addAll(headerBox, searchCard, resultCard);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        return scroll;
    }

    private VBox createMetaItem(String caption, String value) {
        Label lblCap = new Label(caption);
        lblCap.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");
        Label lblVal = new Label(value);
        lblVal.setStyle("-fx-font-size: 13px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        return new VBox(2, lblCap, lblVal);
    }

    private ScrollPane createAdminDashboardView() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f4f6f9;");


        priorityQueue.rebuild(db.masterList());


        Label title = new Label("Admin Priority Dashboard");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1b2a4a;");
        Label subtitle = new Label("Overdue complaints first, oldest first; then by priority score.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox titleBox = new VBox(3, title, subtitle);

        Button btnSummaryReport = createSecondaryBtn("Summary Report");
        Button btnDataFile = createSecondaryBtn("Data File");
        Button btnRepeatReviews = createSecondaryBtn("Repeat Reviews");

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);
        HBox headerRow = new HBox(10, titleBox, headerSpacer, btnSummaryReport, btnDataFile, btnRepeatReviews);
        headerRow.setAlignment(Pos.CENTER_LEFT);


        Label lblTotalVal = new Label("0");
        Label lblOpenVal = new Label("0");
        Label lblCriticalVal = new Label("0");
        Label lblReferralVal = new Label("0");

        HBox kpiRow = new HBox(14,
                createKpiCard(lblTotalVal, "Total complaints", "#2563eb"),
                createKpiCard(lblOpenVal, "Open", "#f97316"),
                createKpiCard(lblCriticalVal, "Critical", "#ef4444"),
                createKpiCard(lblReferralVal, "Flagged for referral", "#8b5cf6")
        );


        TextField tfSearch = new TextField();
        tfSearch.setPromptText("Search code...");
        tfSearch.setPrefWidth(150);

        ComboBox<String> cbFilterCat = new ComboBox<>(FXCollections.observableArrayList(
                "All categories", "Drainage", "Road", "Dumping", "Streetlight", "Community Dispute", "Other"));
        cbFilterCat.setValue("All categories");

        ComboBox<String> cbFilterType = new ComboBox<>(FXCollections.observableArrayList(
                "All complaint types", "Not applicable", "Neighbor conflict", "Family conflict", "Noise complaint", "Boundary or property dispute"));
        cbFilterType.setValue("All complaint types");
        cbFilterType.setPrefWidth(150);

        ComboBox<String> cbFilterPrio = new ComboBox<>(FXCollections.observableArrayList(
                "All priorities", "CRITICAL", "HIGH", "MEDIUM", "LOW"));
        cbFilterPrio.setValue("All priorities");

        ComboBox<String> cbFilterStatus = new ComboBox<>(FXCollections.observableArrayList(
                "All statuses", "Unassigned", "In Progress", "Resolved", "Referred"));
        cbFilterStatus.setValue("All statuses");

        Button btnClearFilters = createSecondaryBtn("Clear Filters");

        HBox filterBar = new HBox(12,
                createFilterField("Search tracking code", tfSearch),
                createFilterField("Category", cbFilterCat),
                createFilterField("Complaint type", cbFilterType),
                createFilterField("Priority", cbFilterPrio),
                createFilterField("Status", cbFilterStatus),
                new VBox(18, new Label(""), btnClearFilters)
        );
        filterBar.setAlignment(Pos.BOTTOM_LEFT);
        filterBar.setPadding(new Insets(14));
        filterBar.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblQueueTitle = new Label("Ranked Queue");
        lblQueueTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lblShowingCount = new Label("0 of 0 shown");
        lblShowingCount.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        Region tableHeaderSpacer = new Region();
        HBox.setHgrow(tableHeaderSpacer, Priority.ALWAYS);
        HBox tableHeader = new HBox(lblQueueTitle, tableHeaderSpacer, lblShowingCount);
        tableHeader.setAlignment(Pos.CENTER_LEFT);

        TableView<Complaint> table = new TableView<>();
        table.setPrefHeight(230);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        TableColumn<Complaint, String> colCode = new TableColumn<>("Code");
        colCode.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().trackingCode));

        TableColumn<Complaint, String> colCat = new TableColumn<>("Category");
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().category));

        TableColumn<Complaint, String> colType = new TableColumn<>("Type");
        colType.setCellValueFactory(d -> new SimpleStringProperty(
                "Not applicable".equals(d.getValue().complaintType) ? "—" : d.getValue().complaintType));

        TableColumn<Complaint, String> colLoc = new TableColumn<>("Location");
        colLoc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().location));

        TableColumn<Complaint, String> colReports = new TableColumn<>("Reports");
        colReports.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().reportCount)));
        colReports.setStyle("-fx-alignment: CENTER;");

        TableColumn<Complaint, String> colWaiting = new TableColumn<>("Waiting");
        colWaiting.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getWaitingDisplay()));
        colWaiting.setStyle("-fx-alignment: CENTER;");

        TableColumn<Complaint, String> colScore = new TableColumn<>("Score");
        colScore.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().calculatePriorityScore())));
        colScore.setStyle("-fx-alignment: CENTER;");

        TableColumn<Complaint, String> colPrio = new TableColumn<>("Priority");
        colPrio.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().getClassification()));
        colPrio.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    String color = switch (item) {
                        case "CRITICAL" -> "#dc2626";
                        case "HIGH" -> "#ea580c";
                        case "MEDIUM" -> "#16a34a";
                        default -> "#64748b";
                    };
                    setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold; -fx-alignment: CENTER;");
                }
            }
        });

        TableColumn<Complaint, String> colStatus = new TableColumn<>("Status");
        colStatus.setCellValueFactory(d -> {
            Complaint c = d.getValue();
            String label = c.isConfirmedRepeat()
                    ? c.status + " (Repeat of " + c.confirmedParentCode + ")"
                    : c.status;
            return new SimpleStringProperty(label);
        });

        TableColumn<Complaint, String> colRef = new TableColumn<>("Referral");
        colRef.setCellValueFactory(d -> new SimpleStringProperty(
                (d.getValue().referral == null || d.getValue().referral.equals("None") || d.getValue().referral.equals("No referral needed"))
                        ? "—" : d.getValue().referral));

        table.getColumns().addAll(colCode, colCat, colType, colLoc, colReports, colWaiting, colScore, colPrio, colStatus, colRef);

        VBox tableCard = new VBox(10, tableHeader, table);
        tableCard.setPadding(new Insets(16));
        tableCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblActionsTitle = new Label("Actions on the selected complaint");
        lblActionsTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        ComboBox<String> cbNewStatus = new ComboBox<>(FXCollections.observableArrayList("Unassigned", "In Progress", "Resolved", "Referred"));
        cbNewStatus.setValue("Unassigned");
        TextField tfNote = new TextField();
        tfNote.setPromptText("Optional note...");
        HBox.setHgrow(tfNote, Priority.ALWAYS);

        HBox actionInputRow = new HBox(10, new Label("New status"), cbNewStatus, new Label("Note"), tfNote);
        actionInputRow.setAlignment(Pos.CENTER_LEFT);

        Button btnUpdateStatus = new Button("Update Status");
        btnUpdateStatus.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 16px; -fx-background-radius: 6px;");

        Button btnExplainScore = createSecondaryBtn("Explain Score");
        Button btnViewHistory = createSecondaryBtn("View History");
        Button btnSetReferral = createSecondaryBtn("Set Referral");
        Button btnUndo = createSecondaryBtn("Undo Last Change");
        btnUndo.setDisable(undoStack.isEmpty());
        Button btnRefreshScores = createSecondaryBtn("Refresh Scores");

        HBox btnRow1 = new HBox(10, btnUpdateStatus, btnExplainScore, btnViewHistory);
        HBox btnRow2 = new HBox(10, btnSetReferral, btnUndo, btnRefreshScores);

        VBox actionsCard = new VBox(12, lblActionsTitle, actionInputRow, btnRow1, btnRow2);
        actionsCard.setPadding(new Insets(16));
        actionsCard.setPrefWidth(540);
        actionsCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblDetailsTitle = new Label("Details");
        lblDetailsTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        TextArea taDetails = new TextArea("Select a complaint in the table.");
        taDetails.setEditable(false);
        taDetails.setWrapText(true);
        taDetails.setPrefHeight(130);
        taDetails.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 12px; -fx-control-inner-background: #f8fafc;");

        VBox detailsCard = new VBox(10, lblDetailsTitle, taDetails);
        detailsCard.setPadding(new Insets(16));
        HBox.setHgrow(detailsCard, Priority.ALWAYS);
        detailsCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");

        HBox bottomRow = new HBox(16, actionsCard, detailsCard);


        Runnable refreshDashboard = () -> {
            Complaint[] allArray = db.actionableQueueList();
            ComplaintMergeSort.sort(allArray);
            priorityQueue.rebuild(allArray);
            maxHeap.rebuild(allArray);
            java.util.List<Complaint> all = java.util.Arrays.asList(allArray);


            long openCount = all.stream().filter(c -> !"Resolved".equalsIgnoreCase(c.status)).count();
            long critCount = all.stream().filter(c -> "CRITICAL".equals(c.getClassification())).count();
            long refCount = all.stream().filter(c -> c.referral != null && !c.referral.equals("None") && !c.referral.equals("No referral needed")).count();

            lblTotalVal.setText(String.valueOf(all.size()));
            lblOpenVal.setText(String.valueOf(openCount));
            lblCriticalVal.setText(String.valueOf(critCount));
            lblReferralVal.setText(String.valueOf(refCount));


            String query = tfSearch.getText().trim().toLowerCase();
            String cat = cbFilterCat.getValue();
            String type = cbFilterType.getValue();
            String prio = cbFilterPrio.getValue();
            String stat = cbFilterStatus.getValue();

            java.util.List<Complaint> filtered = all.stream().filter(c -> {
                if (!query.isEmpty() && !c.trackingCode.toLowerCase().contains(query)) return false;
                if (!"All categories".equals(cat) && !c.category.equals(cat)) return false;
                if (!"All complaint types".equals(type) && !c.complaintType.equals(type)) return false;
                if (!"All priorities".equals(prio) && !c.getClassification().equals(prio)) return false;
                if (!"All statuses".equals(stat) && !c.status.equals(stat)) return false;
                return true;
            }).toList();

            table.setItems(FXCollections.observableArrayList(filtered));
            table.refresh();
            lblShowingCount.setText(filtered.size() + " of " + all.size() + " shown");
            btnUndo.setDisable(undoStack.isEmpty());
        };


        tfSearch.textProperty().addListener((obs, o, n) -> refreshDashboard.run());
        cbFilterCat.setOnAction(e -> refreshDashboard.run());
        cbFilterType.setOnAction(e -> refreshDashboard.run());
        cbFilterPrio.setOnAction(e -> refreshDashboard.run());
        cbFilterStatus.setOnAction(e -> refreshDashboard.run());

        btnClearFilters.setOnAction(e -> {
            tfSearch.clear();
            cbFilterCat.setValue("All categories");
            cbFilterType.setValue("All complaint types");
            cbFilterPrio.setValue("All priorities");
            cbFilterStatus.setValue("All statuses");
            refreshDashboard.run();
        });


        table.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, sel) -> {
            if (sel != null) {
                cbNewStatus.setValue(sel.status);
                taDetails.setText(
                        "Code: " + sel.trackingCode + " | Priority: " + sel.getClassification() + " (" + sel.calculatePriorityScore() + " pts)\n" +
                                "Complainant: " + sel.complainantName + " (" + sel.contactNumber + ")\n" +
                                "Category: " + sel.category + " | Type: " + sel.complaintType + "\n" +
                                "Location: " + sel.location + " | Channel: " + sel.receivedThrough + "\n" +
                                "Description: " + sel.description
                );
            }
        });

        btnUpdateStatus.setOnAction(e -> {
            Complaint sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                String oldStatus = sel.status;
                String newStatus = cbNewStatus.getValue();
                String note = tfNote.getText().trim();
                sel.status = newStatus;
                sel.statusHistory.add(oldStatus + " -> " + newStatus + (note.isEmpty() ? "" : ": " + note));
                undoStack.push(new StatusUndoRecord(sel, oldStatus, newStatus));
                tfNote.clear();
                refreshDashboard.run();
            }
        });

        btnUndo.setOnAction(e -> {
            StatusUndoRecord last = undoStack.pop();
            if (last != null) {
                last.complaint.status = last.oldStatus;
                last.complaint.statusHistory.add("Reverted to " + last.oldStatus);
                refreshDashboard.run();
            }
        });

        btnExplainScore.setOnAction(e -> {
            Complaint sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                taDetails.setText(
                        "SCORE BREAKDOWN FOR " + sel.trackingCode + ":\n" +
                                "• Category (" + sel.category + "): +" + sel.getCategoryPoints() + " pts\n" +
                                "• Report Count (" + sel.reportCount + " x 8): +" + (sel.reportCount * 8) + " pts\n" +
                                "• Waiting Time (capped at 48h): +" + sel.getWaitingHours() + " pts\n" +
                                "-----------------------------------------\n" +
                                "TOTAL SCORE: " + sel.calculatePriorityScore() + " (" + sel.getClassification() + ")" +
                                (sel.isOverdue() ? "\n* Prioritized at top due to OVERDUE status (>48h)." : "")
                );
            }
        });

        btnViewHistory.setOnAction(e -> {
            Complaint sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                StringBuilder sb = new StringBuilder("STATUS HISTORY (" + sel.trackingCode + "):\n");
                DoublyLinkedList.HistoryNode curr = sel.statusHistory.head;
                int step = 1;
                while (curr != null) {
                    sb.append(step++).append(". ").append(curr.data).append("\n");
                    curr = curr.next;
                }
                taDetails.setText(sb.toString());
            }
        });

        btnSetReferral.setOnAction(e -> {
            Complaint sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                sel.referral = "Outside authority";
                sel.status = "Referred";
                sel.statusHistory.add("Flagged for referral to Outside authority");
                refreshDashboard.run();
            }
        });

        btnRefreshScores.setOnAction(e -> refreshDashboard.run());

        btnSummaryReport.setOnAction(e -> {
            if (signedInRole == null) {
                rootLayout.setCenter(createStaffSignInView(() -> createAdminDashboardView()));
                return;
            }
            showSummaryReportsWindow();
        });

        btnRepeatReviews.setOnAction(e -> {
            openStaffProtectedView(() -> {
                showRepeatReviewsWindow(refreshDashboard);
                return root;
            });
        });
        btnDataFile.setOnAction(e -> {
            if (signedInRole == null) {
                rootLayout.setCenter(createStaffSignInView(() -> createAdminDashboardView()));
                return;
            }
            showDataFileWindow(refreshDashboard);
        });

        refreshDashboard.run();

        root.getChildren().addAll(headerRow, kpiRow, filterBar, tableCard, bottomRow);
        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private VBox createKpiCard(Label valueLabel, String caption, String accentHex) {
        valueLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lblCap = new Label(caption);
        lblCap.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        VBox card = new VBox(4, valueLabel, lblCap);
        card.setPadding(new Insets(14, 18, 14, 18));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-border-color: " + accentHex + " #e2e8f0 #e2e8f0 #e2e8f0;" +
                        "-fx-border-width: 3px 1px 1px 1px;" +
                        "-fx-border-radius: 8px;"
        );
        return card;
    }

    private VBox createFilterField(String labelText, javafx.scene.Node control) {
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: bold; -fx-text-fill: #475569;");
        return new VBox(5, lbl, control);
    }

    private Button createSecondaryBtn(String text) {
        Button btn = new Button(text);
        btn.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; -fx-font-weight: bold; -fx-padding: 8px 14px; -fx-background-radius: 6px; -fx-border-color: #cbd5e1; -fx-border-radius: 6px;");
        return btn;
    }

    private void showRepeatReviewsWindow(Runnable onDashboardRefresh) {
        javafx.stage.Stage dialog = new javafx.stage.Stage();
        dialog.setTitle("Repeat Reviews");
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

        VBox wrapper = new VBox(12);
        wrapper.setPadding(new Insets(18));
        wrapper.setStyle("-fx-background-color: #f4f6f9;");

        VBox card = new VBox(10);
        card.setPadding(new Insets(18));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        VBox.setVgrow(card, Priority.ALWAYS);

        Label title = new Label("Reports awaiting duplicate review");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label subtitle = new Label("A report filed for the same category and location as an open complaint within the last 7 days is held here. Two separate faults can share a street, so the link is confirmed by a staff member rather than applied automatically. Either decision leaves the resident's own tracking code valid.");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        Label lblCount = new Label("0 awaiting review");
        lblCount.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        TableView<Complaint> reviewTable = new TableView<>();
        reviewTable.setPrefHeight(270);
        reviewTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(reviewTable, Priority.ALWAYS);

        TableColumn<Complaint, String> colReport = new TableColumn<>("Report");
        colReport.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().trackingCode));

        TableColumn<Complaint, String> colFiled = new TableColumn<>("Filed");
        colFiled.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().dateReceived.format(dtf)));

        TableColumn<Complaint, String> colCat = new TableColumn<>("Category");
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().category));

        TableColumn<Complaint, String> colLoc = new TableColumn<>("Location");
        colLoc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().location));

        TableColumn<Complaint, String> colMayRepeat = new TableColumn<>("May repeat");
        colMayRepeat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().candidateParentCode));

        TableColumn<Complaint, String> colDesc = new TableColumn<>("Description");
        colDesc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().description));

        reviewTable.getColumns().addAll(colReport, colFiled, colCat, colLoc, colMayRepeat, colDesc);

        Button btnConfirm = new Button("Confirm Repeat");
        btnConfirm.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 16px; -fx-background-radius: 6px;");

        Button btnReject = createSecondaryBtn("Not a Repeat");

        HBox btnRow = new HBox(10, btnConfirm, btnReject);

        Runnable reloadTable = () -> {
            java.util.List<Complaint> pending = db.getPendingRepeatReviews();
            reviewTable.setItems(FXCollections.observableArrayList(pending));
            lblCount.setText(pending.size() + " awaiting review");
            if (!pending.isEmpty()) {
                reviewTable.getSelectionModel().selectFirst();
            }
        };

        btnConfirm.setOnAction(e -> {
            Complaint selected = reviewTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                db.confirmRepeat(selected);
                reloadTable.run();
                if (onDashboardRefresh != null) onDashboardRefresh.run();
            }
        });

        btnReject.setOnAction(e -> {
            Complaint selected = reviewTable.getSelectionModel().getSelectedItem();
            if (selected != null) {
                db.rejectRepeat(selected);
                reloadTable.run();
                if (onDashboardRefresh != null) onDashboardRefresh.run();
            }
        });

        reloadTable.run();

        card.getChildren().addAll(title, subtitle, lblCount, reviewTable, btnRow);
        wrapper.getChildren().add(card);

        javafx.scene.Scene scene = new javafx.scene.Scene(wrapper, 860, 460);
        dialog.setScene(scene);
        dialog.showAndWait();
    }
    private static class SummaryRow {
        final String group;
        final int count;
        final double share; // 0.0 to 1.0

        SummaryRow(String group, int count, double share) {
            this.group = group;
            this.count = count;
            this.share = share;
        }
    }

    private void showSummaryReportsWindow() {
        javafx.stage.Stage dialog = new javafx.stage.Stage();
        dialog.setTitle("Summary Reports");
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        VBox wrapper = new VBox(14);
        wrapper.setPadding(new Insets(20));
        wrapper.setStyle("-fx-background-color: #f4f6f9;");


        Label title = new Label("Summary Reports");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label subtitle = new Label("Counts only. Complainant names are not shown in a summary.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox headerBox = new VBox(2, title, subtitle);


        Label lblRecordsVal = new Label("0");
        Label lblReportsVal = new Label("0");
        Label lblOpenVal = new Label("0");
        Label lblReferralVal = new Label("0");

        HBox kpiRow = new HBox(12,
                createLeftAccentCard(lblRecordsVal, "Complaint records", "#2563eb"),
                createLeftAccentCard(lblReportsVal, "Reports received", "#16a34a"),
                createLeftAccentCard(lblOpenVal, "Still open", "#f97316"),
                createLeftAccentCard(lblReferralVal, "Flagged for referral", "#7c3aed")
        );


        Label lblGroupBy = new Label("Group the complaints by");
        lblGroupBy.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        ComboBox<String> cbGroupBy = new ComboBox<>(FXCollections.observableArrayList(
                "Category", "Priority", "Status", "Received through", "Referral"
        ));
        cbGroupBy.setValue("Category");
        cbGroupBy.setPrefWidth(170);

        Button btnRefresh = createSecondaryBtn("Refresh");

        HBox controlRow = new HBox(10, lblGroupBy, cbGroupBy, btnRefresh);
        controlRow.setAlignment(Pos.CENTER_LEFT);

        TableView<SummaryRow> summaryTable = new TableView<>();
        summaryTable.setPrefHeight(240);
        summaryTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(summaryTable, Priority.ALWAYS);

        TableColumn<SummaryRow, String> colGroup = new TableColumn<>("Group");
        colGroup.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().group));
        colGroup.setPrefWidth(220);

        TableColumn<SummaryRow, String> colCount = new TableColumn<>("Complaints");
        colCount.setCellValueFactory(d -> new SimpleStringProperty(String.valueOf(d.getValue().count)));
        colCount.setStyle("-fx-alignment: CENTER;");
        colCount.setPrefWidth(100);

        TableColumn<SummaryRow, String> colShare = new TableColumn<>("Share");
        colShare.setCellValueFactory(d -> new SimpleStringProperty(Math.round(d.getValue().share * 100) + "%"));
        colShare.setStyle("-fx-alignment: CENTER;");
        colShare.setPrefWidth(90);

        TableColumn<SummaryRow, Number> colBar = new TableColumn<>("Bar");
        colBar.setCellValueFactory(d -> new javafx.beans.property.SimpleDoubleProperty(d.getValue().share));
        colBar.setPrefWidth(260);
        colBar.setCellFactory(col -> new TableCell<>() {
            private final javafx.scene.shape.Rectangle barRect = new javafx.scene.shape.Rectangle(0, 14);
            private final HBox box = new HBox(barRect);

            {
                barRect.setFill(javafx.scene.paint.Color.web("#2563eb"));
                barRect.setArcWidth(3);
                barRect.setArcHeight(3);
                box.setAlignment(Pos.CENTER_LEFT);
                box.setPadding(new Insets(4, 8, 4, 4));
            }

            @Override
            protected void updateItem(Number shareVal, boolean empty) {
                super.updateItem(shareVal, empty);
                if (empty || shareVal == null) {
                    setGraphic(null);
                } else {
                    double pct = shareVal.doubleValue();
                    double maxBarWidth = 220.0;
                    barRect.setWidth(pct > 0 ? Math.max(4.0, pct * maxBarWidth) : 0);
                    setGraphic(box);
                }
            }
        });

        summaryTable.getColumns().addAll(colGroup, colCount, colShare, colBar);

        Label lblFooter = new Label("Grouped by category. 0 groups, ordered from the largest count.");
        lblFooter.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        VBox tableCard = new VBox(12, controlRow, summaryTable, lblFooter);
        tableCard.setPadding(new Insets(16));
        tableCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        VBox.setVgrow(tableCard, Priority.ALWAYS);


        Runnable buildSummary = () -> {
            Complaint[] all = db.masterList();
            int totalRecords = all.length;
            int totalReports = 0;
            int openCount = 0;
            int referralCount = 0;

            for (Complaint c : all) {
                if (!c.isConfirmedRepeat()) {
                    totalReports += c.reportCount;
                }
                if (!"Resolved".equalsIgnoreCase(c.status)) openCount++;
                if (c.referral != null && !"None".equalsIgnoreCase(c.referral) && !"No referral needed".equalsIgnoreCase(c.referral)) {
                    referralCount++;
                }
            }

            lblRecordsVal.setText(String.valueOf(totalRecords));
            lblReportsVal.setText(String.valueOf(totalReports));
            lblOpenVal.setText(String.valueOf(openCount));
            lblReferralVal.setText(String.valueOf(referralCount));

            String mode = cbGroupBy.getValue();
            java.util.LinkedHashMap<String, Integer> counts = new java.util.LinkedHashMap<>();


            if ("Category".equals(mode)) {
                for (String k : new String[]{"Community Dispute", "Drainage", "Road", "Dumping", "Streetlight", "Other"}) {
                    counts.put(k, 0);
                }
            } else if ("Priority".equals(mode)) {
                for (String k : new String[]{"CRITICAL", "HIGH", "MEDIUM", "LOW"}) {
                    counts.put(k, 0);
                }
            } else if ("Status".equals(mode)) {
                for (String k : new String[]{"Unassigned", "In Progress", "Resolved", "Referred"}) {
                    counts.put(k, 0);
                }
            }

            for (Complaint c : all) {
                String key = switch (mode) {
                    case "Priority" -> c.getClassification();
                    case "Status" -> c.status;
                    case "Received through" -> c.receivedThrough;
                    case "Referral" -> (c.referral == null || "No referral needed".equals(c.referral)) ? "None" : c.referral;
                    default -> c.category;
                };
                counts.put(key, counts.getOrDefault(key, 0) + 1);
            }

            java.util.List<SummaryRow> rows = new java.util.ArrayList<>();
            for (var entry : counts.entrySet()) {
                double share = totalRecords == 0 ? 0.0 : (double) entry.getValue() / totalRecords;
                rows.add(new SummaryRow(entry.getKey(), entry.getValue(), share));
            }
            rows.sort((a, b) -> Integer.compare(b.count, a.count));

            summaryTable.setItems(FXCollections.observableArrayList(rows));
            lblFooter.setText("Grouped by " + mode.toLowerCase() + ". " + rows.size() + " groups, ordered from the largest count.");
        };

        cbGroupBy.setOnAction(e -> buildSummary.run());
        btnRefresh.setOnAction(e -> buildSummary.run());

        buildSummary.run();

        wrapper.getChildren().addAll(headerBox, kpiRow, tableCard);

        javafx.scene.Scene scene = new javafx.scene.Scene(wrapper, 760, 500);
        dialog.setScene(scene);
        dialog.showAndWait();
    }
    private void showDataFileWindow(Runnable onDashboardRefresh) {
        javafx.stage.Stage dialog = new javafx.stage.Stage();
        dialog.setTitle("Data File");
        dialog.initModality(javafx.stage.Modality.APPLICATION_MODAL);

        DateTimeFormatter logFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        DateTimeFormatter isoFmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        VBox wrapper = new VBox(14);
        wrapper.setPadding(new Insets(20));
        wrapper.setStyle("-fx-background-color: #f4f6f9;");


        Label title = new Label("Data File");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label subtitle = new Label("Save the complaint records to a file, or open a file saved earlier.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox headerBox = new VBox(2, title, subtitle);


        Label lblPath = new Label("File location");
        lblPath.setStyle("-fx-font-size: 12px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        TextField tfFilePath = new TextField("queueprio_records.txt");
        HBox.setHgrow(tfFilePath, Priority.ALWAYS);

        Button btnBrowse = createSecondaryBtn("Browse");
        HBox pathRow = new HBox(10, tfFilePath, btnBrowse);
        pathRow.setAlignment(Pos.CENTER_LEFT);

        Button btnSave = new Button("Save Records");
        btnSave.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 16px; -fx-background-radius: 6px;");

        Button btnOpen = createSecondaryBtn("Open Records");
        Button btnReloadSample = createSecondaryBtn("Reload Sample Data");

        HBox actionRow = new HBox(10, btnSave, btnOpen, btnReloadSample);

        VBox fileCard = new VBox(12, lblPath, pathRow, actionRow);
        fileCard.setPadding(new Insets(16));
        fileCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblBanner = new Label();
        lblBanner.setWrapText(true);
        lblBanner.setMaxWidth(Double.MAX_VALUE);
        lblBanner.setVisible(false);
        lblBanner.setManaged(false);

        Label lblActTitle = new Label("Activity");
        lblActTitle.setStyle("-fx-font-size: 14px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label lblMetrics = new Label();
        lblMetrics.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        TextArea taLog = new TextArea();
        taLog.setEditable(false);
        taLog.setPrefHeight(220);
        taLog.setStyle("-fx-font-family: 'Monospaced'; -fx-font-size: 11.5px; -fx-control-inner-background: #f8fafc;");
        VBox.setVgrow(taLog, Priority.ALWAYS);

        VBox activityCard = new VBox(8, lblActTitle, lblMetrics, taLog);
        activityCard.setPadding(new Insets(16));
        activityCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");
        VBox.setVgrow(activityCard, Priority.ALWAYS);

        java.util.function.Consumer<String> appendLog = (msg) -> {
            String ts = "[" + LocalDateTime.now().format(logFmt) + "] ";
            taLog.appendText(ts + msg + "\n");
        };

        Runnable updateMetrics = () -> {
            Complaint[] all = db.masterList();
            maxHeap.rebuild(all);
            long openCount = java.util.Arrays.stream(all)
                    .filter(c -> !"Resolved".equalsIgnoreCase(c.status)).count();
            lblMetrics.setText("In memory now: " + all.length + " complaint records, " + openCount +
                    " still open.  Ranked queue: " + all.length + " nodes.  Heap height: " + maxHeap.getHeight() + ".");
        };

        java.util.function.BiConsumer<String, Boolean> showBanner = (text, isError) -> {
            lblBanner.setVisible(true);
            lblBanner.setManaged(true);
            lblBanner.setText(text);
            if (isError) {
                lblBanner.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            } else {
                lblBanner.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            }
        };

        appendLog.accept("The file format is plain text. Each complaint is one line starting with C, and each");
        appendLog.accept("status history entry is one line starting with H. The file can be opened in Notepad.");
        updateMetrics.run();

        btnBrowse.setOnAction(e -> {
            javafx.stage.FileChooser chooser = new javafx.stage.FileChooser();
            chooser.setTitle("Select Complaint Data File");
            chooser.getExtensionFilters().add(new javafx.stage.FileChooser.ExtensionFilter("Text Files (*.txt)", "*.txt"));
            java.io.File chosen = chooser.showOpenDialog(dialog);
            if (chosen != null) {
                tfFilePath.setText(chosen.getAbsolutePath());
            }
        });

        btnSave.setOnAction(e -> {
            String rawPath = tfFilePath.getText().trim();
            if (rawPath.isEmpty()) {
                showBanner.accept("Please enter a file location.", true);
                return;
            }
            java.io.File file = new java.io.File(rawPath);
            try (java.io.PrintWriter out = new java.io.PrintWriter(new java.io.BufferedWriter(new java.io.FileWriter(file)))) {
                Complaint[] records = db.masterList();
                for (Complaint c : records) {

                    String safeDesc = (c.description == null ? "" : c.description).replace("|", "/").replace("\n", " ");
                    String safeLoc = (c.location == null ? "" : c.location).replace("|", "/");
                    String safeName = (c.complainantName == null ? "" : c.complainantName).replace("|", "/");

                    out.println(String.join("|",
                            "C",
                            c.trackingCode,
                            safeName,
                            c.contactNumber == null ? "" : c.contactNumber,
                            c.category,
                            c.complaintType == null ? "Not applicable" : c.complaintType,
                            safeLoc,
                            safeDesc,
                            c.receivedThrough,
                            c.status,
                            c.referral == null ? "None" : c.referral,
                            c.dateReceived.format(isoFmt),
                            String.valueOf(c.reportCount),
                            c.candidateParentCode == null ? "" : c.candidateParentCode,
                            c.confirmedParentCode == null ? "" : c.confirmedParentCode,
                            String.valueOf(c.countedAsRepeat)
                    ));

                    DoublyLinkedList.HistoryNode curr = c.statusHistory.head;
                    while (curr != null) {
                        out.println(String.join("|",
                                "H",
                                curr.timestamp,
                                curr.change.replace("|", "/"),
                                (curr.note == null ? "—" : curr.note).replace("|", "/")
                        ));
                        curr = curr.next;
                    }
                }
                showBanner.accept("Saved " + records.length + " complaint records to " + file.getName(), false);
                appendLog.accept("Saved " + records.length + " complaint records to " + file.getName());
            } catch (java.io.IOException ex) {
                String reason = "Save failed. Could not write to " + file.getName() + ": " + ex.getMessage();
                showBanner.accept(reason, true);
                appendLog.accept(reason);
            }
        });

        btnOpen.setOnAction(e -> {
            String rawPath = tfFilePath.getText().trim();
            if (rawPath.isEmpty()) {
                showBanner.accept("Please enter a file location.", true);
                return;
            }
            java.io.File file = new java.io.File(rawPath);
            if (!file.exists() || !file.isFile()) {
                String msg = "That file does not exist: " + file.getName();
                showBanner.accept(msg, true);
                appendLog.accept("Open failed. " + msg);
                return;
            }

            java.util.List<Complaint> staged = new java.util.ArrayList<>();
            Complaint current = null;
            int lineNum = 0;

            try (java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(file))) {
                String line;
                while ((line = br.readLine()) != null) {
                    lineNum++;
                    if (line.trim().isEmpty()) continue;

                    String[] parts = line.split("\\|", -1);
                    String tag = parts[0].trim();

                    if ("C".equals(tag)) {
                        if (parts.length < 13) {
                            throw new IllegalArgumentException("Line " + lineNum + ": expected at least 13 fields for complaint record, found " + parts.length + ".");
                        }
                        int repCount;
                        LocalDateTime dt;
                        try {
                            dt = LocalDateTime.parse(parts[11].trim(), isoFmt);
                        } catch (Exception ex) {
                            throw new IllegalArgumentException("Line " + lineNum + ": invalid date format \"" + parts[11] + "\".");
                        }
                        try {
                            repCount = Integer.parseInt(parts[12].trim());
                            if (repCount < 1) throw new NumberFormatException();
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("Line " + lineNum + ": invalid report count \"" + parts[12] + "\".");
                        }

                        current = new Complaint(
                                parts[1], parts[2], parts[3], parts[4], parts[5],
                                parts[6], parts[7], parts[8], parts[9], parts[10], dt
                        );
                        current.reportCount = repCount;

                        current.statusHistory = new DoublyLinkedList();

                        if (parts.length >= 14 && !parts[13].isEmpty()) current.candidateParentCode = parts[13];
                        if (parts.length >= 15 && !parts[14].isEmpty()) {
                            current.confirmedParentCode = parts[14];
                            current.countedAsRepeat = parts.length >= 16
                                    ? Boolean.parseBoolean(parts[15])
                                    : true;
                        }

                    } else if ("H".equals(tag)) {
                        if (current == null) {
                            throw new IllegalArgumentException("Line " + lineNum + ": history entry (H) appears before any complaint record (C).");
                        }
                        if (parts.length < 4) {
                            throw new IllegalArgumentException("Line " + lineNum + ": expected 4 fields for history entry, found " + parts.length + ".");
                        }
                        current.statusHistory.add(parts[1], parts[2], parts[3]);
                    } else {
                        throw new IllegalArgumentException("Line " + lineNum + ": unknown record prefix \"" + tag + "\" (expected C or H).");
                    }
                }

                db.replaceAll(staged);
                Complaint[] actionable = db.actionableQueueList();
                priorityQueue.rebuild(actionable);
                maxHeap.rebuild(actionable);
                updateMetrics.run();
                if (onDashboardRefresh != null) onDashboardRefresh.run();

                showBanner.accept("Opened " + file.getName() + " and loaded " + staged.size() + " complaint records.", false);
                appendLog.accept("Opened " + file.getName() + " and loaded " + staged.size() + " complaint records");

            } catch (IllegalArgumentException parseErr) {

                showBanner.accept(parseErr.getMessage(), true);
                appendLog.accept("Open failed. " + parseErr.getMessage());
            } catch (java.io.IOException ioErr) {
                String msg = "Line " + lineNum + ": could not read file (" + ioErr.getMessage() + ").";
                showBanner.accept(msg, true);
                appendLog.accept("Open failed. " + msg);
            }
        });

        btnReloadSample.setOnAction(e -> {
            db.clear();
            preloadSampleData();
            priorityQueue.rebuild(db.masterList());
            maxHeap.rebuild(db.masterList());
            updateMetrics.run();
            if (onDashboardRefresh != null) onDashboardRefresh.run();

            int count = db.masterList().length;
            showBanner.accept("Sample data reloaded. " + count + " complaint records.", false);
            appendLog.accept("Sample data reloaded. " + count + " complaint records.");
        });

        wrapper.getChildren().addAll(headerBox, fileCard, lblBanner, activityCard);

        javafx.scene.Scene scene = new javafx.scene.Scene(wrapper, 760, 520);
        dialog.setScene(scene);
        dialog.showAndWait();
    }

    private VBox createLeftAccentCard(Label valueLabel, String caption, String accentHex) {
        valueLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");
        Label lblCap = new Label(caption);
        lblCap.setStyle("-fx-font-size: 11px; -fx-text-fill: #64748b;");

        VBox card = new VBox(3, valueLabel, lblCap);
        card.setPadding(new Insets(12, 16, 12, 16));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 8px;" +
                        "-fx-border-color: #e2e8f0 #e2e8f0 #e2e8f0 " + accentHex + ";" +
                        "-fx-border-width: 1px 1px 1px 4px;" +
                        "-fx-border-radius: 8px;"
        );
        return card;
    }
    private ScrollPane createStaffEntryView() {
        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle("-fx-background-color: #f4f6f9;");

        Label title = new Label("Staff Entry Mode");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #1b2a4a;");
        Label subtitle = new Label("Encode reports received by walk-in, phone call, text message, or letter, then commit the session to the ranked queue.");
        subtitle.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        VBox headerBox = new VBox(3, title, subtitle);


        Label lblLeftTitle = new Label("Offline report details");
        lblLeftTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        TextField tfFirstName = new TextField();
        tfFirstName.setPromptText("First name");
        VBox firstBox = createFormField("First name", tfFirstName);
        HBox.setHgrow(firstBox, Priority.ALWAYS);

        TextField tfLastName = new TextField();
        tfLastName.setPromptText("Last name");
        VBox lastBox = createFormField("Last name", tfLastName);
        HBox.setHgrow(lastBox, Priority.ALWAYS);

        ComboBox<String> cbSuffix = new ComboBox<>(FXCollections.observableArrayList(
                "None", "Jr.", "Sr.", "I", "II", "III", "IV", "V"
        ));
        cbSuffix.setValue("None");
        cbSuffix.setPrefWidth(88);
        VBox suffixBox = createFormField("Suffix", cbSuffix);

        TextField tfContact = new TextField();
        tfContact.setPromptText("09XXXXXXXXX");
        VBox contactBox = createFormField("Contact number (7 to 13 digits)", tfContact);
        HBox.setHgrow(contactBox, Priority.ALWAYS);

        HBox row1 = new HBox(12, firstBox, lastBox, suffixBox, contactBox);


        ComboBox<String> cbCategory = new ComboBox<>(FXCollections.observableArrayList(
                "Drainage", "Road", "Dumping", "Streetlight", "Community Dispute", "Other"
        ));
        cbCategory.setValue("Drainage");
        cbCategory.setMaxWidth(Double.MAX_VALUE);
        VBox catBox = createFormField("Category", cbCategory);
        HBox.setHgrow(catBox, Priority.ALWAYS);
        catBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        ComboBox<String> cbType = new ComboBox<>(FXCollections.observableArrayList(
                "Not applicable", "Neighbor conflict", "Family conflict", "Noise complaint", "Boundary or property dispute"
        ));
        cbType.setValue("Not applicable");
        cbType.setDisable(true);
        cbType.setMaxWidth(Double.MAX_VALUE);
        VBox typeBox = createFormField("Complaint type", cbType);
        HBox.setHgrow(typeBox, Priority.ALWAYS);
        typeBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        cbCategory.setOnAction(e -> {
            if ("Community Dispute".equals(cbCategory.getValue())) {
                cbType.setDisable(false);
                cbType.setValue("Neighbor conflict");
            } else {
                cbType.setDisable(true);
                cbType.setValue("Not applicable");
            }
        });

        HBox row2 = new HBox(12, catBox, typeBox);

        TextField tfLoc = new TextField();
        tfLoc.setPromptText("Location or landmark");
        VBox locBox = createFormField("Location or landmark", tfLoc);
        HBox.setHgrow(locBox, Priority.ALWAYS);
        locBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        ComboBox<String> cbReceived = new ComboBox<>(FXCollections.observableArrayList(
                "Walk-in", "Phone call", "Text message", "Letter"
        ));
        cbReceived.setValue("Walk-in");
        cbReceived.setMaxWidth(Double.MAX_VALUE);
        VBox receivedBox = createFormField("Received through", cbReceived);
        HBox.setHgrow(receivedBox, Priority.ALWAYS);
        receivedBox.prefWidthProperty().bind(row1.widthProperty().multiply(0.5));

        HBox row3 = new HBox(12, locBox, receivedBox);


        TextArea taDesc = new TextArea();
        taDesc.setPromptText("Describe the concern...");
        taDesc.setPrefRowCount(4);
        taDesc.setWrapText(true);
        VBox row4 = createFormField("Description of the concern", taDesc);

        ComboBox<String> cbReferral = new ComboBox<>(FXCollections.observableArrayList(
                "No referral needed", "Barangay Lupon", "City Engineering Office", "City Health / Sanitation", "PNP / Barangay Tanod"
        ));
        cbReferral.setValue("No referral needed");
        cbReferral.setMaxWidth(Double.MAX_VALUE);
        VBox row5 = createFormField("Referral to an appropriate authority", cbReferral);


        Button btnAddToBuffer = new Button("Add to Buffer");
        btnAddToBuffer.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 9px 18px; -fx-background-radius: 6px;");

        Button btnClear = createSecondaryBtn("Clear Form");
        HBox leftButtonRow = new HBox(10, btnAddToBuffer, btnClear);

        Label lblFeedback = new Label();
        lblFeedback.setWrapText(true);
        lblFeedback.setMaxWidth(Double.MAX_VALUE);
        lblFeedback.setVisible(false);
        lblFeedback.setManaged(false);

        VBox leftCard = new VBox(14, lblLeftTitle, row1, row2, row3, row4, row5, leftButtonRow, lblFeedback);
        leftCard.setPadding(new Insets(20));
        HBox.setHgrow(leftCard, Priority.ALWAYS);
        leftCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Label lblRightTitle = new Label("Intake Buffer");
        lblRightTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #1e293b;");

        Label lblSlotsCount = new Label(intakeBuffer.size() + " of 50 slots used");
        lblSlotsCount.setStyle("-fx-font-size: 11.5px; -fx-text-fill: #64748b;");

        VBox rightHeaderBox = new VBox(2, lblRightTitle, lblSlotsCount);

        TableView<Complaint> bufferTable = new TableView<>();
        bufferTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(bufferTable, Priority.ALWAYS);

        TableColumn<Complaint, String> colName = new TableColumn<>("Complainant");
        colName.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().complainantName));

        TableColumn<Complaint, String> colCat = new TableColumn<>("Category");
        colCat.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().category));

        TableColumn<Complaint, String> colLoc = new TableColumn<>("Location");
        colLoc.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().location));

        TableColumn<Complaint, String> colChannel = new TableColumn<>("Received th...");
        colChannel.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().receivedThrough));

        bufferTable.getColumns().addAll(colName, colCat, colLoc, colChannel);

        ObservableList<Complaint> bufferObs = FXCollections.observableArrayList(intakeBuffer.getAllItems());
        bufferTable.setItems(bufferObs);

        Button btnCommitNext = new Button("Commit Next");
        btnCommitNext.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; -fx-font-weight: bold; -fx-padding: 8px 16px; -fx-background-radius: 6px;");

        Button btnCommitSession = createSecondaryBtn("Commit Session");

        HBox rightButtonRow = new HBox(10, btnCommitNext, btnCommitSession);

        VBox rightCard = new VBox(12, rightHeaderBox, bufferTable, rightButtonRow);
        rightCard.setPadding(new Insets(20));
        rightCard.setPrefWidth(340);
        rightCard.setMinWidth(340);
        rightCard.setStyle("-fx-background-color: white; -fx-background-radius: 8px; -fx-border-color: #e2e8f0; -fx-border-radius: 8px;");


        Runnable updateBufferUI = () -> {
            bufferObs.setAll(intakeBuffer.getAllItems());
            lblSlotsCount.setText(intakeBuffer.size() + " of 50 slots used");
        };

        btnAddToBuffer.setOnAction(e -> {
            lblFeedback.setVisible(true);
            lblFeedback.setManaged(true);

            if (intakeBuffer.isFull()) {
                lblFeedback.setText("Intake buffer is full (50 of 50 slots used). Commit items first.");
                lblFeedback.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
                return;
            }

            String first = tfFirstName.getText().trim();
            String last = tfLastName.getText().trim();
            String suffix = cbSuffix.getValue();
            String contact = tfContact.getText().trim();
            String loc = tfLoc.getText().trim();
            String desc = taDesc.getText().trim();
            LocalDateTime filedAt = LocalDateTime.now();

            String validationError = validateComplaintInputs(first, last, contact, loc, desc, filedAt);
            if (validationError != null) {
                lblFeedback.setText(validationError);
                lblFeedback.setStyle("-fx-text-fill: #dc2626; -fx-background-color: #fef2f2; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
                return;
            }

            String code = db.generateUniqueTrackingCode();
            String ref = "No referral needed".equals(cbReferral.getValue()) ? "None" : cbReferral.getValue();
            String status = "None".equals(ref) ? "Unassigned" : "Referred";

            Complaint c = new Complaint(
                    code, first, last, suffix, contact,
                    cbCategory.getValue(), cbType.getValue(), loc,
                    desc, cbReceived.getValue(),
                    status, ref, filedAt
            );

            intakeBuffer.enqueue(c);
            updateBufferUI.run();

            int waiting = intakeBuffer.size();
            int left = 50 - waiting;
            lblFeedback.setText("Added to the intake buffer. " + waiting + " waiting, " + left + " slots left.");
            lblFeedback.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
        });

        btnCommitNext.setOnAction(e -> {
            lblFeedback.setVisible(true);
            lblFeedback.setManaged(true);

            if (!intakeBuffer.isEmpty()) {
                Complaint c = intakeBuffer.dequeue();
                Complaint saved = db.insert(c);
                priorityQueue.rebuild(db.masterList());
                maxHeap.insert(saved);
                updateBufferUI.run();

                lblFeedback.setText("Committed " + saved.trackingCode + " to the ranked queue. " + intakeBuffer.size() + " waiting.");
                lblFeedback.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            } else {
                lblFeedback.setText("Intake buffer is empty.");
                lblFeedback.setStyle("-fx-text-fill: #64748b; -fx-background-color: #f1f5f9; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            }
        });

        btnCommitSession.setOnAction(e -> {
            lblFeedback.setVisible(true);
            lblFeedback.setManaged(true);

            int count = 0;
            while (!intakeBuffer.isEmpty()) {
                Complaint c = intakeBuffer.dequeue();
                Complaint saved = db.insert(c);
                maxHeap.insert(saved);
                count++;
            }
            if (count > 0) {
                priorityQueue.rebuild(db.masterList());
                updateBufferUI.run();
                lblFeedback.setText("Committed session (" + count + (count == 1 ? " report" : " reports") + ") to the ranked queue.");
                lblFeedback.setStyle("-fx-text-fill: #15803d; -fx-background-color: #e6f4ea; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            } else {
                lblFeedback.setText("Intake buffer is empty.");
                lblFeedback.setStyle("-fx-text-fill: #64748b; -fx-background-color: #f1f5f9; -fx-padding: 10px 14px; -fx-background-radius: 6px; -fx-font-weight: bold;");
            }
        });

        btnClear.setOnAction(e -> {
            tfFirstName.clear();
            tfLastName.clear();
            cbSuffix.setValue("None");
            tfContact.clear();
            tfLoc.clear();
            taDesc.clear();
            cbCategory.setValue("Drainage");
            cbReceived.setValue("Walk-in");
            cbReferral.setValue("No referral needed");
            lblFeedback.setVisible(false);
            lblFeedback.setManaged(false);
        });

        HBox mainContent = new HBox(18, leftCard, rightCard);
        VBox.setVgrow(mainContent, Priority.ALWAYS);
        root.getChildren().addAll(headerBox, mainContent);

        ScrollPane scroll = new ScrollPane(root);
        scroll.setFitToWidth(true);
        scroll.setFitToHeight(true);
        return scroll;
    }
}