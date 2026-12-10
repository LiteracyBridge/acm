package org.literacybridge.acm.gui.fx.dashboard;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TreeCell;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class ValidationController {
    private static final String ISSUES_TEXT = "This deployment has some errors. Do you want to resolve before proceeding?";
    private static final String READY_TEXT = "This deployment is ready. No errors or warnings were found.";
    private static final PseudoClass ISSUE = PseudoClass.getPseudoClass("issue");
    // Must match -fx-fixed-cell-size of .validation-tree in dashboard.css.
    private static final double ROW_HEIGHT = 56;

    @FXML
    private HBox summaryCard;
    @FXML
    private Label summaryLabel;
    @FXML
    private Button viewButton;
    @FXML
    private TreeView<ValidationRow> issueTree;

    // What Resolve does; the backend sets this. Does nothing until then.
    private Consumer<ValidationRow> onResolve = issue -> { };

    @FXML
    private void initialize() {
        // Hidden root: sections are its children, categories theirs, then the issues.
        TreeItem<ValidationRow> root = new TreeItem<>();
        root.setExpanded(true);
        issueTree.setRoot(root);
        issueTree.setCellFactory(tree -> new IssueCell());
        showList(false);

        // Dummy data until the backend calls showIssues() with the real validation results.
        showIssues(dummyIssues());
    }

    // The backend calls this with the sections (Errors, Warnings) after validating the deployment.
    public void showIssues(List<ValidationRow> sections) {
        TreeItem<ValidationRow> root = issueTree.getRoot();
        root.getChildren().clear();
        int issueCount = 0;
        for (ValidationRow section : sections) {
            root.getChildren().add(treeItem(section));
            issueCount += section.getIssueCount();
        }
        showSummary(issueCount > 0);
        updateTreeHeight();
    }

    public void setOnResolve(Consumer<ValidationRow> onResolve) {
        this.onResolve = onResolve;
    }

    private TreeItem<ValidationRow> treeItem(ValidationRow row) {
        TreeItem<ValidationRow> item = new TreeItem<>(row);
        item.expandedProperty().addListener((observable, wasExpanded, isExpanded) -> updateTreeHeight());
        for (ValidationRow child : row.getChildren()) {
            item.getChildren().add(treeItem(child));
        }
        return item;
    }

    private void showSummary(boolean hasIssues) {
        summaryLabel.setText(hasIssues ? ISSUES_TEXT : READY_TEXT);
        viewButton.setVisible(hasIssues);
        viewButton.setManaged(hasIssues);
        showList(false);
    }

    // Either the summary card or the list of issues is shown, never both.
    private void showList(boolean list) {
        summaryCard.setVisible(!list);
        summaryCard.setManaged(!list);
        issueTree.setVisible(list);
        issueTree.setManaged(list);
    }

    @FXML
    private void handleView() {
        showList(true);
    }

    // The list grows with its rows, so the page scrolls rather than the list.
    private void updateTreeHeight() {
        issueTree.setPrefHeight(visibleRows(issueTree.getRoot()) * ROW_HEIGHT + 4); // + 4 for the border and padding
    }

    private static int visibleRows(TreeItem<ValidationRow> parent) {
        int rows = 0;
        for (TreeItem<ValidationRow> child : parent.getChildren()) {
            rows += 1 + (child.isExpanded() ? visibleRows(child) : 0);
        }
        return rows;
    }

    private static List<ValidationRow> dummyIssues() {
        return Arrays.asList(
                ValidationRow.section("Errors", Arrays.asList(
                        ValidationRow.category("Playlists", Arrays.asList(
                                ValidationRow.issue("The long prompt is missing in language 'English (en)' in 'Agriculture'"),
                                ValidationRow.issue("The long prompt is missing in language 'English (en)' in 'Health'"),
                                ValidationRow.issue("The long prompt is missing in language 'English (en)' in 'Impact'"),
                                ValidationRow.issue("The long prompt is missing in language 'English (en)' in 'Talking Book'"))))),
                ValidationRow.section("Warnings", Arrays.asList(
                        ValidationRow.category("Playlists", Collections.<ValidationRow>emptyList()),
                        ValidationRow.category("Content", Arrays.asList(
                                ValidationRow.issue("'Key Features' is longer than 20 minutes."))),
                        ValidationRow.category("Languages", Collections.<ValidationRow>emptyList()))));
    }

    // A row's name, plus the red issue count on Errors and Warnings,
    // or the Resolve button on an issue.
    private class IssueCell extends TreeCell<ValidationRow> {
        private final Label nameLabel = new Label();
        private final Label countLabel = new Label();
        private final Button resolveButton = new Button("Resolve");
        private final HBox content;

        IssueCell() {
            countLabel.getStyleClass().add("issue-count");
            resolveButton.getStyleClass().add("btn-resolve");
            resolveButton.setOnAction(event -> onResolve.accept(getItem()));
            Region spacer = new Region();
            HBox.setHgrow(spacer, Priority.ALWAYS);
            content = new HBox(nameLabel, spacer, countLabel, resolveButton);
            content.setAlignment(Pos.CENTER_LEFT);
        }

        @Override
        protected void updateItem(ValidationRow item, boolean empty) {
            super.updateItem(item, empty);
            boolean section = !empty && item != null && item.getKind() == ValidationRow.Kind.SECTION;
            boolean issue = !empty && item != null && item.getKind() == ValidationRow.Kind.ISSUE;
            pseudoClassStateChanged(ISSUE, issue);
            if (empty || item == null) {
                setGraphic(null);
                return;
            }
            nameLabel.setText(item.getName());
            countLabel.setText(Integer.toString(item.getIssueCount()));
            countLabel.setVisible(section);
            countLabel.setManaged(section);
            resolveButton.setVisible(issue);
            resolveButton.setManaged(issue);
            setGraphic(content);
        }
    }
}
