# Aplikacja do Obróbki Obrazów w JavaFX

Projekt zrealizowany w ramach laboratorium z przedmiotu Platformy Programistyczne .NET i Java.

## Opis projektu
1. **Interfejs Użytkownika (JavaFX):** Aplikacja okienkowa pozwalająca na wczytywanie (.jpg), wyświetlanie i zapisywanie obrazów, zabezpieczona walidacją wejścia i wzbogacona o system powiadomień typu Toast.
2. **Przetwarzanie Obrazu:** Operacje manipulacji obrazem działające na poziomie pikseli (`PixelReader`/`PixelWriter`): skalowanie (z zachowaniem proporcji lub bez), obrót o 90 stopni oraz nakładanie filtrów (negatyw, progowanie, konturowanie).
3. **Wielowątkowość i Logowanie:** Zrównoleglenie najbardziej wymagających obliczeniowo filtrów na maksymalnie 4 wątki z użyciem `ExecutorService` oraz systematyczne zapisywanie historii operacji (wraz z ewentualnymi błędami) do pliku tekstowego `logs.txt`.


## Struktura Projektu i Kluczowe Elementy

<img width="439" height="539" alt="image" src="https://github.com/user-attachments/assets/6e105450-ffed-4212-9b9e-c92ded49d9c5" />


### Moduł Aplikacji i GUI
* **`Main`**: Główna klasa dziedzicząca po `Application`. Zawiera definicję całego interfejsu układanego przy pomocy kontenerów `VBox` i `HBox`, zarządzanie oknami modalnymi (`Stage`) oraz wyświetlanie niestandardowych notyfikacji (`Popup`).

### Moduł Przetwarzania i Wielowątkowości
* **Operacje bazowe**: Skalowanie oraz obracanie realizowane sekwencyjnie. Operują na odczytywaniu odpowiednich współrzędnych i przepisywaniu ich do obiektu `WritableImage`.
* **Algorytmy współbieżne**: Interfejs `PixelProcessor` oraz funkcja `executeMultithreaded`. Dzielą one modyfikowany obraz na poziome pasy i dystrybuują pracę do zdefiniowanej puli wątków.

### Moduł Logowania
* **`logAction(String level, String message)`**: Odpowiada za dopisywanie nowych rekordów ze stemplem czasowym (`LocalDateTime`) do pliku z logami bez utraty poprzednich wpisów (`StandardOpenOption.APPEND`).

## Kluczowe fragmenty kodu

Zad 1 (Tworzenie i wyświetlanie powiadomień typu Toast na ocenę 3.0)

```java
private void showToast(String message) {
    Popup popup = new Popup();
    popup.setAutoFix(true);
    
    Label label = new Label(message);
    label.setStyle("-fx-background-color: rgba(0, 0, 0, 0.8); -fx-text-fill: white; -fx-padding: 10px; -fx-background-radius: 5px;");
    popup.getContent().add(label);
    
    popup.show(primaryStage);
    
    // Zniknięcie powiadomienia po 3 sekundach
    PauseTransition delay = new PauseTransition(Duration.seconds(3));
    delay.setOnFinished(e -> popup.hide());
    delay.play();
}
```
Zad 2 (Logika obrotu obrazu na ocenę 4.0)
```Java
private void rotateImage(boolean left) {
    int w = (int) currentModifiedImage.getWidth();
    int h = (int) currentModifiedImage.getHeight();
    
    // Odwrócenie wymiarów dla nowego obrazu
    WritableImage wImage = new WritableImage(h, w);
    PixelReader pr = currentModifiedImage.getPixelReader();
    PixelWriter pw = wImage.getPixelWriter();

    for (int y = 0; y < h; y++) {
        for (int x = 0; x < w; x++) {
            if (left) {
                pw.setColor(y, w - 1 - x, pr.getColor(x, y));
            } else {
                pw.setColor(h - 1 - y, x, pr.getColor(x, y));
            }
        }
    }
    updateModifiedImage(wImage);
}
```
Zad 3 (Dystrybucja zadań pomiędzy wątki na ocenę 5.0)
```Java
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

    // Podział obrazu na poziome pasy i przypisanie do wątków
    for (int i = 0; i < threads; i++) {
        final int startY = i * chunkHeight;
        final int endY = (i == threads - 1) ? h : startY + chunkHeight;
        futures.add(executor.submit(() -> processor.process(pr, pw, w, h, startY, endY)));
    }

    // Wątek nadzorujący powrót do UI
    executor.submit(() -> {
        try {
            for (Future<?> f : futures) f.get(); // Oczekiwanie na zakończenie wszystkich zadań
            
            // Powrót do wątku głównego JavaFX w celu aktualizacji GUI
            Platform.runLater(() -> {
                updateModifiedImage(wImage);
                showToast(opName + " wykonano pomyślnie!");
                btnExecute.setDisable(false);
            });
        } catch (Exception e) {
            logAction("ERROR", "Błąd wątku: " + e.getMessage());
        }
    });
}
```
