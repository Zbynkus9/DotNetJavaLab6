module com.example.dotnetjavalab6 {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.swing;

    requires org.kordamp.ikonli.javafx;
    requires org.kordamp.ikonli.fontawesome5;

    opens com.example.dotnetjavalab6 to javafx.fxml;
    exports com.example.dotnetjavalab6;
}