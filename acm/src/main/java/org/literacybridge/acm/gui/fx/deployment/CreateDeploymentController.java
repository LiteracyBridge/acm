package org.literacybridge.acm.gui.fx.deployment;

import javafx.beans.property.ObjectProperty;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.literacybridge.acm.config.ACMConfiguration;
import org.literacybridge.acm.gui.fx.dashboard.ModificationRow;
import org.literacybridge.acm.store.MetadataStore;
import org.literacybridge.core.spec.ProgramSpec;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class CreateDeploymentController {
    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    private static final PseudoClass DONE = PseudoClass.getPseudoClass("done");

    private List<HBox> steps;
    private List<VBox> contents;
    private int currentStep;
    private Integer selectedDeployment = -1;

    public MetadataStore store = ACMConfiguration.getInstance().getCurrentDB().getMetadataStore();
    private final DeploymentState state = new DeploymentState();

    @FXML
    private HBox step1;
    @FXML
    private HBox step2;
    @FXML
    private HBox step3;
    @FXML
    private VBox step1Content;
    @FXML
    private VBox step2Content;
    @FXML
    private VBox step3Content;
    @FXML
    private HBox stepButtons;
    @FXML
    private ComboBox<String> deploymentComboBox;
    @FXML
    private ComboBox<String> platformComboBox;
    @FXML
    private Button previousButton;
    @FXML
    private Button nextButton;

    /**
     * Controller of the included deploymentmodification.fxml (fx:id="modification")
     */
    @FXML
    private ModificationController modificationController;

    Integer getSelectedDeployment() {
        return this.selectedDeployment;
    }

    ProgramSpec getProgramSpec() {
        if (ACMConfiguration.getInstance().isClearProgspec()) {
            ACMConfiguration.getInstance().getCurrentDB().clearProgramSpecCache();
        }
        return ACMConfiguration.getInstance().getCurrentDB().getProgramSpec();
    }

    @FXML
    private void initialize() {
//        if (modificationController != null) {
//            modificationController.setAssistantController(this);
//        }

        steps = Arrays.asList(step1, step2, step3);
        contents = Arrays.asList(step1Content, step2Content, step3Content);

        // Populate the deployments dropdown
        List<String> deployments = getProgramSpec().getDeployments()
                .stream()
                .map(d -> "Deployment " + d.deploymentnumber)
                .sorted()
                .collect(Collectors.toList());
        deploymentComboBox.getItems().setAll(deployments);

        for (ComboBox<String> comboBox : Collections.singletonList(deploymentComboBox)) {
            comboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
                if (newValue.startsWith("Deployment")) {
                    this.selectedDeployment = Integer.parseInt(newValue.replaceFirst("Deployment ", "").trim());
                    state.setSelectedDeploymentNo(this.selectedDeployment);

                }
            });
        }

        platformComboBox.getItems().setAll("Companion App", "Talking Book");
        for (ComboBox<String> comboBox : Arrays.asList(deploymentComboBox, platformComboBox)) {
            showPromptWhenEmpty(comboBox);
            comboBox.valueProperty().addListener((observable, oldValue, newValue) -> updateButtons());
        }

        showStep(0);
        modificationController.setDeploymentState(state);
    }

    // Without this, the prompt text does not come back after the selection is cleared.
    private static void showPromptWhenEmpty(ComboBox<String> comboBox) {
        comboBox.setButtonCell(new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? comboBox.getPromptText() : item);
            }
        });
    }

    // The playlist or track playing in the Modification step; null when nothing is playing.
    public ObjectProperty<ModificationRow> playingRowProperty() {
        return modificationController.playingRowProperty();
    }

    private void showStep(int step) {
        currentStep = step;
        // Leaving the Modification step stops whatever was playing there.
        if (contents.get(step) != step2Content) {
            playingRowProperty().set(null);
        }
        for (int i = 0; i < steps.size(); i++) {
            steps.get(i).pseudoClassStateChanged(ACTIVE, i == step);
            steps.get(i).pseudoClassStateChanged(DONE, i < step);
            contents.get(i).setVisible(i == step);
            contents.get(i).setManaged(i == step);
        }
        // One row of buttons, moved under whichever step is open.
        VBox content = contents.get(step);
        if (stepButtons.getParent() != content) {
            content.getChildren().add(stepButtons);
        }
        updateButtons();
    }

    private void updateButtons() {
        boolean stepOneComplete = deploymentComboBox.getValue() != null && platformComboBox.getValue() != null;
        previousButton.setDisable(currentStep == 0);
        nextButton.setDisable(currentStep == steps.size() - 1 || !stepOneComplete);
    }

    @FXML
    private void handlePrevious() {
        showStep(currentStep - 1);
    }

    @FXML
    private void handleNext() {
        showStep(currentStep + 1);
    }

    @FXML
    private void handleCancel() {
        deploymentComboBox.setValue(null);
        platformComboBox.setValue(null);
        showStep(0);
    }
}