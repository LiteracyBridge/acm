package org.literacybridge.acm.gui.fx.dashboard;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.shape.SVGPath;
import org.literacybridge.acm.audioconverter.converters.BaseAudioConverter;
import org.literacybridge.acm.config.ACMConfiguration;
import org.literacybridge.acm.config.PathsProvider;
import org.literacybridge.acm.gui.Application;
import org.literacybridge.acm.gui.ApplicationV2;
import org.literacybridge.acm.gui.playerAPI.PlayerStateDetails;
import org.literacybridge.acm.gui.playerAPI.SimpleSoundPlayer;
import org.literacybridge.acm.repository.AudioItemRepository;
import org.literacybridge.acm.store.AudioItem;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.IOException;

public class PlayerBarController {
    private static final String PLAY_ICON = "M8 5v14l11-7z";
    private static final String PAUSE_ICON = "M6 19h4V5H6v14zm8-14v14h4V5h-4z";
    private static final int SLIDER_UNITS_PER_SECOND = 10;

    private final Timer updatePlayerStateTimer = new Timer(100, this::onUpdateTimerTick);
    private DashboardController dashboard;
    private double duration = 0.1;
    private AudioItem selectedAudioItem;
    // True while the user holds the slider, so playback updates don't pull it back.
    private boolean positionSliderGrabbed = false;

    @FXML
    private Label titleLabel;

    @FXML
    private Label elapsedLabel;

    @FXML
    private Label totalLabel;

    @FXML
    private Slider positionSlider;

    @FXML
    private ToggleButton playPauseButton;

    @FXML
    private Button previousButton;

    @FXML
    private SVGPath playPauseIcon;

    @FXML
    private void initialize() {
//        this.player = Application.getApplication().getSoundPlayer();

        playPauseButton.selectedProperty().addListener(
                (observable, wasPlaying, playing) -> {
                    if (wasPlaying && !playing) {
                        getPlayer().pause();
                        showPlaying(false);
                    } else if (!wasPlaying && playing) {
                        if (selectedAudioItem != null) {
                            getPlayer().resume();
                            showPlaying(true);
                            mirrorPlayerState(getPlayer().getPlayerStateDetails());
                        }

                    }
                });
        // Dragging or clicking the slider moves playback to that point when the mouse is released.
        // Filters, not handlers, so the thumb cannot consume the events first.
        positionSlider.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> positionSliderGrabbed = true);
        positionSlider.addEventFilter(MouseEvent.MOUSE_RELEASED, event -> {
            positionSliderGrabbed = false;
            seekToSliderPosition();
        });
        // While dragging, the elapsed time follows the slider.
        positionSlider.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (positionSliderGrabbed) {
                elapsedLabel.setText(formatTime((int) (newValue.doubleValue() / SLIDER_UNITS_PER_SECOND)));
            }
        });

        playPauseButton.setSelected(true);
    }

    private void seekToSliderPosition() {
        SimpleSoundPlayer player = getPlayer();
        // Only seek while a track is playing or paused.
        if (selectedAudioItem == null || player == null
                || !player.getPlayerStateDetails().getCurrentPlayerState().isStarted()) {
            return;
        }
        player.seek(positionSlider.getValue() / SLIDER_UNITS_PER_SECOND);
    }

    @FXML
    private void handlePreviousButtonClick() {
        var tableItems = dashboard.getAudioLibrary().getTable().getItems();

        if (tableItems.isEmpty()) return;

        if (selectedAudioItem == null) {
            // No audio item has been selected, play the first track of the table
            playAudio(tableItems.get(0).getAudioItem());
            return;
        }

        // Play the next track before the currently selected audio
        var thisRow = tableItems.stream().filter(t -> t.getAudioItem().getId().equals(selectedAudioItem.getId())).findFirst().orElse(null);

        if (thisRow == null) return;

        var thisIndex = tableItems.indexOf(thisRow);
        if (thisIndex == 0) {
            return; // First item, cannot go back
        }

        var nextRow = tableItems.get(thisIndex - 1);
        playAudio(nextRow.getAudioItem());
    }

    @FXML
    private void handleNextButtonClick() {
        var tableItems = dashboard.getAudioLibrary().getTable().getItems();

        if (tableItems.isEmpty()) return;

        if (selectedAudioItem == null) {
            // No audio item has been selected, play the first track of the table
            playAudio(tableItems.get(0).getAudioItem());
            return;
        }

        // Play the next track before the currently selected audio
        var thisRow = tableItems.stream().filter(t -> t.getAudioItem().getId().equals(selectedAudioItem.getId())).findFirst().orElse(null);

        if (thisRow == null) return;

        var thisIndex = tableItems.indexOf(thisRow);
        if (thisIndex == tableItems.size() - 1) {
            return; // Last item, cannot go forward
        }

        var nextRow = tableItems.get(thisIndex + 1);
        playAudio(nextRow.getAudioItem());
    }

    public void showTrack(String title, int durationSeconds) {
        titleLabel.setText(title);
        totalLabel.setText(formatTime(durationSeconds));
        // The slider counts in tenths of a second, the same as mirrorPlayerState().
        positionSlider.setMax(durationSeconds * SLIDER_UNITS_PER_SECOND);
        positionSlider.setValue(0);
        elapsedLabel.setText(formatTime(0));
    }

    private void showPlaying(boolean playing) {
        String action = playing ? "Pause" : "Play";
        playPauseIcon.setContent(playing ? PAUSE_ICON : PLAY_ICON);
        playPauseButton.setAccessibleText(action);
        playPauseButton.getTooltip().setText(action);
    }

    static String formatTime(int totalSeconds) {
        return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60);
    }


    public void setDashboardController(DashboardController parentController) {
        this.dashboard = parentController;
    }

    public void playAudio(AudioItem item) {
        selectedAudioItem = item;
        SimpleSoundPlayer player = getPlayer();

        if (player != null) {
            player.stop();
            updatePlayerStateTimer.stop();
        }

        // In cases where the file is locked, we can't play it.
        if (PathsProvider.getLocalLockFile(item.getId(), false).exists()) {
            // TODO: show error dialog/message/toast
            return;
        }

        System.out.println("Audio Item to play:" + item.getId());
        Application parent = Application.getApplication();
        try {
            // convert on the fly if necessary
            File f = ACMConfiguration.getInstance().getCurrentDB().getRepository()
                    .getAudioFile(item, AudioItemRepository.AudioFormat.WAV);

            player.addObserver((o, arg) -> {
                if (arg instanceof PlayerStateDetails) {
                    mirrorPlayerState((PlayerStateDetails) arg);
                }
            });
            player.play(f);
            duration = player.getDurationInSecs();
            showTrack(item.getTitle(), (int) duration);
            updatePlayerStateTimer.start();

        } catch (IOException | BaseAudioConverter.ConversionException |
                 AudioItemRepository.UnsupportedFormatException e) {
            // There really isn't anything to do with this exception.
            // throw new RuntimeException(e);
        }
    }

    private void onUpdateTimerTick(ActionEvent e) {
        PlayerStateDetails details = getPlayer().getPlayerStateDetails();
        mirrorPlayerState(details);
    }

    private void mirrorPlayerState(PlayerStateDetails newState) {
        Platform.runLater(() -> {
            if (newState.getCurrentPlayerState().isNotPlaying()) {
                showPlaying(false);

                if (newState.getCurrentPlayerState().isStopped()) {
                    positionSlider.setValue(0);
                } else {
                    positionSlider.setMax((duration * SLIDER_UNITS_PER_SECOND));
                    positionSlider.setValue((int) (newState.getCurrentPoitionInSecs() * SLIDER_UNITS_PER_SECOND));

                    int playedTimeInSecs = (int) newState.getCurrentPoitionInSecs();
                    elapsedLabel.setText(formatTime(playedTimeInSecs));
                }
                updatePlayerStateTimer.stop();

                return;
            }

            if (newState.getCurrentPlayerState().isPlaying()) {
                showPlaying(true);

                duration = getPlayer().getDurationInSecs();
                totalLabel.setText(formatTime((int) duration));

                // The length is only known once the player has loaded the file, so set it here
                // rather than when the track starts (it is still 0 then, which pins the slider).
                positionSlider.setMax(duration * SLIDER_UNITS_PER_SECOND);
                // Leave the slider alone while the user is dragging it.
                if (!positionSliderGrabbed) {
                    positionSlider.setValue((newState.getCurrentPoitionInSecs() * SLIDER_UNITS_PER_SECOND));

                    int playedTimeInSecs = (int) newState.getCurrentPoitionInSecs();
                    elapsedLabel.setText(formatTime(playedTimeInSecs));
                }
                updatePlayerStateTimer.start();

            }
        });
    }

    private SimpleSoundPlayer getPlayer() {
        return ApplicationV2.getApplication().getSoundPlayer();
    }

}
