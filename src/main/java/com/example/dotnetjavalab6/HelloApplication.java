package com.example.dotnetjavalab6;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.embed.swing.SwingFXUtils;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Popup;
import javafx.stage.Stage;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.Objects;


public class HelloApplication extends Application {

    private Stage primaryStage;
    private ImageView originalImageView, modifiedImageView;
    private Button btnLoad, btnSave, btnExecute, btnScale, btnRotLeft, btnRotRight;
    private ComboBox<String> operationBox;
    private Image originalImage, currentModifiedImage;
    private boolean isModified = false;

    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final String LOG_FILE = "logs.txt";

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage stage) {
        logAction("INFO", "Uruchomienie aplikacji");
        this.primaryStage = stage;
        stage.setTitle("Aplikacja do obróbki obrazów");

        VBox root = new VBox(15);
        root.setPadding(new Insets(15));
        root.setAlignment(Pos.TOP_CENTER);

        ImageView logoView = new ImageView(new Image(Objects.requireNonNull(getClass().getResourceAsStream("/PWr.png"))));
        logoView.setFitHeight(80);
        logoView.setPreserveRatio(true);

        Label titleLabel = new Label("ImageEditor - Politechnika Wrocławska");
        titleLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");
        Label welcomeLabel = new Label("Witaj w programie do obróbki obrazów!");

        originalImageView = new ImageView();
        originalImageView.setFitWidth(300);
        originalImageView.setFitHeight(300);
        originalImageView.setPreserveRatio(true);

        modifiedImageView = new ImageView();
        modifiedImageView.setFitWidth(300);
        modifiedImageView.setFitHeight(300);
        modifiedImageView.setPreserveRatio(true);

        HBox imageBox = new HBox(20, originalImageView, modifiedImageView);
        imageBox.setAlignment(Pos.CENTER);

        btnLoad = new Button("Wczytaj plik");
        btnSave = new Button("Zapisz plik");
        btnScale = new Button("Skaluj");
        btnRotLeft = new Button(" Lewo");
        btnRotLeft.setGraphic(new FontIcon("fas-undo"));
        btnRotRight = new Button("Prawo ");
        btnRotRight.setGraphic(new FontIcon("fas-redo"));

        btnSave.setDisable(true);
        btnScale.setDisable(true);
        btnRotLeft.setDisable(true);
        btnRotRight.setDisable(true);

        operationBox = new ComboBox<>();
        operationBox.getItems().addAll("Negatyw", "Progowanie", "Konturowanie");
        operationBox.setValue(null);

        btnExecute = new Button("Wykonaj");
        btnExecute.setDisable(true);

        HBox controlBox1 = new HBox(15, btnLoad, btnSave, btnScale, btnRotLeft, btnRotRight);
        controlBox1.setAlignment(Pos.CENTER);

        HBox controlBox2 = new HBox(15, operationBox, btnExecute);
        controlBox2.setAlignment(Pos.CENTER);

        Label footerLabel = new Label("Autor: Kamil Pojedynek");

        root.getChildren().addAll(logoView, titleLabel, welcomeLabel, imageBox, controlBox1, controlBox2, footerLabel);

        btnLoad.setOnAction(e -> handleLoad());
        btnSave.setOnAction(e -> handleSaveModal());
        btnScale.setOnAction(e -> handleScaleModal());
        btnRotLeft.setOnAction(e -> { logAction("INFO", "Wybrano obrót w lewo"); rotateImage(true); });
        btnRotRight.setOnAction(e -> { logAction("INFO", "Wybrano obrót w prawo"); rotateImage(false); });
        btnExecute.setOnAction(e -> handleExecute());

        Scene scene = new Scene(root, 900, 650);
        stage.setScene(scene);
        stage.show();
    }

    @Override
    public void stop() {
        logAction("INFO", "Zamknięcie aplikacji");
        executor.shutdownNow();
    }

    private void handleLoad() {
        FileChooser fileChooser = new FileChooser();
        File file = fileChooser.showOpenDialog(primaryStage);

        if (file != null) {
            try {
                if (!file.getName().toLowerCase().endsWith(".jpg")) {
                    showToast("Niedozwolony format pliku");
                    logAction("ERROR", "Próba wczytania nieprawidłowego formatu");
                    return;
                }
                originalImage = new Image(file.toURI().toString());
                currentModifiedImage = originalImage;

                originalImageView.setImage(originalImage);
                modifiedImageView.setImage(currentModifiedImage);
                isModified = false;

                btnSave.setDisable(false);
                btnExecute.setDisable(false);
                btnScale.setDisable(false);
                btnRotLeft.setDisable(false);
                btnRotRight.setDisable(false);

                showToast("Pomyślnie załadowano plik");
                logAction("INFO", "Załadowano plik: " + file.getName());
            } catch (Exception ex) {
                showToast("Nie udało się załadować pliku");
                logAction("ERROR", "Błąd ładowania pliku: " + ex.getMessage());
            }
        }
    }

    private void handleExecute() {
        String operation = operationBox.getValue();
        if (operation == null) {
            showToast("Nie wybrano operacji do wykonania");
            return;
        }

        switch (operation) {
            case "Negatyw" -> applyNegativeMulti();
            case "Progowanie" -> handleThresholdModal();
            case "Konturowanie" -> applyContouringMulti();
        }
    }

    private void applyNegativeMulti() {
        executeMultithreaded("Negatyw", (pr, pw, w, h, startY, endY) -> {
            for (int y = startY; y < endY; y++) {
                for (int x = 0; x < w; x++) {
                    Color c = pr.getColor(x, y);
                    pw.setColor(x, y, new Color(1.0 - c.getRed(), 1.0 - c.getGreen(), 1.0 - c.getBlue(), c.getOpacity()));
                }
            }
        });
    }

    private void applyThresholdingMulti(int threshold) {
        double t = threshold / 255.0;
        executeMultithreaded("Progowanie", (pr, pw, w, h, startY, endY) -> {
            for (int y = startY; y < endY; y++) {
                for (int x = 0; x < w; x++) {
                    Color c = pr.getColor(x, y);
                    double gray = (c.getRed() + c.getGreen() + c.getBlue()) / 3.0;
                    pw.setColor(x, y, gray >= t ? Color.WHITE : Color.BLACK);
                }
            }
        });
    }

    private void applyContouringMulti() {
        executeMultithreaded("Konturowanie", (pr, pw, w, h, startY, endY) -> {
            for (int y = startY; y < endY; y++) {
                if (y >= h - 1) continue;
                for (int x = 0; x < w - 1; x++) {
                    Color c1 = pr.getColor(x, y);
                    Color c2 = pr.getColor(x + 1, y + 1);
                    double g1 = (c1.getRed() + c1.getGreen() + c1.getBlue()) / 3.0;
                    double g2 = (c2.getRed() + c2.getGreen() + c2.getBlue()) / 3.0;
                    pw.setColor(x, y, Math.abs(g1 - g2) > 0.1 ? Color.BLACK : Color.WHITE);
                }
            }
        });
    }

    private void executeMultithreaded(String opName, PixelProcessor processor) {
        logAction("INFO", "Rozpoczęto operację wielowątkową: " + opName);
        btnExecute.setDisable(true);

        int w = (int) currentModifiedImage.getWidth();
        int h = (int) currentModifiedImage.getHeight();
        WritableImage wImage = new WritableImage(w, h);
        PixelReader pr = currentModifiedImage.getPixelReader();
        PixelWriter pw = wImage.getPixelWriter();

        int threads = 4;
        int chunkHeight = h / threads;
        List<Future<?>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int startY = i * chunkHeight;
            final int endY = (i == threads - 1) ? h : startY + chunkHeight;
            futures.add(executor.submit(() -> processor.process(pr, pw, w, h, startY, endY)));
        }

        executor.submit(() -> {
            try {
                for (Future<?> f : futures) f.get();
                Platform.runLater(() -> {
                    updateModifiedImage(wImage);
                    showToast(opName + " wykonano pomyślnie!");
                    logAction("INFO", "Zakończono sukcesem: " + opName);
                    btnExecute.setDisable(false);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    showToast("Nie udało się wykonać: " + opName);
                    btnExecute.setDisable(false);
                });
                logAction("ERROR", "Błąd wątku w operacji " + opName + ": " + e.getMessage());
            }
        });
    }

    private interface PixelProcessor {
        void process(PixelReader pr, PixelWriter pw, int w, int h, int startY, int endY);
    }

    private void rotateImage(boolean left) {
        int w = (int) currentModifiedImage.getWidth();
        int h = (int) currentModifiedImage.getHeight();
        WritableImage wImage = new WritableImage(h, w);
        PixelReader pr = currentModifiedImage.getPixelReader();
        PixelWriter pw = wImage.getPixelWriter();

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (left) pw.setColor(y, w - 1 - x, pr.getColor(x, y));
                else pw.setColor(h - 1 - y, x, pr.getColor(x, y));
            }
        }
        updateModifiedImage(wImage);
    }

    private void handleScaleModal() {
        logAction("INFO", "Otwarto okno skalowania");
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Skalowanie");

        VBox root = new VBox(10);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);

        TextField widthField = new TextField(String.valueOf((int) currentModifiedImage.getWidth()));
        TextField heightField = new TextField(String.valueOf((int) currentModifiedImage.getHeight()));

        Label errLabel = new Label();
        errLabel.setTextFill(Color.RED);

        Button applyBtn = new Button("Zmień rozmiar");
        Button cancelBtn = new Button("Anuluj");
        Button restoreBtn = new Button("Oryginalne wymiary");

        restoreBtn.setOnAction(e -> {
            widthField.setText(String.valueOf((int) originalImage.getWidth()));
            heightField.setText(String.valueOf((int) originalImage.getHeight()));
        });

        applyBtn.setOnAction(e -> {
            if (widthField.getText().isEmpty() || heightField.getText().isEmpty()) {
                errLabel.setText("Pole jest wymagane");
                return;
            }
            try {
                int nw = Integer.parseInt(widthField.getText());
                int nh = Integer.parseInt(heightField.getText());
                if (nw <= 0 || nw > 3000 || nh <= 0 || nh > 3000) {
                    errLabel.setText("Wartości z zakresu 1-3000");
                    return;
                }
                scaleImage(nw, nh);
                logAction("INFO", "Wykonano skalowanie do: " + nw + "x" + nh);
                modal.close();
            } catch (NumberFormatException ex) {
                errLabel.setText("Podano nieprawidłową liczbę");
            }
        });

        cancelBtn.setOnAction(e -> modal.close());

        root.getChildren().addAll(new Label("Szerokość:"), widthField, new Label("Wysokość:"), heightField, errLabel, new HBox(10, applyBtn, restoreBtn, cancelBtn));
        modal.setScene(new Scene(root, 400, 250));
        modal.show();
    }

    private void scaleImage(int newW, int newH) {
        int w = (int) currentModifiedImage.getWidth();
        int h = (int) currentModifiedImage.getHeight();
        WritableImage wImage = new WritableImage(newW, newH);
        PixelReader pr = currentModifiedImage.getPixelReader();
        PixelWriter pw = wImage.getPixelWriter();

        for (int y = 0; y < newH; y++) {
            for (int x = 0; x < newW; x++) {
                pw.setColor(x, y, pr.getColor(x * w / newW, y * h / newH));
            }
        }
        updateModifiedImage(wImage);
    }

    private void handleThresholdModal() {
        logAction("INFO", "Otwarto okno progowania");
        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Progowanie");

        VBox root = new VBox(10);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);

        TextField valField = new TextField();
        Label errLabel = new Label();
        errLabel.setTextFill(Color.RED);

        Button applyBtn = new Button("Wykonaj progowanie");
        Button cancelBtn = new Button("Anuluj");

        applyBtn.setOnAction(e -> {
            try {
                int t = Integer.parseInt(valField.getText());
                if (t < 0 || t > 255) {
                    errLabel.setText("Wartość z zakresu 0-255");
                    return;
                }
                applyThresholdingMulti(t);
                modal.close();
            } catch (NumberFormatException ex) {
                errLabel.setText("Podano nieprawidłową liczbę");
            }
        });

        cancelBtn.setOnAction(e -> modal.close());

        root.getChildren().addAll(new Label("Próg (0-255):"), valField, errLabel, new HBox(10, applyBtn, cancelBtn));
        modal.setScene(new Scene(root, 300, 150));
        modal.show();
    }

    private void handleSaveModal() {
        if (!isModified) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Ostrzeżenie");
            alert.setHeaderText(null);
            alert.setContentText("Na pliku nie zostały wykonane żadne operacje!");
            alert.showAndWait();
        }

        Stage modal = new Stage();
        modal.initModality(Modality.APPLICATION_MODAL);
        modal.setTitle("Zapisz plik");

        VBox root = new VBox(10);
        root.setPadding(new Insets(20));
        root.setAlignment(Pos.CENTER);

        TextField nameField = new TextField();
        Label errorLabel = new Label();
        errorLabel.setTextFill(Color.RED);

        Button saveBtn = new Button("Zapisz");
        Button cancelBtn = new Button("Anuluj");

        nameField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal.length() > 100) nameField.setText(oldVal);
        });

        saveBtn.setOnAction(e -> {
            String fileName = nameField.getText();
            if (fileName.length() < 3) errorLabel.setText("Wpisz co najmniej 3 znaki");
            else saveImageToFile(fileName, modal);
        });

        cancelBtn.setOnAction(e -> modal.close());

        root.getChildren().addAll(new Label("Nazwa pliku:"), nameField, errorLabel, new HBox(10, saveBtn, cancelBtn));
        modal.setScene(new Scene(root, 300, 150));
        modal.show();
    }

    private void saveImageToFile(String fileName, Stage modal) {
        String userPictures = System.getProperty("user.home") + File.separator + "Pictures";
        File dir = new File(userPictures);
        if (!dir.exists()) dir.mkdirs();

        String fullFileName = fileName + (fileName.endsWith(".jpg") ? "" : ".jpg");
        File file = new File(dir, fullFileName);

        if (file.exists()) {
            showToast("Plik " + fullFileName + " już istnieje w systemie. Podaj inną nazwę pliku!");
            logAction("ERROR", "Zapis obrazu - plik " + fullFileName + " już istnieje");
            return;
        }

        try {
            BufferedImage bImage = SwingFXUtils.fromFXImage(currentModifiedImage, null);
            BufferedImage bImageRgb = new BufferedImage(bImage.getWidth(), bImage.getHeight(), BufferedImage.TYPE_INT_RGB);
            bImageRgb.createGraphics().drawImage(bImage, 0, 0, null);
            ImageIO.write(bImageRgb, "jpg", file);
            showToast("Zapisano obraz w pliku " + fullFileName);
            logAction("INFO", "Zapisano obraz jako: " + fullFileName);
            modal.close();
        } catch (IOException ex) {
            showToast("Nie udało się zapisać pliku " + fullFileName);
            logAction("ERROR", "Błąd zapisu obrazu: " + ex.getMessage());
        }
    }

    private void updateModifiedImage(Image newImage) {
        currentModifiedImage = newImage;
        modifiedImageView.setImage(currentModifiedImage);
        isModified = true;
    }

    private void showToast(String message) {
        Popup popup = new Popup();
        popup.setAutoFix(true);
        Label label = new Label(message);
        label.setStyle("-fx-background-color: rgba(0, 0, 0, 0.8); -fx-text-fill: white; -fx-padding: 10px; -fx-background-radius: 5px;");
        popup.getContent().add(label);

        popup.show(primaryStage);
        PauseTransition delay = new PauseTransition(Duration.seconds(3));
        delay.setOnFinished(e -> popup.hide());
        delay.play();
    }

    private void logAction(String level, String message) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String logEntry = String.format("[%s] [%s] %s\n", timestamp, level, message);
        try {
            Files.write(Paths.get(LOG_FILE), logEntry.getBytes(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Nie udało się zapisać do pliku logów: " + e.getMessage());
        }
    }
}