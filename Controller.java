package com.example.mediaplayer;

import javafx.beans.binding.Bindings;
import javafx.beans.property.DoubleProperty;
import javafx.embed.swing.SwingFXUtils;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Slider;
import javafx.scene.control.TextInputDialog;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;
import javafx.scene.media.MediaView;
import javafx.stage.FileChooser;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

public class Controller {

    private MediaPlayer mediaPlayer;

    @FXML
    private Slider volumeSlider;

    @FXML
    private Slider sceneSlider;

    @FXML
    private MediaView mediaView;

    @FXML
    private ImageView imageView;

    private String path, extension;

    private String getFileExtension(File file) {
        String fileName = file.getName();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex == -1 || dotIndex == 0 || dotIndex == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dotIndex + 1);
    }

    @FXML
    private void handleButtonAction(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        FileChooser.ExtensionFilter filter = new FileChooser
                .ExtensionFilter("Select file (.mp4)", "*.mp4", "*.mp3", "*.gif", "*.jpg", "*.png");
        fileChooser.getExtensionFilters().add(filter);
        File file = fileChooser.showOpenDialog(null);
        String filePath = null;
        if (file != null) {
            filePath = file.toURI().toString();
            path = file.getPath();
            extension = getFileExtension(file);
        }
        System.out.println(filePath);
        if (filePath != null) {
            if (filePath.substring(filePath.length() - 4).equals(".mp3")) {
                if (imageView != null) {
                    imageView.setImage(null);
                }
                Media media = new Media(filePath);
                mediaPlayer = new MediaPlayer(media);
                mediaView.setMediaPlayer(mediaPlayer);
                mediaPlayer.play();
                mediaView.setFitWidth(100);
                mediaView.setFitHeight(100);
            } else if (filePath.substring(filePath.length() - 4).equals(".gif")
                    | filePath.substring(filePath.length() - 4).equals(".jpg")
                    | filePath.substring(filePath.length() - 4).equals(".png")) {
                if (mediaPlayer != null) {
                    mediaPlayer.dispose();
                }
                Image i = new Image(filePath);
                imageView.setImage(i);
                DoubleProperty width = imageView.fitWidthProperty();
                DoubleProperty height = imageView.fitHeightProperty();
                width.bind(Bindings.selectDouble(imageView.sceneProperty(), "width"));
                height.bind(Bindings.selectDouble(imageView.sceneProperty(), "height"));
            } else {
                if (imageView != null) {
                    imageView.setImage(null);
                }
                Media media = new Media(filePath);
                mediaPlayer = new MediaPlayer(media);
                mediaView.setMediaPlayer(mediaPlayer);
                DoubleProperty width = mediaView.fitWidthProperty();
                DoubleProperty height = mediaView.fitHeightProperty();
                width.bind(Bindings.selectDouble(mediaView.sceneProperty(), "width"));
                height.bind(Bindings.selectDouble(mediaView.sceneProperty(), "height"));
                mediaPlayer.play();
            }
            if (mediaPlayer != null) {
                volumeSlider.setValue(mediaPlayer.getVolume() * 100);
                volumeSlider.valueProperty().addListener(observable -> mediaPlayer.setVolume(volumeSlider.getValue() / 100));
                sceneSlider.valueProperty().addListener(observable -> mediaPlayer.seek(Duration.seconds(sceneSlider.getValue())));
            }

// с этим кодом глючит
//                mediaPlayer.currentTimeProperty().addListener((observableValue, duration, t1) -> {
//                sceneSlider.setValue(t1.toSeconds());
//            });
        }
    }

    @FXML
    private void encryptButtonAction(ActionEvent event) {
        Image imageBeforeSteganography = this.imageView.getImage();
        if (imageBeforeSteganography != null) {
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Диалог ввода текста");
            dialog.setHeaderText("Введите сообщение, которое нужно передать:");
            dialog.setContentText("Текст сообщения:");
            dialog.showAndWait().ifPresent(text -> {
                if (text.isEmpty()) {
                    this.displayErrorMessage("Сообщение текст не может быть пустым.");
                    return;
                }
                if (text.length() > 100) {
                    this.displayErrorMessage("Сообщение текст не может превышать 100 символов.");
                    return;
                }
                BufferedImage bufferedImageBeforeSteganography = SwingFXUtils.fromFXImage(imageBeforeSteganography, null);
                BufferedImage bufferedImageAfterSteganography = new BufferedImage(bufferedImageBeforeSteganography.getWidth(),
                        bufferedImageBeforeSteganography.getHeight(),
                        bufferedImageBeforeSteganography.getType());
                Graphics g = bufferedImageAfterSteganography.getGraphics();
                g.drawImage(bufferedImageBeforeSteganography, 0, 0, null);
                String textToEncode = String.format("%1$s %2$s", text.length(), text);
                byte[] encode = BitOperations.getBytes(textToEncode);
                int i = 0, j = 8;
                if ((bufferedImageAfterSteganography.getHeight() * bufferedImageAfterSteganography.getWidth()) < (encode.length * 8)) {
                    this.displayErrorMessage("Изображение слишком мало для заданного текста.");
                    return;
                }
                for (int y = 0; y < bufferedImageAfterSteganography.getHeight(); y++) {
                    for (int x = 0; x < bufferedImageAfterSteganography.getWidth(); x++) {
                        Color pixel = new Color(bufferedImageAfterSteganography.getRGB(x, y));
                        int R = (j == 8) ? pixel.getRed() & 254 : pixel.getRed() & 254 | +BitOperations.getBit(encode[i], --j),
                                G = pixel.getGreen() & 254 | +BitOperations.getBit(encode[i], --j),
                                B = pixel.getBlue() & 254 | +BitOperations.getBit(encode[i], --j);
                        Color newPixel = new Color(R, G, B);
                        bufferedImageAfterSteganography.setRGB(x, y, newPixel.getRGB());
                        if (j == 0) {
                            j = 8;
                            i++;
                        }
                        if (i == encode.length) {
                            break;
                        }
                    }
                    if (i == encode.length) {
                        break;
                    }
                }
                try {
                    File file = new File(this.path);
                    ImageIO.write(bufferedImageAfterSteganography, this.extension, file);
                } catch (IOException e) {
                    this.displayErrorMessage(e.getMessage());
                }
                Image imageAfterSteganography = SwingFXUtils.toFXImage(bufferedImageAfterSteganography, null);
                this.imageView.setImage(imageAfterSteganography);
                this.displaySuccessMessage("Процесс стеганографии успешно завершен.");
            });
        }
    }

    @FXML
    private void decryptButtonAction(ActionEvent event) {
        Image imageAfterSteganography = this.imageView.getImage();
        if (imageAfterSteganography != null) {
            BufferedImage bufferedImageAfterSteganography = SwingFXUtils.fromFXImage(imageAfterSteganography, null);
            int textLength = 0;
            boolean containsMessage = false;
            StringBuilder hiddenText = new StringBuilder();
            StringBuilder tmp = new StringBuilder();
            for (int y = 0; y < bufferedImageAfterSteganography.getHeight(); y++) {
                for (int x = 0; x < bufferedImageAfterSteganography.getWidth(); x++) {
                    Color pixel = new Color(bufferedImageAfterSteganography.getRGB(x, y));
                    tmp.append(pixel.getRed() % 2);
                    tmp.append(pixel.getGreen() % 2);
                    tmp.append(pixel.getBlue() % 2);
                    if (tmp.length() == 9) {
                        try {
                            int tmpInt = Integer.parseInt(tmp.toString(), 2);
                            hiddenText.append(BitOperations.getString(BitOperations.intToByteArray(tmpInt)));
                            if (!containsMessage && tmpInt == 32) {
                                containsMessage = true;
                                hiddenText.deleteCharAt(hiddenText.length() - 1);
                                textLength = Integer.parseInt(hiddenText.toString());
                                hiddenText.setLength(0);
                            }
                            if (!containsMessage && tmpInt == 0) {
                                throw new Exception();
                            }
                            tmp.setLength(0);
                        } catch (Exception e) {
                            this.displayErrorMessage("Ошибка в процессе декодирования.\nУбедитесь, что изображение содержит текст.");
                            return;
                        }
                    }
                    if (containsMessage && hiddenText.length() >= textLength) {
                        break;
                    }
                }
                if (containsMessage && hiddenText.length() >= textLength) {
                    break;
                }
            }
            this.displaySuccessMessage("Зашифрованный текст: " + hiddenText);
        }
    }

    @FXML
    private void playMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.play();
            mediaPlayer.setRate(1);
        }
    }

    @FXML
    private void stopMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.stop();
        }
    }

    @FXML
    private void pauseMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.pause();
        }
    }

    @FXML
    private void slowMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.setRate(0.75);
        }
    }

    @FXML
    private void verySlowMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.setRate(0.5);
        }
    }

    @FXML
    private void fastMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.setRate(1.5);
        }
    }

    @FXML
    private void veryFastMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            mediaPlayer.setRate(2);
        }
    }

    @FXML
    private void exitMedia(ActionEvent event) {
        if (mediaPlayer != null) {
            System.exit(0);
        }
    }

    private void displaySuccessMessage(String successMessage) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Успех");
        alert.setHeaderText(null);
        alert.setContentText(successMessage);
        alert.showAndWait();
    }

    private void displayErrorMessage(String errorMessage) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Ошибка");
        alert.setHeaderText(null);
        alert.setContentText(errorMessage);
        alert.showAndWait();
    }
}