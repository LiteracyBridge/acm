package org.literacybridge.acm.gui.fx.deployment;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import org.literacybridge.acm.config.ACMConfiguration;
import org.literacybridge.core.spec.ProgramSpec;

public class DeploymentState {
    private final SimpleIntegerProperty selectedDeploymentNo = new SimpleIntegerProperty(-1);

    public SimpleIntegerProperty selectedDeploymentNoProperty() {
        return selectedDeploymentNo;
    }

    public Integer getSelectedDeploymentNo() {
        return selectedDeploymentNo.get();
    }

    public void setSelectedDeploymentNo(Integer message) {
        selectedDeploymentNo.set(message);
    }

    ProgramSpec getProgramSpec() {
        if (ACMConfiguration.getInstance().isClearProgspec()) {
            ACMConfiguration.getInstance().getCurrentDB().clearProgramSpecCache();
        }
        return ACMConfiguration.getInstance().getCurrentDB().getProgramSpec();
    }
}
